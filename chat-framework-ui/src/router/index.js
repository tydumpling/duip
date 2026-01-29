import { createRouter, createWebHistory } from 'vue-router';
import PageRouter from './page/';
import ViewsRouter from './views/chat/';
import AvueRouter from './avue-router';
import i18n from '@/lang';
import Store from '@/store/';

//创建路由
let routes = [...PageRouter, ...ViewsRouter];
// 动态加载 views 目录下的其他路由文件
// 使用 eager: true 确保路由在初始化时可用，但路由配置文件很小，不会影响性能
const viewRouters = import.meta.glob('./views/chat/*.js', { eager: true });
Object.keys(viewRouters).forEach(key => {
    // 排除已通过 ViewsRouter 导入的 index.js
    if (!key.includes('index.js')) {
        routes.push(...viewRouters[key].default);
    }
});
// 将新路由添加到现有路由中
routes = [...routes];

const Router = createRouter({
    base: import.meta.env.VITE_APP_BASE,
    history: createWebHistory(import.meta.env.VITE_APP_BASE),
    routes: routes,
});

AvueRouter.install({
    store: Store,
    router: Router,
    i18n: i18n,
});

// 异步执行 formatRoutes，避免阻塞路由初始化
// 使用 nextTick 确保路由已经准备好，但不阻塞首屏渲染
if (Store.getters.menuAll && Store.getters.menuAll.length > 0) {
    // 延迟执行，让路由先初始化完成，提升首屏加载速度
    Promise.resolve().then(() => {
        Router.$avueRouter.formatRoutes(Store.getters.menuAll, true);
    });
}

export function resetRouter() {
    // 重置路由 比如用于身份验证失败，需要重新登录时 先清空当前的路有权限
    const newRouter = createRouter();
    Router.matcher = newRouter.matcher; // reset router
    AvueRouter.install(Vue, {
        router: Router,
        store: Store,
        i18n: i18n,
    });
}

export default Router;
