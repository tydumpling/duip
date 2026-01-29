import vue from '@vitejs/plugin-vue';
import eslint from 'vite-plugin-eslint';
// 插件配置
import createAutoImport from './chat/auto-import';
import createCompression from './compression';
import createSetupExtend from './setup-extend';
import createUnoCSS from './createUnoCSS';
import createAutoComponents from './chat/auto-components';

export default function createVitePlugins(viteEnv, isBuild = false) {
    const vitePlugins = [vue(), createAutoImport(), createAutoComponents(), createUnoCSS(), createSetupExtend()];

    if (!isBuild) {
        vitePlugins.unshift(
            eslint({
                include: ['src/**/*.js', 'src/**/*.vue'],
                exclude: ['node_modules', 'dist'],
                cache: false,
                emitWarning: true,
                emitError: false,
                failOnError: false,
                failOnWarning: false,
            })
        );
    }

    if (isBuild) {
        vitePlugins.push(...createCompression(viteEnv));
    }

    return vitePlugins;
}
