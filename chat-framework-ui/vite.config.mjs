import { defineConfig, loadEnv } from 'vite';
import { resolve } from 'path';
import createVitePlugins from './vite/plugins';
// https://vitejs.dev/config/

export default ({ mode, command }) => {
    const env = loadEnv(mode, process.cwd());
    const { VITE_APP_ENV, VITE_APP_BASE, VITE_APP_TARGET } = env;
    // 判断是打生产环境包
    const isProd = VITE_APP_ENV === 'production';
    const target = 'http://10.232.241.4:9005';
    // const target = 'http://10.232.241.189:9000';
    // const target = 'http://localhost:9005';

    // 根据是否生产环境，动态设置压缩配置
    const buildConfig = {
        target: 'esnext',
        minify: isProd ? 'terser' : 'esbuild', // 根据环境选择压缩工具
    };

    // 如果是生产环境，添加Terser的配置
    if (isProd) {
        buildConfig.terserOptions = {
            compress: {
                drop_console: true, // 删除 console
                drop_debugger: true, // 删除 debugger
            },
            format: {
                comments: false, // 删除所有注释
            },
        };
        buildConfig.rollupOptions = {
            output: {
                manualChunks: {
                    'element-plus': ['element-plus'],
                    '@smallwei/avue': ['@smallwei/avue'],
                },
            },
        };
    }
    return defineConfig({
        base: VITE_APP_BASE,
        define: {
            __VUE_I18N_FULL_INSTALL__: true,
            __VUE_I18N_LEGACY_API__: true,
            __INTLIFY_PROD_DEVTOOLS__: false,
            // 添加 global 定义，解决 sockjs-client 在浏览器环境中的问题
            global: 'globalThis',
        },
        server: {
            port: 2888,
            proxy: {
                // bx原来的系统管理请求没有做修改, 都指向系统模块
                // 部署的时候，需要在ng配置代理到data-component-system

                '^/api/blade-*': {
                    target: target,
                    changeOrigin: true,
                    rewrite: path => path.replace(/^\/api/, `com-diup-chat`),
                },
                // single模式下需要把所有data-component的服务指向同一个后台服务, cloud 模式下需要注释掉
                '^/api/data-component-util': {
                    target: target,
                    // 修改请求头中的 Host 字段
                    changeOrigin: true,
                    rewrite: path => path.replace(/^\/api\/data-component-[\da-zA-Z]*/, '/data-component-util'),
                    // 启用 WebSocket 代理支持需要使用 WebSocket 进行实时通信时必须设置
                    ws: true,
                },
                '^/api/data-component-catalog': {
                    target: target,
                    changeOrigin: true,
                    rewrite: path => path.replace(/^\/api\/data-component-[\da-zA-Z]*/, '/data-component-catalog'),
                    ws: true,
                },
                '^/api/data-component-aggregation': {
                    target: target,
                    changeOrigin: true,
                    rewrite: path => path.replace(/^\/api\/data-component-[\da-zA-Z]*/, '/data-component-aggregation'),
                    ws: true,
                },
                '^/api/data-component-service': {
                    target: target,
                    changeOrigin: true,
                    rewrite: path => path.replace(/^\/api\/data-component-[\da-zA-Z]*/, '/data-component-service'),
                    ws: true,
                },
                '^/api/data-component-knowledge': {
                    target: target,
                    changeOrigin: true,
                    rewrite: path => path.replace(/^\/api\/data-component-[\da-zA-Z]*/, '/data-component-knowledge'),
                    ws: true,
                },
                '^/api/data-component-indicators': {
                    target: target,
                    changeOrigin: true,
                    rewrite: path => path.replace(/^\/api\/data-component-[\da-zA-Z]*/, '/data-component-indicators'),
                    ws: true,
                },
                '^/api/data-component-*': {
                    target: target,
                    changeOrigin: true,
                    rewrite: path => path.replace(/^\/api\/data-component-[\da-zA-Z]*/, '/com-diup-chat'),
                    ws: true,
                },
                // cloud 模式下,除了系统模块,其他都要把api替换为空字符串
                // 部署的时候，需要在ng配置
                '/api': {
                    target: target,
                    changeOrigin: true,
                    rewrite: path => path.replace(/^\/api/, 'com-diup-chat'),
                    ws: true,
                },
            },
        },
        resolve: {
            alias: {
                '~': resolve(__dirname, './'),
                '@': resolve(__dirname, './src'),
                '@dialogue': resolve(__dirname, './src/components/chat/dialogue'),
                components: resolve(__dirname, './src/components'),
                styles: resolve(__dirname, './src/styles'),
                utils: resolve(__dirname, './src/utils'),
            },
            // 自动解析的文件后缀，添加 .vue 确保省略时能识别
            extensions: ['.mjs', '.js', '.ts', '.jsx', '.tsx', '.json', '.vue'],
            // 自动解析目录中的主文件，index
            mainFiles: ['index'],
        },
        // 添加静态资源处理配置
        assetsInclude: ['**/*.docx', '**/*.xlsx', '**/*.doc', '**/*.xls'],
        css: {
            // PostCSS 配置
            postcss: './postcss.config.js',
            preprocessorOptions: {
                scss: {
                    additionalData: `@use "@/styles/chat/dialogue/colors.scss" as *;`,

                    quietDeps: true,
                    logger: {
                        warn: () => {},
                        debug: () => {},
                        info: () => {},
                    },
                },
            },
            devSourcemap: true,
        },
        plugins: createVitePlugins(env, command === 'build'),
        build: buildConfig,
        optimizeDeps: {
            esbuildOptions: {
                target: 'esnext',
            },
        },
    });
};
