import request from '@/axios';
const serviceURl = '/data-component-service';
//数据库列表查询
export const selectServiceList = params =>
    request({
        url: serviceURl + '/webService/select',
        method: 'get',
        params: params,
    });
export const selectServiceDetail = params =>
    request({
        url: serviceURl + '/webService/detail',
        method: 'get',
        params: params,
    });
export const apiTestBefore = params =>
    request({
        url: serviceURl + '/genWebService/apiTestBefore',
        method: 'post',
        data: params,
    });
export const genSql = params =>
    request({
        url: serviceURl + '/genWebService/genSql',
        method: 'post',
        data: params,
    });
/**
 * @description 将对象转换为FormData格式
 * @param {Object} obj - 要转换的对象
 * @returns {FormData} FormData对象
 */
const objectToFormData = obj => {
    const formData = new FormData();

    const appendValue = (key, value) => {
        if (value === null || value === undefined) {
            return;
        }

        // 如果是数组
        if (Array.isArray(value)) {
            // 对于对象数组，序列化为JSON字符串
            if (value.length > 0 && typeof value[0] === 'object') {
                formData.append(key, JSON.stringify(value));
            } else {
                // 对于简单数组，可以逐个添加或序列化
                formData.append(key, JSON.stringify(value));
            }
        }
        // 如果是对象
        else if (typeof value === 'object') {
            formData.append(key, JSON.stringify(value));
        }
        // 基本类型直接添加
        else {
            formData.append(key, value);
        }
    };

    Object.keys(obj).forEach(key => {
        appendValue(key, obj[key]);
    });

    return formData;
};

/**
 * @description API测试接口，使用form表单格式发送请求
 * @param {string} url - 接口URL（完整URL或相对路径）
 * @param {Object} params - 请求参数对象
 * @returns {Promise} 请求Promise对象
 */
export const apiTest = (url, params) => {
    if (!url) {
        return Promise.reject(new Error('URL不能为空'));
    }

    // 将参数对象转换为FormData格式
    const formData = objectToFormData(params);

    return request({
        url: serviceURl + '/rest/genWebService/' + url,
        method: 'post',
        data: formData,
        // 不手动设置 Content-Type，让 axios 自动处理 FormData 的 Content-Type（包含 boundary）
    });
};

/**
 * @description API测试接口，使用form表单格式发送请求
 * @param {string} url - 接口URL（完整URL或相对路径）
 * @param {Object} params - 请求参数对象
 * @returns {Promise} 请求Promise对象
 */
export const apiTestNew = (url, params) => {
    if (!url) {
        return Promise.reject(new Error('URL不能为空'));
    }
    params.token = 'tjdata_token';
    // 将参数对象转换为FormData格式
    const formData = objectToFormData(params);

    return request({
        url: serviceURl + '/rest/genWebService/' + url,
        method: 'post',
        data: formData,
        // 确保携带 token（默认会携带，除非 meta.isToken === false）
        meta: {
            isToken: true,
        },
    });
};
