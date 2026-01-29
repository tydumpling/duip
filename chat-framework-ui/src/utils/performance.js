/**
 * @description 性能监控工具
 */

/**
 * @description 监控页面加载性能
 */
export const monitorPageLoad = () => {
    if (typeof window === 'undefined') return;

    window.addEventListener('load', () => {
        const navigation = performance.getEntriesByType('navigation')[0];
        const paint = performance.getEntriesByType('paint');

        const metrics = {
            // DNS查询时间
            dns: navigation.domainLookupEnd - navigation.domainLookupStart,
            // TCP连接时间
            tcp: navigation.connectEnd - navigation.connectStart,
            // 请求响应时间
            request: navigation.responseEnd - navigation.requestStart,
            // DOM解析时间
            domParse: navigation.domContentLoadedEventEnd - navigation.domContentLoadedEventStart,
            // 页面完全加载时间
            loadComplete: navigation.loadEventEnd - navigation.loadEventStart,
            // 首次内容绘制时间
            fcp: paint.find(entry => entry.name === 'first-contentful-paint')?.startTime || 0,
            // 最大内容绘制时间
            lcp: 0,
        };

        // 获取LCP
        const observer = new PerformanceObserver(list => {
            const entries = list.getEntries();
            const lastEntry = entries[entries.length - 1];
            metrics.lcp = lastEntry.startTime;
        });
        observer.observe({ entryTypes: ['largest-contentful-paint'] });

        console.log('🚀 页面性能指标:', metrics);

        // 性能警告
        if (metrics.fcp > 2000) {
            console.warn('⚠️ 首次内容绘制时间过长:', metrics.fcp + 'ms');
        }
        if (metrics.lcp > 4000) {
            console.warn('⚠️ 最大内容绘制时间过长:', metrics.lcp + 'ms');
        }

        return metrics;
    });
};

/**
 * @description 监控资源加载性能
 */
export const monitorResourceLoad = () => {
    if (typeof window === 'undefined') return;

    const observer = new PerformanceObserver(list => {
        list.getEntries().forEach(entry => {
            if (entry.duration > 1000) {
                console.warn(`⚠️ 资源加载缓慢: ${entry.name} (${entry.duration.toFixed(2)}ms)`);
            }
        });
    });

    observer.observe({ entryTypes: ['resource'] });
};

/**
 * @description 监控长任务
 */
export const monitorLongTasks = () => {
    if (typeof window === 'undefined') return;

    const observer = new PerformanceObserver(list => {
        list.getEntries().forEach(entry => {
            if (entry.duration > 50) {
                console.warn(`⚠️ 长任务检测: ${entry.duration.toFixed(2)}ms`);
            }
        });
    });

    observer.observe({ entryTypes: ['longtask'] });
};

/**
 * @description 初始化性能监控
 */
export const initPerformanceMonitoring = () => {
    monitorPageLoad();
    monitorResourceLoad();
    monitorLongTasks();
};

/**
 * @description 获取性能报告
 */
export const getPerformanceReport = () => {
    if (typeof window === 'undefined') return null;

    const navigation = performance.getEntriesByType('navigation')[0];
    const paint = performance.getEntriesByType('paint');
    const resources = performance.getEntriesByType('resource');

    return {
        navigation,
        paint,
        resources: resources.filter(r => r.duration > 100), // 只显示耗时超过100ms的资源
        memory: performance.memory
            ? {
                  used: Math.round(performance.memory.usedJSHeapSize / 1024 / 1024) + 'MB',
                  total: Math.round(performance.memory.totalJSHeapSize / 1024 / 1024) + 'MB',
                  limit: Math.round(performance.memory.jsHeapSizeLimit / 1024 / 1024) + 'MB',
              }
            : null,
    };
};
