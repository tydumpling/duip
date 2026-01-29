import { useIntervalFn } from '@vueuse/core';
import { TokenManager } from '@/utils/tokenManager';
import { getToken } from '@/utils/auth';

/**
 * @description 增强版token自动无感刷新
 * 基于TokenManager的统一token管理
 */
export function useTokenAutoRefresh() {
    // 检查token是否快过期并自动刷新
    const checkAndRefresh = async () => {
        try {
            // 检查是否有token
            const currentToken = getToken();
            if (!currentToken) {
                return;
            }

            // 检查是否正在刷新
            if (TokenManager.isRefreshing) {
                console.log('Token正在刷新中，跳过本次检查');
                return;
            }

            // 检查token是否即将过期
            if (TokenManager.isTokenExpiringSoon()) {
                console.log('Token即将过期，开始自动刷新...');
                await TokenManager.refreshToken();
                console.log('Token自动刷新成功');
            }
        } catch (error) {
            console.error('Token自动刷新失败:', error);

            // 根据错误类型决定处理方式
            if (error.message?.includes('无refresh_token') || error.response?.status === 401) {
                // 无效的refresh_token，执行登出
                console.log('Refresh token无效，执行登出');
                await TokenManager.logout();
            } else {
                // 网络错误等，可以重试，不立即跳转登录页
                console.log('Token刷新遇到网络错误，将在下次检查时重试');
            }
        }
    };

    // 每60秒检测一次（降低检测频率，因为有axios拦截器兜底）
    useIntervalFn(checkAndRefresh, 60 * 1000, { immediate: true });

    return {
        checkAndRefresh,
        // 暴露TokenManager的一些方法供外部使用
        isTokenValid: () => TokenManager.isTokenValid(),
        isTokenExpiringSoon: () => TokenManager.isTokenExpiringSoon(),
        getTokenExpireTime: () => TokenManager.getTokenExpireTime(),
    };
}
