import { getToken, setToken, removeToken, getRefreshToken, removeRefreshToken } from '@/utils/auth';
import { getStore, setStore } from '@/utils/store';
import dayjs from 'dayjs';
import { refreshToken as apiRefreshToken } from '@/api/user';
import { ElMessage } from 'element-plus';
import { useUserStore } from '@/components/chat/dialogue/store/modules/user';
import store from '@/store';

export class TokenManager {
    // 刷新状态锁
    static isRefreshing = false;
    // 等待刷新的请求队列
    static refreshQueue = [];
    // token配置
    static config = {
        TOKEN_EXPIRE_SECONDS: 60 * 60 * 2, // 2小时
        REFRESH_THRESHOLD: 60 * 5, // 剩5分钟自动刷新
        MAX_RETRY_COUNT: 3, // 最大重试次数
    };

    /**
     * @description 检查token是否有效
     */
    static isTokenValid() {
        const token = getToken();
        return !!token;
    }

    /**
     * @description 检查token是否即将过期
     */
    static isTokenExpiringSoon() {
        const tokenData = getStore({ name: 'token' }) || {};
        if (!tokenData || !tokenData.datetime) {
            return false;
        }

        const lastTime = dayjs(tokenData.datetime);
        const now = dayjs();
        const diff = now.diff(lastTime, 'seconds');

        return diff >= this.config.TOKEN_EXPIRE_SECONDS - this.config.REFRESH_THRESHOLD;
    }

    /**
     * @description 检查token是否已过期
     */
    static isTokenExpired() {
        const tokenData = getStore({ name: 'token' }) || {};
        if (!tokenData || !tokenData.datetime) {
            return true;
        }

        const lastTime = dayjs(tokenData.datetime);
        const now = dayjs();
        const diff = now.diff(lastTime, 'seconds');

        return diff >= this.config.TOKEN_EXPIRE_SECONDS;
    }

    /**
     * @description 更新token存储时间
     */
    static updateTokenTime(token) {
        if (token) {
            setToken(token);
            setStore({
                name: 'token',
                content: {
                    token: token,
                    datetime: dayjs().format(),
                },
            });
        }
    }

    /**
     * @description 清除token相关数据
     */
    static clearTokenData() {
        removeToken();
        removeRefreshToken();
        setStore({ name: 'token', content: null });
        this.isRefreshing = false;
        this.refreshQueue = [];
    }
    static async logout() {
        // this.clearTokenData();
    }
    /**
     * @description 获取token剩余时间（秒）
     */
    static getTokenExpireTime() {
        const tokenData = getStore({ name: 'token' }) || {};
        if (!tokenData || !tokenData.datetime) {
            return 0;
        }

        const lastTime = dayjs(tokenData.datetime);
        const now = dayjs();
        const diff = now.diff(lastTime, 'seconds');

        return Math.max(0, this.config.TOKEN_EXPIRE_SECONDS - diff);
    }

    /**
     * @description 刷新token
     */
    static async refreshToken() {
        // 如果正在刷新，返回刷新Promise
        if (this.isRefreshing) {
            return new Promise((resolve, reject) => {
                this.refreshQueue.push({ resolve, reject });
            });
        }

        this.isRefreshing = true;

        try {
            // 获取用户信息和refresh_token
            const userInfo = this.getUserInfo();
            const refresh_token = getRefreshToken() || userInfo?.refresh_token;

            if (!refresh_token) {
                throw new Error('无refresh_token');
            }

            console.log('开始刷新token...');
            const res = await apiRefreshToken(refresh_token, userInfo?.tenant_id, userInfo?.dept_id, userInfo?.role_id);

            const data = res.data;
            if (data.access_token) {
                // 更新token
                this.updateTokenTime(data.access_token);

                // 更新用户信息
                this.updateUserInfo(data);

                console.log('Token刷新成功');

                // 处理等待队列
                this.refreshQueue.forEach(({ resolve }) => resolve(data.access_token));
                this.refreshQueue = [];

                return data.access_token;
            } else {
                throw new Error('刷新token响应数据异常');
            }
        } catch (error) {
            console.error('刷新token失败:', error);

            // 处理等待队列
            this.refreshQueue.forEach(({ reject }) => reject(error));
            this.refreshQueue = [];

            // 刷新失败，清除所有状态
            this.clearTokenData();
            throw error;
        } finally {
            this.isRefreshing = false;
        }
    }

    /**
     * @description 获取用户信息
     */
    static getUserInfo() {
        try {
            const userStore = useUserStore();
            if (userStore.userInfo) {
                return userStore.userInfo;
            }
        } catch (e) {
            console.warn('无法从Pinia获取用户信息:', e);
        }

        try {
            return store.getters.userInfo;
        } catch (e) {
            console.warn('无法从Vuex获取用户信息:', e);
        }

        return null;
    }

    /**
     * @description 更新用户信息到各个store
     */
    static updateUserInfo(data) {
        try {
            // 更新Pinia store

            const userStore = useUserStore();
            userStore.setToken(data.access_token);
            userStore.setUserInfo(data);
        } catch (e) {
            console.warn('无法更新Pinia store:', e);
        }

        try {
            store.commit('SET_TOKEN', data.access_token);
            if (data.refresh_token) {
                store.commit('SET_REFRESH_TOKEN', data.refresh_token);
            }
            store.commit('SET_USER_INFO', data);
        } catch (e) {
            console.warn('无法更新Vuex store:', e);
        }
    }
}
