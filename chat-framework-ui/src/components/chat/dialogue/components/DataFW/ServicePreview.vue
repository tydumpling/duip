<template>
    <div class="service-preview">
        <!-- 服务基本信息 -->
        <ServiceBasicInfo :data="draftData" :readonly="internalReadonly" @update:data="handleDataUpdate" />

        <!-- 响应示例 -->
        <div class="response-examples">
            <ApiGenerate />
        </div>

        <!-- 输入参数 -->
        <div class="input-parameters">
            <ParametersTable
                type="input"
                :parameters="inputParametersRaw"
                :readonly="internalReadonly"
                title="输入参数"
                @update:parameters="handleInputParametersUpdate"
            />
        </div>

        <!-- 输出参数 -->
        <div class="output-parameters">
            <ParametersTable
                type="output"
                :parameters="outputParametersRaw"
                :readonly="internalReadonly"
                title="输出参数"
                @update:parameters="handleOutputParametersUpdate"
            />
        </div>

        <!-- 操作按钮 -->
        <ActionButtons
            :show="!internalReadonly"
            :buttons="localActionButtons"
            @button-click="handleActionButtonClick"
        />

        <div v-if="showServiceTest && !internalReadonly" class="service-test-section">
            <h3 class="section-title">服务接口调用:</h3>
            <div class="test-tip">
                <span class="tip-text">请输入以下参数后,点击调用,查看数据调用结果:</span>
            </div>

            <!-- 参数输入区域 -->
            <div class="params-input-area">
                <div v-for="(param, index) in testParams" :key="index" class="param-item">
                    <div class="param-label">
                        <span class="param-name">{{ param.name }}:</span>
                        <span v-if="param.required === '是'" class="required-mark">*</span>
                    </div>
                    <el-input
                        v-model="param.testValue"
                        :placeholder="`请输入`"
                        size="default"
                        class="param-input"
                        clearable
                    />
                </div>
            </div>

            <!-- 接口URL显示 -->
            <div class="api-url-display">接口URL:{{ apiUrl }}</div>

            <!-- 调用按钮 -->
            <div class="call-button-wrapper">
                <el-button type="primary" :loading="isCalling" @click="handleServiceCall" class="call-btn">
                    调用
                </el-button>
            </div>
        </div>
        <div v-if="showResult && !internalReadonly">
            <XMarkdown :markdown="transMarkdownCode(resultContent)" />
        </div>
    </div>
</template>

<script setup>
defineOptions({
    name: 'ServicePreview',
});

