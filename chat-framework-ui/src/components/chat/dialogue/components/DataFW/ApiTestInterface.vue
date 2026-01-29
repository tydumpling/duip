<template>
    <thinkingContentStep :stepTitle="stepTitle">
        <template #content>
            <div class="api-test-container">
                <!-- 测试接口输入部分 -->
                <div class="test-section">
                    <div class="test-label">
                        <span class="label-text">请输入以下参数后，点击调用测试接口：</span>
                    </div>

                    <!-- 参数输入区域 -->
                    <div class="params-input-area">
                        <div v-for="(param, index) in testParams" :key="index" class="param-item">
                            <div class="param-label">
                                <span class="param-name">{{ param.name }}</span>
                                <span v-if="param.isRequired === '1'" class="required-mark">*</span>
                                <span v-if="param.apiDescribe" class="param-description">{{ param.apiDescribe }}</span>
                            </div>
                            <div class="param-input-wrapper">
                                <el-input
                                    v-model="param.defaultValue"
                                    :placeholder="`请输入${param.name}`"
                                    size="default"
                                    class="param-input"
                                    clearable
                                />
                            </div>
                        </div>
                    </div>

                    <!-- 提示文本 -->
                    <div class="tip">
                        <span class="tip-text">接口URL：{{ apiUrl }}</span>
                    </div>
                    <div class="tip">
                        <span class="tip-text">点击"调用"按钮，接口测试结果即到呈现，帮助你精准完善测试情况。</span>
                    </div>

                    <!-- 调用按钮 -->
                    <div class="action-button">
                        <el-button type="primary" @click="handleGenerateResult" class="generate-btn">调用</el-button>
                    </div>
                </div>
            </div>
        </template>
    </thinkingContentStep>
</template>

<script setup>
import { ref, onMounted, toRefs } from 'vue';
import { ElMessage } from 'element-plus';
import thinkingContentStep from '@/components/chat/dialogue/common/thinkingContentStep.vue';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';
import { apiTestNew } from '@/api/chat/dialogue/data-service-util-api';

const { setRightPanel } = useRightPanelStore();

defineOptions({
    name: 'ApiTestInterface',
});

/**
 * @description API测试接口组件，用于测试API接口并调用
 */
const props = defineProps({
    /** 步骤标题 */
    stepTitle: {
        type: String,
        default: '返回接口调用',
    },

    /** 测试参数配置 */
    paramConfig: {
        type: Array,
        default: () => [{ name: 'xxxx', value: '', placeholder: '请输入参数值' }],
    },
    /** API信息 */
    apiInfo: {
        type: Object,
        default: () => ({}),
    },
    data: {
        type: Object,
        default: () => ({ result: { entity: { genMethod: {} } } }),
    },
});

const { expression: sql } = toRefs(props.data.result.entity.genMethod);
const { url: apiUrl } = toRefs(props.data.result.entity);

const testParams = ref([]);

/**
 * @description 初始化测试参数
 */
const initTestParams = () => {
    // 深拷贝inParams，避免直接修改原始数据
    const inParams = props.data.result.entity.genMethod.inParams || [];
    testParams.value = JSON.parse(JSON.stringify(inParams));
};

// 组件挂载时初始化参数
onMounted(() => {
    initTestParams();
});

/**
 * @description 生成API测试结果，校验参数并发送测试请求
 */
/**
 * @description 生成API测试结果，将每个参数的item.name作为键，item.defaultValue作为值
 */
const handleGenerateResult = async () => {
    const data = props.data.result.entity;
    const url = `${encodeBase64Url(data.context)}/${encodeBase64Url(data.genMethod.name)}`;
    const params = {};
    testParams.value.forEach(item => {
        params[item.name] = item.defaultValue;
    });
    try {
        const { data: result } = await apiTestNew(url, params);
        setRightPanel('ApiTestResult', {
            title: '数据预览',
            data: result.data,
            visible: true,
        });
    } catch (error) {
        ElMessage.error(error.message);
    }
};

