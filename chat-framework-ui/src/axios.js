/**
 * 全站http配置
 *
 * axios参数说明
 * isSerialize是否开启form表单提交
 * isToken是否需要token
 */
import axios from 'axios';
import { serialize } from 'utils/util';
import { getToken } from 'utils/auth';
import { isURL } from 'utils/validate';
import { ElMessage } from 'element-plus';
import website from '@/config/website';
import NProgress from 'nprogress'; // progress bar
import 'nprogress/nprogress.css'; // progress bar style
import { Base64 } from 'js-base64';
import { baseUrl } from '@/config/env';
import crypto from '@/utils/crypto';
axios.defaults.timeout = 120000;
//返回其他状态吗
axios.defaults.validateStatus = function (status) {
    return status >= 200 && status <= 500; // 默认的
};
//跨域请求，允许保存cookie
axios.defaults.withCredentials = true;
// NProgress Configuration
NProgress.configure({
    showSpinner: false,
});
//HTTPrequest拦截
axios.interceptors.request.use(
    config => {
        NProgress.start();
        //地址为已经配置状态则不添加前缀
        if (!isURL(config.url) && !config.url.startsWith(baseUrl)) {
            config.url = baseUrl + config.url;
        }
        //headers判断是否需要
        const authorization = config.authorization === false;
        if (!authorization) {
            config.headers['Authorization'] = `Basic ${Base64.encode(`${website.clientId}:${website.clientSecret}`)}`;
        }
        //headers判断请求是否携带token
        const meta = config.meta || {};
        const isToken = meta.isToken === false;
        //headers传递token是否加密
        const cryptoToken = config.cryptoToken === true;

        // 如果请求头中已经有token（比如重试请求），且不是加密token，则使用已有的token
        // 否则从存储中获取最新token
        if (!isToken) {
            const existingToken = config.headers[website.tokenHeader];
            // 如果是重试请求且已有token，跳过token设置（不覆盖），继续执行后续逻辑
            if (!(config._isRetry && existingToken && !existingToken.startsWith('crypto '))) {
                // 如果没有token或者是加密token，从存储中获取
                if (!existingToken || existingToken.startsWith('crypto ')) {
                    const token = getToken();
                    if (token) {
                        config.headers[website.tokenHeader] = cryptoToken
                            ? 'crypto ' + crypto.encrypt(token)
                            : 'bearer ' + token;
                    }
                }
            }
        }
        //headers中配置text请求
        if (config.text === true) {
            config.headers['Content-Type'] = 'text/plain';
        }
        //headers中配置serialize为true开启序列化
        if (config.method === 'post' && meta.isSerialize === true) {
            config.data = serialize(config.data);
        }
        return config;
    },
    error => {
        return Promise.reject(error);
    }
);
//HTTPresponse拦截 - 支持无感刷新
axios.interceptors.response.use(
    res => {
        NProgress.done();

        // 如果是blob响应，直接返回（用于文件下载）
        if (res.config.responseType === 'blob' || res.data instanceof Blob) {
            // 检查是否是错误响应（错误响应也可能是blob格式）
            if (res.status !== 200) {
                // 异步读取blob中的错误信息
                const reader = new FileReader();
                reader.onload = () => {
                    try {
                        const errorData = JSON.parse(reader.result);
                        ElMessage({
                            message: errorData.msg || errorData.message || '导出失败',
                            type: 'error',
                        });
                    } catch (e) {
                        ElMessage({
                            message: `导出失败 (HTTP ${res.status})`,
                            type: 'error',
                        });
                    }
                };
                reader.onerror = () => {
                    ElMessage({
                        message: `导出失败 (HTTP ${res.status})`,
                        type: 'error',
                    });
                };
                reader.readAsText(res.data);
                return Promise.reject(res);
            }
            return res;
        }

        const status = res.data.code || res.status;
        const statusWhiteList = website.statusWhiteList || [];
        const message = res.data.msg || res.data.error_description || '未知错误';

        // 401错误处理 - 尝试刷新token
        if (status === 401) {
            return handleUnauthorized(res);
        }

        //如果在白名单里则自行catch逻辑处理
        if (statusWhiteList.includes(status)) return Promise.reject(res);

        // 如果请求为非200否者默认统一处理
        if (status !== 200) {
            ElMessage({
                message: message,
                type: 'error',
            });
            return Promise.reject(new Error(message));
        }
        return res;
    },
    error => {
        NProgress.done();

        // 网络错误或其他HTTP状态码错误
        if (error.response) {
            const status = error.response.status;

            // 401错误处理
            if (status === 401) {
                return handleUnauthorized(error.response);
            }

            // 其他HTTP错误
            const message = error.response.data?.msg || error.response.data?.error_description || `HTTP ${status} 错误`;
            ElMessage({
                message: message,
                type: 'error',
            });
        } else if (error.request) {
            // 网络错误
            ElMessage({
                message: '网络连接失败，请检查网络设置',
                type: 'error',
            });
        } else {
            // 其他错误
            ElMessage({
                message: error.message || '请求失败',
                type: 'error',
            });
        }

        return Promise.reject(error);
    }
);

/**
 * @description 处理401未授权错误 - 尝试刷新token并重试请求
 */
async function handleUnauthorized(response) {
    const { TokenManager } = await import('@/utils/tokenManager');

    // 防止无限重试：如果这个请求已经重试过，直接拒绝
    if (response.config._retry) {
        console.error('请求已重试过，仍然返回401，执行登出');
        await TokenManager.logout();
        return Promise.reject(response);
    }

    try {
        // 尝试刷新token
        const newToken = await TokenManager.refreshToken();

        if (newToken && response.config) {
            // 标记请求已重试，防止无限循环
            response.config._retry = true;

            // 确保token已更新到存储中（TokenManager已经更新，但这里再次确认）
            const { setToken } = await import('@/utils/auth');
            setToken(newToken);

            // 等待一小段时间确保token已完全更新到存储
            await new Promise(resolve => setTimeout(resolve, 50));

            // 更新请求头中的token，使用新token
            response.config.headers[website.tokenHeader] = 'bearer ' + newToken;

            // 标记这是一个重试请求，请求拦截器应该使用config中的token
            response.config._isRetry = true;

            // 重新发起原始请求
            console.log('Token刷新成功，重试原始请求，新token:', newToken.substring(0, 20) + '...');
            return axios.request(response.config);
        }
    } catch (refreshError) {
        console.error('Token刷新失败:', refreshError);

        // 刷新失败，执行登出逻辑
        await TokenManager.logout();
    }

    return Promise.reject(response);
}

export default axios;
