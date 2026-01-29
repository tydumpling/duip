<template>
    <thinkingContentStep :stepTitle="stepTitle">
        <template #content>
            <div class="api-config-container">
                <!-- 服务信息 -->
                <div class="info-section">
                    <div class="descriptions-wrapper">
                        <el-descriptions :column="2" border size="default" title="服务基本信息">
                            <el-descriptions-item label="服务名称">
                                <el-tag type="primary">
                                    {{ displayData.genMethod?.nameCn || '' }}
                                </el-tag>
                            </el-descriptions-item>
                            <el-descriptions-item label="服务英文名称">
                                <el-tag type="primary">{{ displayData.genMethod?.name || '' }}</el-tag>
                            </el-descriptions-item>
                            <el-descriptions-item label="请求方式">
                                <el-tag :type="methodTagType" size="small">
                                    {{ getMethodText(displayData.genMethod?.methodType) }}
                                </el-tag>
                            </el-descriptions-item>
                            <el-descriptions-item label="数据源">
                                <el-tag type="info">
                                    {{ dataSourceLabel || '' }}
                                </el-tag>
                            </el-descriptions-item>
                            <!-- <el-descriptions-item label="模式名称">
                                <el-tag type="success">{{ displayData.genMethod?.genSchema || '' }}</el-tag>
                            </el-descriptions-item> -->
                            <el-descriptions-item label="上下文">
                                <el-tag type="info">{{ displayData.context || '' }}</el-tag>
                            </el-descriptions-item>
                            <el-descriptions-item label="表名">
                                <el-tag type="warning">
                                    {{ displayData.genMethod?.genTableName || '' }}
                                </el-tag>
                            </el-descriptions-item>
                            <el-descriptions-item label="API地址" :span="2">
                                <span class="url-code">{{ displayData.url || '' }}</span>
                            </el-descriptions-item>
                            <!-- <el-descriptions-item label="服务描述" :span="2">
                                <span class="value">{{ displayData.description || '' }}</span>
                            </el-descriptions-item> -->
                        </el-descriptions>
                    </div>
                    <div class="w-full pd-16px">
                        <div class="px-16px">Sql表达式：</div>
                        <XMarkdown :markdown="transMarkdownCode(displayData.genMethod?.expression || '')" />
                    </div>
                    <div class="response-examples">
                        <ApiGenerate />
                    </div>
                    <div class="w-full pd-16px">
                        <div class="px-16px">输入参数:</div>
                        <div class="params-table">
                            <el-table :data="inParams" border size="small" class="param-table">
                                <el-table-column prop="name" label="参数名">
                                    <template #default="{ row }">
                                        <code>{{ row.name }}</code>
                                    </template>
                                </el-table-column>
                                <el-table-column prop="isRequired" label="必选" align="center">
                                    <template #default="{ row }">
                                        <el-tag :type="row.isRequired === '1' ? 'danger' : 'info'" size="small">
                                            {{ row.isRequired === '1' ? '是' : '否' }}
                                        </el-tag>
                                    </template>
                                </el-table-column>
                                <el-table-column prop="type" label="类型" align="center">
                                    <template #default="{ row }">
                                        <el-tag :type="getTypeTagType(row.type)" size="small">
                                            {{ getTypeText(row.type) }}
                                        </el-tag>
                                    </template>
                                </el-table-column>
                                <el-table-column prop="defaultValue" label="参数值" align="center">
                                    <template #default="{ row }">
                                        <el-input
                                            v-model="row.defaultValue"
                                            size="small"
                                            placeholder="-"
                                            :disabled="true"
                                        />
                                    </template>
                                </el-table-column>
                                <!-- <el-table-column prop="apiDescribe" label="说明" min-width="200">
                                    <template #default="{ row }">
                                        <el-input
                                            v-model="row.apiDescribe"
                                            size="small"
                                            placeholder="-"
                                            :disabled="true"
                                        />
                                    </template>
                                </el-table-column> -->
                            </el-table>
                        </div>
                    </div>
                    <div class="w-full pd-16px">
                        <div class="px-16px">输出参数:</div>
                        <div class="params-table">
                            <el-table :data="outParams" border size="small" class="param-table">
                                <el-table-column prop="name" label="参数名">
                                    <template #default="{ row }">
                                        <code>{{ row.name }}</code>
                                    </template>
                                </el-table-column>
                                <el-table-column prop="type" label="类型" align="center">
                                    <template #default="{ row }">
                                        <el-tag :type="getTypeTagType(row.type)" size="small">
                                            {{ getTypeText(row.type) }}
                                        </el-tag>
                                    </template>
                                </el-table-column>
                                <el-table-column prop="apiDescribe" label="说明"></el-table-column>
                            </el-table>
                        </div>
                    </div>
                </div>

                <!-- 操作按钮 -->
                <ActionButtons
                    :buttons="actionButtons"
                    :disabled="data.messageStatus || buttonsDisabled"
                    @button-click="handleButtonClick"
                />
            </div>
        </template>
    </thinkingContentStep>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue';