const encodeBase64Url = str => {
    // 先用 encodeURIComponent 确保正确处理 Unicode（如 emoji）
    const utf8Bytes = new TextEncoder().encode(str);
    let binary = '';
    utf8Bytes.forEach(byte => (binary += String.fromCharCode(byte)));

    // 标准 Base64
    let base64 = btoa(binary);

    // 转为 Base64URL：替换 + → -, / → _, 去掉 =
    return base64.replace(/\+/g, '-').replace(/\//g, '_').replace(/=/g, '');
};
</script>

<style scoped lang="scss">
.api-test-container {
    padding: 20px;
    background-color: #fafafa;
    border-radius: 8px;

    .sql-section {
        margin-bottom: 24px;

        .sql-label {
            display: flex;
            align-items: center;
            margin-bottom: 12px;

            .label-text {
                font-size: 14px;
                color: #606266;
                font-weight: 500;
                margin-right: 8px;
            }

            .sql-expression {
                font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
                background-color: #f1f2f6;
                color: #476582;
                padding: 4px 8px;
                border-radius: 4px;
                font-size: 12px;
                word-break: break-all;
            }
        }
    }

    .test-section {
        .test-label {
            margin-bottom: 16px;

            .label-text {
                font-size: 14px;
                color: #606266;
                line-height: 1.5;
            }
        }

        .params-input-area {
            background-color: #f8f9fa;
            border-radius: 8px;
            padding: 20px;
            margin-bottom: 16px;
            border: 1px solid #e4e7ed;

            .param-item {
                margin-bottom: 20px;

                &:last-child {
                    margin-bottom: 0;
                }

                .param-label {
                    display: flex;
                    align-items: center;
                    margin-bottom: 8px;

                    .param-name {
                        font-size: 14px;
                        color: #303133;
                        font-weight: 500;
                        background-color: #f1f2f6;
                        color: #476582;
                        padding: 4px 8px;
                        border-radius: 4px;
                        font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
                        font-size: 13px;
                    }

                    .required-mark {
                        color: #f56c6c;
                        font-size: 16px;
                        margin-left: 4px;
                        font-weight: bold;
                    }

                    .param-description {
                        color: #909399;
                        font-size: 12px;
                        margin-left: 8px;
                        font-style: italic;
                    }
                }

                .param-input-wrapper {
                    .param-input {
                        :deep(.el-input__wrapper) {
                            border-radius: 6px;
                            border: 1px solid #dcdfe6;
                            box-shadow: none;
                            transition: all 0.3s ease;

                            &:hover {
                                border-color: #c0c4cc;
                            }

                            &.is-focus {
                                border-color: #409eff;
                                box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.1);
                            }
                        }

                        :deep(.el-input__inner) {
                            font-size: 14px;
                            color: #303133;
                        }
                    }

                    // 数字输入框样式
                    :deep(.el-input-number) {
                        width: 100%;

                        .el-input__wrapper {
                            border-radius: 6px;
                            border: 1px solid #dcdfe6;
                            box-shadow: none;
                            transition: all 0.3s ease;

                            &:hover {
                                border-color: #c0c4cc;
                            }

                            &.is-focus {
                                border-color: #409eff;
                                box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.1);
                            }
                        }
                    }

                    // 开关样式
                    :deep(.el-switch) {
                        .el-switch__core {
                            border-radius: 20px;
                        }
                    }
                }
            }
        }

        .test-tip {
            margin-bottom: 20px;
            padding: 12px 16px;
            background-color: #e7f3ff;
            border-left: 4px solid #409eff;
            border-radius: 4px;

            .tip-text {
                font-size: 14px;
                color: #606266;
                line-height: 1.5;
            }
        }

        .action-button {
            display: flex;
            justify-content: center;

            .generate-btn {
                padding: 10px 32px;
                font-size: 14px;
                border-radius: 6px;
                background: linear-gradient(90deg, #00c8ff 0%, #1570ef 100%);
                border: none;
                font-weight: 500;

                &:hover {
                    opacity: 0.9;
                    transform: translateY(-1px);
                    box-shadow: 0 4px 12px rgba(64, 158, 255, 0.3);
                }

                &:active {
                    transform: translateY(0);
                }

                &.is-loading {
                    opacity: 0.7;
                }
            }
        }
    }
}
</style>
