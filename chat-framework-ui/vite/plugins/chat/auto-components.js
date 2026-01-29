import Components from 'unplugin-vue-components/vite';

import { AntDesignVueResolver, ElementPlusResolver } from 'unplugin-vue-components/resolvers';

export default function createAutoComponents() {
    return Components({
        dts: false,
        resolvers: [AntDesignVueResolver(), ElementPlusResolver()],
        dirs: ['src/components/chat/dialogue'],
        deep: true,
        directoryAsNamespace: true, // 子目录命名空间前缀
    });
}
