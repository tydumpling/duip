import autoImport from 'unplugin-auto-import/vite';

export default function createAutoImport() {
    return autoImport({
        dts: false,
        imports: [
            'vue',
            'vue-router',
            'vuex',
            {
                pinia: [
                    'defineStore',
                    'storeToRefs', // 显式添加 storeToRefs
                ],
            },
            // 添加eventBus的自动导入
            {
                '@/utils/bus.js': [['default', 'eventBus']],
            },
        ],
        // 自动导入hooks目录下的所有函数
        dirs: ['src/components/chat/dialogue/hooks'],
        resolvers: [],
        // 生成ESLint配置
        eslintrc: {
            enabled: true,
            filepath: 'src/types/.eslintrc-auto-import.json', // 生成的文件路径
        },
    });
}