import thinkingContentStep from '@/components/chat/dialogue/common/thinkingContentStep.vue';
import ActionButtons from '@/components/chat/dialogue/common/ActionButtons.vue';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';
import { ElMessage } from 'element-plus';
import {
    displayData,
    currentViewItem,
    useDataSourceInfo,
} from '@/components/chat/dialogue/components/DataCatalog/righStore';
import { useSessionStore } from '@/components/chat/dialogue/store/modules/session';
const rightPanelStore = useRightPanelStore();
const { setRightPanel, hideRightPanel } = rightPanelStore;
import { transMarkdownCode } from './index.js';
import { apiTestBefore } from '@/api/chat/dialogue/data-service-util-api';
const { resendWs } = useDialogueHandler();
const sessionStore = useSessionStore();
import ApiGenerate from './ApiGenerate.vue';

/**
 * @description API配置工具组件，用于展示和配置API接口信息
 */
const props = defineProps({
    /** 数据配置信息 */
    data: {
        type: Object,
        default: () => ({}),
    },

    /** 步骤标题 */
    stepTitle: {
        type: String,
        default: '数据定位',
    },
});
// 按钮禁用状态
const buttonsDisabled = ref(false);

// 预览加载状态
const previewLoading = ref(false);

// 数据源信息管理
const { getDataSourceList, getDataSourceLabelById, getTableLabel } = useDataSourceInfo();

// 数据源中文名称
const dataSourceLabel = ref('');

// 数据表中文名称
const tableLabel = ref('');

defineOptions({
    name: 'ApiConfigTool',
});

/**
 * @description 操作按钮配置
 */
const actionButtons = computed(() => [
    {
        key: 'edit',
        text: '修改',
        type: 'info',
        icon: 'el-icon-edit',
        size: 'default',
        disabled: false,
    },
    {
        key: 'preview',
        text: previewLoading.value ? '预览中...' : '预览',
        type: 'warning',
        icon: previewLoading.value ? 'el-icon-loading' : 'el-icon-view',
        size: 'default',
        disabled: previewLoading.value,
    },
    {
        key: 'confirm',
        text: '确认',
        type: 'primary',
        icon: 'el-icon-check',
        size: 'default',
        disabled: false,
    },
]);

/**
 * @description 根据HTTP方法类型获取标签类型
 */
const methodTagType = computed(() => {
    const methodTypes = {
        1: 'primary', // GET
        2: 'success', // POST
    };
    return methodTypes[displayData.value.genMethod?.methodType] || 'primary';
});

/**
 * @description 获取请求方式文本
 */
const getMethodText = methodType => {
    const methodMap = {
        1: 'GET',
        2: 'POST',
    };
    return methodMap[methodType] || 'GET';
};

/**
 * @description 根据参数类型获取标签类型
 */
const getTypeTagType = type => {
    const typeMap = {
        1: 'primary', // string
        2: 'success', // int
        3: 'warning', // boolean
        4: 'info', // object
        5: 'danger', // array
    };
    return typeMap[type] || 'primary';
};

/**
 * @description 获取参数类型文本
 */
const getTypeText = type => {
    const typeMap = {
        0: 'string',
        1: 'int',
    };
    return typeMap[type] || 'string';
};

/**
 * @description 初始化数据源和表的中文名称
 */
const initDataSourceLabels = async () => {
    await getDataSourceList();
    const datasourceId = displayData.value.genMethod?.genDatasource;
    if (datasourceId) {
        dataSourceLabel.value = getDataSourceLabelById(datasourceId) || datasourceId;
    }
    const tableName = displayData.value.genMethod?.genTableName;
    if (tableName && datasourceId) {
        tableLabel.value = await getTableLabel(datasourceId, tableName, displayData.value.genMethod?.genSchema || '');
    }
};

