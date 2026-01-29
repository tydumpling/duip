import router from './router/';
import store from './store';
import NProgress from 'nprogress'; // progress bar
import 'nprogress/nprogress.css'; // progress bar style
NProgress.configure({ showSpinner: false });
const lockPage = '/lock'; //锁屏页
import { useUserStore } from '@/components/chat/dialogue/store/modules/user';
import { TokenManager } from '@/utils/tokenManager';

import { ROUTER_WHITE_LIST } from '@/components/chat/dialogue/config';
router.beforeEach(async (to, from, next) => {
    // 白名单路由优先检查，快速通过，避免不必要的操作
    if (ROUTER_WHITE_LIST.includes(to.path)) {
        return next();
    }

    const meta = to.meta || {};
    const userStore = useUserStore();

    const isMenu = meta.menu === undefined ? to.query.menu : meta.menu;
    store.commit('SET_IS_MENU', isMenu === undefined);

    // 检查token有效性
    const hasValidToken = TokenManager.isTokenValid() && userStore.token;

    if (hasValidToken) {
        if (store.getters.isLock && to.path !== lockPage) {
            //如果系统激活锁屏，全部跳转到锁屏页
            next({ path: lockPage });
        } else if (to.path === '/login') {
            //如果登录成功访问登录页跳转到主页
            next();
        } else {
            // 检查token是否即将过期（可选的预检查，主要依赖axios拦截器）
            if (TokenManager.isTokenExpiringSoon()) {
                console.log('Token即将过期，尝试自动刷新...');
                try {
                    await TokenManager.refreshToken();
                    next();
                } catch (error) {
                    // 刷新失败，跳转登录页
                    console.error('路由守卫中token刷新失败:', error);
                    await TokenManager.logout();
                    next({ path: '/login' });
                }
            } else {
                const meta = to.meta || {};
                const query = to.query || {};
                if (meta.target) {
                    window.open(query.url.replace(/#/g, '&'));
                    return;
                } else if (meta.isTab !== false) {
                    store.commit('ADD_TAG', {
                        name: query.name || to.name,
                        path: to.path,
                        fullPath: to.fullPath,
                        params: to.params,
                        query: to.query,
                        meta: meta,
                    });
                }
                next();
            }
        }
    } else {
        //判断是否需要认证，没有登录访问去登录页
        if (meta.isAuth === false) {
            next();
        } else {
            next({
                path: '/login',
                query: { redirect: to.fullPath },
            });
        }
    }
});

router.afterEach(to => {
    NProgress.done();
    let title = router.$avueRouter.generateTitle(to, { label: 'name' });
    router.$avueRouter.setTitle(title);
    store.commit('SET_IS_SEARCH', false);
});