import { reactive, computed, watch, toRefs, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { useDebounceFn } from '@vueuse/core';
import { useEditButtonManager } from '@/components/chat/dialogue/components/DataCatalog/useEditButtonManager';
import {
    checkDetailListMap,
    currentMessageId,
    updatePreviewData,
    updateCheckDetailList,
    currentViewItem,
} from '@/components/chat/dialogue/components/DataCatalog/righStore.js';
import { XMarkdown } from 'vue-element-plus-x';
import ApiGenerate from './ApiGenerate.vue';
import ActionButtons from '@/components/chat/dialogue/common/ActionButtons.vue';
import ServiceBasicInfo from './ServiceBasicInfo.vue';
import ParametersTable from '@/components/chat/dialogue/common/ParametersTable.vue';
import { transMarkdownCode } from './index.js';
import { apiTestBefore, apiTestNew, genSql } from '@/api/chat/dialogue/data-service-util-api';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';

// 使用编辑按钮管理器
const editButtonManager = useEditButtonManager();

// 获取右侧面板 store
const rightPanelStore = useRightPanelStore();

const props = defineProps({
    data: {
        type: Object,
        default: () => ({}),
    },
    readonly: {
        type: Boolean,
        default: true,
    },
    actionButtons: {
        type: Array,
        default: () => [],
    },
    /** 是否隐藏右上角编辑按钮（从修改按钮打开时使用） */
    hideEditButton: {
        type: Boolean,
        default: false,
    },
});

const state = reactive({
    // 草稿态数据，避免未点击"确定"就影响左侧列表
    draftData: {},
    internalReadonly: props.readonly,
    // 是否显示服务接口调用区域
    showServiceTest: false,
    // 测试参数值
    testParams: [],
    // 是否正在调用
    isCalling: false,
    // 调用结果
    showResult: null,
    resultContent: '',
});

// 解构以便在模板中使用
const { draftData, internalReadonly, showServiceTest, testParams, isCalling, showResult, resultContent } =
    toRefs(state);

// 深拷贝到草稿，防止直接引用导致未保存即生效
watch(
    () => props.data,
    newData => {
        try {
            // 这里使用 JSON 深拷贝，数据为普通对象即可满足
            state.draftData = JSON.parse(JSON.stringify(newData || {}));
            // 确保 genMethod 结构存在
            if (!state.draftData.genMethod) {
                state.draftData.genMethod = {
                    inParams: [],
                    outParams: [],
                };
            } else {
                // 确保 inParams 和 outParams 存在
                if (!state.draftData.genMethod.inParams) {
                    state.draftData.genMethod.inParams = [];
                }
                if (!state.draftData.genMethod.outParams) {
                    state.draftData.genMethod.outParams = [];
                }
            }
        } catch (e) {
            // 回退到浅拷贝以保证不崩溃
            state.draftData = { ...(newData || {}) };
            // 确保 genMethod 结构存在
            if (!state.draftData.genMethod) {
                state.draftData.genMethod = {
                    inParams: [],
                    outParams: [],
                };
            } else {
                // 确保 inParams 和 outParams 存在
                if (!state.draftData.genMethod.inParams) {
                    state.draftData.genMethod.inParams = [];
                }
                if (!state.draftData.genMethod.outParams) {
                    state.draftData.genMethod.outParams = [];
                }
            }
        }
    },
    {
        immediate: true,
        deep: true,
    }
);

// 监听只读状态变化
watch(
    () => props.readonly,
    newVal => {
        state.internalReadonly = newVal;
        state.showResult = null;
    },
    { immediate: true }
);

/**
 * @description 输入参数原始数据（用于ParametersTable组件）
 */
const inputParametersRaw = computed(() => {
    return state.draftData.genMethod?.inParams || [];
});

/**
 * @description 输出参数原始数据（用于ParametersTable组件）
 */
const outputParametersRaw = computed(() => {
    return state.draftData.genMethod?.outParams || [];
});

/**
 * @description 操作按钮配置
 */
const defaultActionButtons = ref([
    {
        key: 'handleCancel',
        text: '取消',
        type: 'default',
        size: 'default',
        disabled: false,
    },
    {
        key: 'handleTest',
        text: '连接测试',
        type: 'success',
        size: 'default',
        disabled: false,
    },
    {
        key: 'handleApiPreview',
        text: '预览',
        type: 'warning',
        size: 'default',
        disabled: false,
    },
    {
        key: 'handleConfirm',
        text: '确定',
        type: 'primary',
        size: 'default',
        disabled: false,
    },
]);
const localActionButtons = computed(() =>
    props.actionButtons.length > 0 ? props.actionButtons : defaultActionButtons.value
);
/**
 * @description 处理子组件数据更新
 * @param {Object} updatedData - 更新后的数据
 */
const handleDataUpdate = updatedData => {
    // 确保顶层的 name 字段与 genMethod.nameCn 保持同步（仅在编辑模式下）
    if (!state.internalReadonly && updatedData.genMethod?.nameCn) {
        updatedData.name = updatedData.genMethod.nameCn;
    }
    state.draftData = updatedData;
};

/**
 * @description 处理操作按钮点击事件
 * @param {Object} button - 按钮配置对象
 */
const handleActionButtonClick = button => {
    if (button.key === 'handleCancel') {
        handleCancel();
    } else if (button.key === 'handleTest') {
        handleTest();
    } else if (button.key === 'handleApiPreview') {
        handleApiPreview();
    } else if (button.key === 'handleConfirm') {
        handleConfirm();
    }
};

/**
 * @description 处理连接测试（预览）
 */
const handleTest = () => {
    // 切换显示状态
    state.showServiceTest = !state.showServiceTest;
    state.showResult = null;

    initTestParams();
};
function simplifyApiConfig(fullConfig) {
    // 1. 只处理 inParams 的第一个元素，并只保留指定字段
    const simplifiedInParams = fullConfig.inParams.map(param => ({
        name: param.name,
        position: param.position,
        type: param.type,
        defaultValue: param.defaultValue,
        // apiDescribe: param.apiDescribe,
    }));

    const simplifiedConfig = {
        inParams: simplifiedInParams,
        name: fullConfig.name,
        nameCn: fullConfig.nameCn,
        description: fullConfig.description,
        methodType: fullConfig.methodType,
        genDatasource: fullConfig.genDatasource,
        // genSchema: fullConfig.genSchema,
        genSchema: '',
        genTableName: fullConfig.genTableName,
        expression: fullConfig.expression,
        outParams: fullConfig.outParams,
    };

    return simplifiedConfig;
}
/**
 * @description 预览功能
 */
const handleApiPreview = async () => {
    try {
        const params = simplifyApiConfig(state.draftData.genMethod);

        const { data } = await apiTestBefore(params);
        showServiceTest.value = false;
        state.showResult = true;
        state.resultContent = data;
    } catch (error) {}
};

/**
 * @description 初始化测试参数
 */
const initTestParams = () => {
    const params = state.draftData.genMethod?.inParams || [];
    console.log('initTestParams ~ params:', state.draftData);
    state.testParams = params;
};

/**
 * @description 根据输入参数生成SQL
 */
const generateSqlFromParams = async () => {
    if (state.internalReadonly) return;

    try {
        // 确保 genMethod 存在
        if (!state.draftData.genMethod) {
            return;
        }

        // 检查是否有必要的配置信息
        const methodData = state.draftData.genMethod;
        if (!methodData.genDatasource || !methodData.genTableName) {
            return;
        }

        // 构建请求参数，使用和 apiTestBefore 相同的格式
        const params = simplifyApiConfig(methodData);

        // 调用 genSql API
        const response = await genSql(params);

        // 处理返回的 SQL 数据
        let sqlContent = '';
        if (response?.data) {
            // 如果返回的是 { data: { data: '...' } } 格式
            if (response.data.data) {
                sqlContent = response.data.data;
            }
            // 如果返回的是 { data: '...' } 格式
            else if (typeof response.data === 'string') {
                sqlContent = response.data;
            }
            // 如果返回的是其他对象格式，尝试获取 expression 字段
            else if (response.data.expression) {
                sqlContent = response.data.expression;
            }
        }

        // 将返回的 SQL 设置到 expression 中
        if (sqlContent) {
            // 确保 genMethod 对象存在
            if (!state.draftData.genMethod) {
                state.draftData.genMethod = {};
            }
            state.draftData.genMethod.expression = sqlContent;

            // 触发数据更新，确保 ServiceBasicInfo 组件能够接收到更新
            handleDataUpdate({ ...state.draftData });
        }
    } catch (error) {
        console.error('生成SQL失败:', error);
        // 不显示错误提示，避免干扰用户操作
    }
};

/**
 * @description 防抖版本的生成SQL函数，用于输入参数变化时自动调用
 */
const debouncedGenerateSql = useDebounceFn(generateSqlFromParams, 1000);

/**
 * @description 处理输入参数更新
 * @param {Array} newParams - 新的输入参数列表
 */
const handleInputParametersUpdate = newParams => {
    if (state.internalReadonly) return;

    // 确保 genMethod 存在
    if (!state.draftData.genMethod) {
        state.draftData.genMethod = {};
    }

    state.draftData.genMethod.inParams = newParams;

    // 输入参数变化时自动生成SQL表达式
    debouncedGenerateSql();
};

/**
 * @description 处理输出参数更新
 * @param {Array} newParams - 新的输出参数列表
 */
const handleOutputParametersUpdate = newParams => {
    if (state.internalReadonly) return;

    // 确保 genMethod 存在
    if (!state.draftData.genMethod) {
        state.draftData.genMethod = {};
    }

    state.draftData.genMethod.outParams = newParams;
};

/**
 * @description 计算接口URL
 */
const apiUrl = computed(() => {
    console.log('apiUrl', state.draftData);
    return state.draftData?.url || '';
});

/**
 * @description 处理服务接口调用
 */
const handleServiceCall = async () => {
    // 验证必填参数
    const requiredParams = state.testParams.filter(p => p.required === '是' && !p.testValue);
    if (requiredParams.length > 0) {
        return;
    }

    state.isCalling = true;
    state.showResult = null;

    try {
        // 构建请求参数
        const requestParams = {};
        console.log('requestParams', state.testParams);
        state.testParams.forEach(param => {
            if (param.testValue !== undefined && param.testValue !== null && param.testValue !== '') {
                requestParams[param.name] = param.testValue;
            }
        });

        // 构建接口URL
        const data = state.draftData;
        const url = `${encodeBase64Url(data.context)}/${encodeBase64Url(data.genMethod.name)}`;
        const { data: response } = await apiTestNew(url, requestParams);
        state.showResult = true;
        state.resultContent = response.data;
    } catch (error) {
        ElMessage.error(`调用失败: ${error.message || '未知错误'}`);
    } finally {
        state.isCalling = false;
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

/**
 * @description 处理取消
 */
const handleCancel = () => {
    // 恢复原始数据 - 丢弃草稿，恢复为传入的数据
    try {
        state.draftData = JSON.parse(JSON.stringify(props.data || {}));
    } catch (e) {
        state.draftData = { ...(props.data || {}) };
    }

    // 重置为只读模式
    state.internalReadonly = true;

    // 如果是从修改按钮打开的，则不显示右上角编辑按钮
    editButtonManager.handleCancel('service', props.hideEditButton);
    rightPanelStore.hideRightPanel();
};

/**
 * @description 处理确定
 */
const handleConfirm = async () => {
    // 在保存之前，根据输入参数生成SQL表达式
    try {
        await generateSqlFromParams();
    } catch (error) {
        console.error('生成SQL失败:', error);
        // 即使生成SQL失败，也继续保存流程
    }

    // 通过 currentMessageId 找到对应的列表数据并更新
    if (currentMessageId.value && checkDetailListMap.value.has(currentMessageId.value)) {
        const checkDetailList = checkDetailListMap.value.get(currentMessageId.value);
        const serviceIndex = checkDetailList.findIndex(item => item.id === state.draftData.id);
        if (serviceIndex !== -1) {
            // 确保服务名称同步到顶层的 name 字段，用于左侧列表显示
            // 优先使用 genMethod.nameCn（服务名称），如果没有则使用原有的 name
            const serviceName =
                state.draftData.genMethod?.nameCn || state.draftData.name || checkDetailList[serviceIndex].name;
            const updatedItem = {
                ...checkDetailList[serviceIndex],
                ...state.draftData,
                // 确保服务名称同步到顶层的 name 字段，用于左侧列表显示
                name: serviceName,
                // 同时更新 genMethod，确保数据结构完整
                genMethod: {
                    ...state.draftData.genMethod,
                    nameCn: serviceName,
                },
            };
            const updatedList = [...checkDetailList];
            updatedList[serviceIndex] = updatedItem;
            // 使用 updateCheckDetailList 函数更新 Map，确保响应式更新
            updateCheckDetailList(currentMessageId.value, updatedList);
        }
    }

    // 确保 state.draftData 的顶层 name 字段与 genMethod.nameCn 同步
    const serviceName = state.draftData.genMethod?.nameCn || state.draftData.name;
    if (serviceName) {
        state.draftData.name = serviceName;
    }

    // 调用 API 更新服务数据
    if (currentMessageId.value && state.draftData.id) {
        const options = {
            actionCode: 'submitService',
            messageId: currentMessageId.value,
            params: { service: state.draftData },
        };
        await updatePreviewData(options);
    }

    // 切换回只读模式
    state.internalReadonly = true;
    // 确保 currentViewItem 使用更新后的数据，包括同步后的 name 字段和所有嵌套数据
    // 使用深拷贝确保所有嵌套对象（包括 genMethod.outParams）都被正确复制
    try {
        currentViewItem.value = JSON.parse(JSON.stringify(state.draftData));
    } catch (e) {
        // 如果深拷贝失败，使用展开运算符（可能无法完全复制嵌套对象）
        currentViewItem.value = { ...state.draftData };
    }
    console.log('handleConfirm ~ currentViewItem:', currentViewItem.value);
    // 重新设置右侧面板，如果是从修改按钮打开的，则不显示右上角编辑按钮
    editButtonManager.handleCancel('service', props.hideEditButton);

    // 如果是从修改按钮打开的（hideEditButton为true），确认后关闭右侧面板
    if (props.hideEditButton) {
        rightPanelStore.hideRightPanel();
    }
};
</script>

<style scoped lang="scss">
.service-preview {
    background: #ffffff;

    .section-title {
        font-size: 16px;
        font-weight: 600;
        color: #409eff;
        margin: 20px 0 16px 0;
        padding-bottom: 8px;
    }

    .response-examples {
        .response-example {
            border: 1px solid #e4e7ed;
            border-radius: 6px;
            overflow: hidden;

            .example-header {
                display: flex;
                justify-content: space-between;
                align-items: center;
                padding: 12px 16px;
                background: #f5f7fa;
                border-bottom: 1px solid #e4e7ed;

                .example-title {
                    font-weight: 500;
                    color: #606266;
                }
            }

            .code-block {
                padding: 16px;
                background: #fafafa;

                pre {
                    margin: 0;
                    font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
                    font-size: 12px;
                    line-height: 1.5;
                    color: #333;
                    white-space: pre-wrap;
                    word-break: break-all;
                }
            }
        }
    }

    .input-parameters,
    .output-parameters {
        margin-bottom: 32px;
    }

    :deep(.action-buttons) {
        justify-content: center;
        margin-top: 30px;

        .el-button {
            padding: 10px 20px;
            min-width: 100px;
        }
    }

    .service-test-section {
        margin-top: 32px;
        padding: 24px;
        background: #fafafa;
        border-radius: 8px;
        border: 1px solid #e4e7ed;

        .test-tip {
            margin-bottom: 20px;

            .tip-text {
                font-size: 14px;
                color: #606266;
                line-height: 1.5;
            }
        }

        .params-input-area {
            background-color: #ffffff;
            border-radius: 8px;
            padding: 20px;
            margin-bottom: 20px;
            border: 1px solid #e4e7ed;

            .param-item {
                margin-bottom: 16px;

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
                    }

                    .required-mark {
                        color: #f56c6c;
                        font-size: 16px;
                        margin-left: 4px;
                        font-weight: bold;
                    }
                }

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
                }
            }
        }

        .api-url-display {
            margin-bottom: 20px;
            padding: 12px 16px;
            background-color: #ffffff;
            border-radius: 6px;
            border: 1px solid #e4e7ed;

            .url-label {
                font-size: 14px;
                color: #606266;
                font-weight: 500;
                margin-right: 8px;
            }

            .url-value {
                font-size: 14px;
                color: #303133;
                font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
                word-break: break-all;
            }
        }

        .call-button-wrapper {
            display: flex;
            justify-content: center;
            margin-bottom: 20px;

            .call-btn {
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

        .call-result {
            margin-top: 20px;
            padding: 16px;
            background-color: #ffffff;
            border-radius: 6px;
            border: 1px solid #e4e7ed;

            .result-title {
                font-size: 14px;
                font-weight: 600;
                color: #409eff;
                margin-bottom: 12px;
            }

            .result-content {
                margin: 0;
                padding: 12px;
                background-color: #f5f7fa;
                border-radius: 4px;
                font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
                font-size: 12px;
                line-height: 1.5;
                color: #303133;
                white-space: pre-wrap;
                word-break: break-all;
                max-height: 400px;
                overflow-y: auto;
            }
        }
    }

    .api-preview-section {
        .markdown-container {
            background-color: #ffffff;
            border-radius: 6px;
            border: 1px solid #e4e7ed;
        }
    }
}

// 响应式设计
@media (max-width: 768px) {
    .service-preview {
        padding: 12px;

        .response-examples {
            .el-row {
                flex-direction: column;
            }
        }
    }
}
</style>