onMounted(async () => {
    displayData.value = JSON.parse(JSON.stringify(props.data.result.entity));
    // 确保 genMethod 结构存在
    if (!displayData.value.genMethod) {
        displayData.value.genMethod = {
            inParams: [],
            outParams: [],
        };
    } else {
        // 确保 inParams 和 outParams 存在
        if (!displayData.value.genMethod.inParams) {
            displayData.value.genMethod.inParams = [];
        }
        if (!displayData.value.genMethod.outParams) {
            displayData.value.genMethod.outParams = [];
        }
    }
    await initDataSourceLabels();
});

/**
 * @description 监听 currentViewItem 的变化，当 ServicePreview 确定后同步更新 displayData
 */
watch(
    () => currentViewItem.value,
    async newVal => {
        if (newVal) {
            try {
                displayData.value = JSON.parse(JSON.stringify(newVal));
            } catch (e) {
                // 如果深拷贝失败，使用浅拷贝
                displayData.value = { ...newVal };
            }
            // 确保 genMethod 结构存在
            if (!displayData.value.genMethod) {
                displayData.value.genMethod = {
                    inParams: [],
                    outParams: [],
                };
            } else {
                // 确保 inParams 和 outParams 存在
                if (!displayData.value.genMethod.inParams) {
                    displayData.value.genMethod.inParams = [];
                }
                if (!displayData.value.genMethod.outParams) {
                    displayData.value.genMethod.outParams = [];
                }
            }
            await initDataSourceLabels();
        }
    },
    { deep: true }
);

/**
 * @description 监听 displayData 中数据源的变化，更新中文名称
 */
watch(
    () => displayData.value.genMethod?.genDatasource,
    async () => {
        await initDataSourceLabels();
    }
);

/**
 * @description 输入参数列表
 */
const inParams = computed(() => {
    return displayData.value.genMethod?.inParams || [];
});

/**
 * @description 输出参数列表
 */
const outParams = computed(() => {
    return displayData.value.genMethod?.outParams || [];
});

/**
 * @description 处理按钮点击事件
 * @param {Object} button - 按钮配置对象
 */
const handleButtonClick = button => {
    switch (button.key) {
        case 'edit':
            handEdit();
            break;
        case 'preview':
            handlePreview();
            break;
        case 'confirm':
            handleConfirm();
            break;
        default:
            break;
    }
};

/**
 * @description 处理预览功能
 */
const handlePreview = async () => {
    try {
        previewLoading.value = true;
        const params = {
            ...displayData.value.genMethod,
        };
        const { data: result } = await apiTestBefore(params);

        // 显示右侧预览面板
        setRightPanel('ApiTestResult', {
            title: '数据预览',
            data: result,
            visible: true,
        });
    } catch (error) {
        ElMessage.error('预览失败:', error);
    } finally {
        previewLoading.value = false;
    }
};

/**
 * @description 修改
 */
const handEdit = () => {
    console.log('handEdit', displayData.value);
    setRightPanel('ServicePreview', {
        title: '数据定位',
        data: displayData.value,
        readonly: false,
        hideEditButton: true,
        actionButtons: [
            {
                key: 'handleCancel',
                text: '取消',
                type: 'default',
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
        ],
    });
};

const handleConfirm = () => {
    const preMessageId = sessionStore.messageId;

    let actionData = {
        actionCode: 'serviceCreateAction',
        params: {
            preMessageId,
        },
        message: '确认生成API任务',
        entity: displayData.value,
    };
    resendWs(actionData);
    hideRightPanel();

    // 点击确认后禁用所有按钮
    buttonsDisabled.value = true;
};
</script>

<style scoped lang="scss">
.api-config-container {
    .info-section {
        margin-bottom: 24px;
        border: 1px solid #e4e7ed;
        border-radius: 8px;
        overflow: hidden;

        .descriptions-wrapper {
            padding: 16px;

            .value {
                color: #303133;
                font-size: 13px;
            }
        }

        .params-table {
            padding: 16px;

            .param-table {
                :deep(.el-table__header) {
                    background-color: #f8f9fa;

                    th {
                        background-color: #f8f9fa !important;
                        color: #606266;
                        font-weight: 500;
                        font-size: 13px;
                    }
                }

                :deep(.el-table__body) {
                    td {
                        font-size: 13px;

                        code {
                            background-color: #f1f2f6;
                            color: #476582;
                            padding: 2px 6px;
                            border-radius: 3px;
                            font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
                            font-size: 12px;
                        }
                    }
                }
            }
        }
    }
}
</style>
