import { defineStore } from 'pinia';
import { useRouter } from 'vue-router';
import { ref, computed } from 'vue';
import { ElMessageBox } from 'element-plus';
import { useSessionStore } from './session';
import { TokenManager } from '@/utils/tokenManager';

export const useUserStore = defineStore(
    'user',
    () => {
        const token = ref();
        const router = useRouter();
        const session = useSessionStore();

        // 添加刷新状态管理
        const isRefreshing = ref(false);
        const refreshPromise = ref(null);

        const setToken = value => {
            token.value = value;
        };
        const clearToken = () => {
            token.value = void 0;
        };

        const userInfo = ref();
        const setUserInfo = value => {
            userInfo.value = value;
        };
        const clearUserInfo = () => {
            userInfo.value = void 0;
        };
        const avatar = computed(() => {
            if (userInfo.value.avatar.startsWith(import.meta.env.VITE_APP_BASE + '/')) {
                return userInfo.value.avatar;
            } else {
                return import.meta.env.VITE_APP_BASE + '/' + userInfo.value.avatar;
            }
        });
        const logout = () => {
            ElMessageBox.confirm('退出系统, 是否继续?', '提示', {
                confirmButtonText: '确定',
                cancelButtonText: '取消',
                type: 'warning',
            }).then(async () => {
                try {
                    // 使用TokenManager统一处理登出
                    // await TokenManager.logout();
                    router.push({
                        name: '登录页',
                        query: { redirect: router.currentRoute.value.fullPath },
                    });
                    clearToken();
                    session.clearSession();
                } catch (error) {
                    console.error('登出失败:', error);
                    // 强制跳转
                    window.location.href = '/login';
                }
            });
        };
        const toIndex = async () => {
            session.createSessionBtn('index');
        };
        /**
         * @description 跳转到测试页面
         */
        const toCeshi = () => {
            router.push({ path: '/info/index' });
        };

        const login = () => {
            router.push({
                name: '登录页',
                // params: {
                //     isLogin: 'register',
                // },
                query: { redirect: router.currentRoute.value.fullPath },
            });
        };
        /**
         * @description 刷新token - 使用TokenManager统一管理
         */
        const refreshToken = async () => {
            // 如果正在刷新，返回现有的Promise
            if (isRefreshing.value && refreshPromise.value) {
                console.log('Token正在刷新中，等待现有刷新完成...');
                return refreshPromise.value;
            }

            // 开始新的刷新过程
            isRefreshing.value = true;
            refreshPromise.value = _doRefreshToken();

            try {
                const result = await refreshPromise.value;
                return result;
            } finally {
                isRefreshing.value = false;
                refreshPromise.value = null;
            }
        };

        /**
         * @description 执行实际的token刷新逻辑
         */
        const _doRefreshToken = async () => {
            try {
                const newToken = await TokenManager.refreshToken();
                console.log('Token刷新成功');
                return { access_token: newToken };
            } catch (error) {
                console.error('刷新token失败:', error);
                throw error;
            }
        };
        return {
            token,
            userInfo,
            setToken,
            clearToken,
            setUserInfo,
            toCeshi,
            clearUserInfo,
            logout,
            login,
            toIndex,
            avatar,
            refreshToken,
            isRefreshing,
        };
    },
    {
        persist: true,
    }
);
