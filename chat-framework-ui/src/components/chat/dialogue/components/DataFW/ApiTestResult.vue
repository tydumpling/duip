<template>
    <div>
        <div class="json-response-demo">
            <div class="response-examples">
                <div class="markdown-container">
                    <XMarkdown :markdown="transMarkdownCode(data || '查询结果为空')" />
                </div>
            </div>
        </div>
    </div>
</template>

<script setup>
import { XMarkdown } from 'vue-element-plus-x';
import { transMarkdownCode } from './index.js';

defineOptions({
    name: 'ApiTestResult',
});
const props = defineProps({
    /** 步骤标题 */
    stepTitle: {
        type: String,
        default: '接口方法测试结果',
    },

    data: {
        type: Object,
        default: () => ({}),
    },
});
</script>

<style scoped lang="scss">
.json-response-demo {
    border-radius: 8px;
    display: flex;
    width: 100%;
    height: 100%;

    .response-examples {
        display: flex;
        flex: 1;
        gap: 20px;
        flex-wrap: wrap;
        min-width: 350px;
        width: 100%;
        height: 100%;

        .markdown-container {
            width: 100%;
            height: 100%;
            min-height: 200px;
            display: flex;
            flex-direction: column;
        }

        .example-item {
            flex: 1;
            min-width: 300px;
            border-radius: 6px;
            padding: 16px;
            box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);

            .example-title {
                font-size: 16px;
                font-weight: 600;
                color: #409eff;
                margin: 0 0 12px 0;
                padding-bottom: 8px;
                border-bottom: 2px solid #e0e0e0;
            }
        }
    }
}

// 全局样式覆盖，确保 XMarkdown 占满容器
:global(.xmarkdown) {
    width: 100% !important;
    max-width: none !important;

    pre {
        width: 100% !important;
        max-width: none !important;
        margin: 0 !important;
    }

    code {
        width: 100% !important;
        max-width: none !important;
    }
}
</style>
