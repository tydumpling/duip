<template>
    <div class="json-response-demo">
        <div class="response-examples">
            <div class="example-item">
                <h3 class="example-title">成功响应示例：</h3>
                <XMarkdown :markdown="successMd" />
            </div>

            <div class="example-item">
                <h3 class="example-title">失败响应示例：</h3>
                <XMarkdown :markdown="failedMd" />
            </div>
        </div>
    </div>
</template>

<script setup>
import { XMarkdown } from 'vue-element-plus-x';
import { transMarkdownCode } from './index.js';
const successMd = `
\`\`\`json
{
    "code": 200,
    "success": true,
    "data": {},
    "msg": "操作成功"
}
\`\`\`
`;
const failedMd = `
\`\`\`json
{
    "code": 400,
    "success": false,
    "data": null,
    "msg": "鉴权失败"
}
\`\`\`
`;
defineOptions({
    name: 'ApiGenerate',
});
const props = defineProps({
    /** 步骤标题 */
    stepTitle: {
        type: String,
        default: 'API生成',
    },
    data: {
        type: Object,
        default: () => ({ result: { entity: { genMethod: {} } } }),
    },
});
</script>

<style scoped lang="scss">
.json-response-demo {
    padding: 10px 0;
    border-radius: 8px;

    .response-examples {
        display: flex;
        flex-wrap: wrap;

        .example-item {
            flex: 1;
            min-width: 300px;
            border-radius: 6px;

            .example-title {
                font-size: 16px;
                padding: 0 10px;

                font-weight: 600;
                color: #409eff;

                padding-bottom: 8px;
            }
        }
    }
}
</style>
