<template>
    <div class="api-form" v-if="hasFormContent">
        <div class="api-tool-container">
            <p>好的，为你生成一个数据服务任务，请根据你的需求描述生成的数据服务信息。</p>
            <p class="api-text">
                <img v-if="config.showIcon" src="/chat/dialogue/hdjiantou1.png" class="arrow-icon" />
                <template v-for="(field, index) in visibleFields" :key="field.key">
                    <!-- 前置文本 -->
                    <template v-if="index > 0 && getFieldText(`${field.key}Prefix`)">
                        {{ getFieldText(`${field.key}Prefix`) }}
                    </template>

                    <!-- 字段标签 -->
                    <span v-if="getFieldText(field.key)" class="field-label">
                        <span v-if="isFieldRequired(field.key)" class="required-mark">*</span>
                        {{ getFieldText(field.key) }}
                    </span>

                    <!-- 输入框或下拉选择器 -->
                    <el-popover
                        v-if="isInputField(field.key)"
                        placement="bottom"
                        :width="200"
                        trigger="manual"
                        :disabled="buttonDisabledValue"
                        :visible="popoverVisible[field.key]"
                        @show="handlePopoverShow(field.key)"
                        @hide="handlePopoverHide(field.key)"
                    >
                        <template #reference>
                            <span
                                class="blue-text"
                                @mouseenter="handleMouseEnter(field.key)"
                                @mouseleave="handleMouseLeave(field.key)"
                            >
                                【{{ getFieldValue(field.key) || getFieldText(`${field.key}Placeholder`) }}】
                            </span>
                        </template>

                        <div @mouseenter="handleMouseEnter(field.key)" @mouseleave="handleMouseLeave(field.key)">
                            <el-input
                                v-model="fieldValues[field.key]"
                                :placeholder="placeholders[field.key] || getFieldText(`${field.key}Placeholder`)"
                                size="small"
                                style="width: 100%"
                                :disabled="buttonDisabledValue"
                                @focus="handleInputFocus(field.key)"
                                @blur="handleInputBlur(field.key)"
                                @input="handleInputChange(field.key)"
                            />
                        </div>
                    </el-popover>

                    <el-popover
                        v-else
                        placement="bottom"
                        :width="200"
                        trigger="manual"
                        :disabled="buttonDisabledValue"
                        :visible="popoverVisible[field.key]"
                        @show="handlePopoverShow(field.key)"
                        @hide="handlePopoverHide(field.key)"
                    >
                        <template #reference>
                            <span
                                class="blue-text"
                                @mouseenter="handleMouseEnter(field.key)"
                                @mouseleave="handleMouseLeave(field.key)"
                            >
                                【{{ getFieldValue(field.key) || getFieldText(`${field.key}Placeholder`) }}】
                            </span>
                        </template>

                        <div @mouseenter="handleMouseEnter(field.key)" @mouseleave="handleMouseLeave(field.key)">
                            <el-select
                                v-model="fieldValues[field.key]"
                                :placeholder="placeholders[field.key] || getFieldText(`${field.key}SelectPrompt`)"
                                size="small"
                                style="width: 100%"
                                :disabled="buttonDisabledValue"
                                @focus="handleSelectFocus(field.key)"
                                @blur="handleSelectBlur(field.key)"
                                @visible-change="handleSelectVisibleChange(field.key, $event)"
                                @change="handleSelectChange(field.key)"
                            >
                                <el-option
                                    v-for="item in getOptionsForField(field.key)"
                                    :key="item.value"
                                    :label="item.label"
                                    :value="item.value"
                                />
                            </el-select>
                        </div>
                    </el-popover>

                    <!-- 后置文本 -->
                    <template
                        v-if="
                            (index < visibleFields.length - 1 || !config.hideEnding) &&
                            getFieldText(`${field.key}Suffix`)
                        "
                    >
                        {{ getFieldText(`${field.key}Suffix`) }}
                    </template>
                </template>
                {{ getFieldText('ending') }}
            </p>

            <!-- 生成按钮 -->
            <div v-if="showButton" class="btn-container">
                <el-button type="primary" :disabled="buttonDisabledValue" class="generate-btn" @click="generateApiFun">
                    <img src="/chat/dialogue/task_btnimg.png" class="btn-icon" />
                    {{ buttonText }}
                </el-button>
            </div>
        </div>

        <!-- 提示信息 -->
        <div class="tips" v-if="showTips">
            <span>{{ getFieldText('emptyTip') }}</span>
        </div>
    </div>
</template>

<script setup>
defineOptions({
    name: 'ApiForm',
});

import { computed, ref, watch, onMounted } from 'vue';
import { publicPath } from '@/components/chat/dialogue/store/main.js';
import { useSessionStore } from '@/components/chat/dialogue/store/modules/session.js';
import { useUserStore } from '@/components/chat/dialogue/store/modules/user';
import { selectDatabaseApi, listTableBySource } from '@/api/chat/dialogue/data-catalog-util-api';
import { ElMessage } from 'element-plus';
const { resendWs } = useDialogueHandler();

const userStore = useUserStore();
const sessionStore = useSessionStore();

/**
 * @description API表单组件，用于生成API配置表单
 */
const props = defineProps({
    config: {
        type: Object,
        default: () => ({
            dataSources: [],
            databases: [],
            tablenames: [],
            defaultValues: {},
            showIcon: true,
            hideEnding: false,
            placeholders: {},
            fieldsConfig: [],
            texts: {
                nameCN: '帮我生成一个服务名称',
                name: '服务英文名称',
                dataSource: '的接口,数据源是',
                dataSourcePlaceholder: '源名称',
                // dataSourceSuffix: ',模式名',
                database: '',
                databasePlaceholder: '数据库',
                databaseSuffix: ',表名为',
                tablename: '',
                tablenamePlaceholder: '表名',
                tablenameSuffix: '的接口,API上下文为',
                context: '',
                // 模式名
                contextPlaceholder: '',
                contextSuffix: ',方法类型为',
                method: '',
                methodPlaceholder: 'get',
                methodSuffix: ',参数信息为',
                params: '',
                paramsPlaceholder: '',
                ending: '.',
                emptyTip: '请填写必填项',
            },
            fieldOrder: ['nameCN', 'name', 'dataSource', 'database', 'tablename', 'context', 'method', 'params'],
        }),
    },
    showButton: { type: Boolean, default: true },
    buttonDisabled: { type: Boolean, default: false },
    buttonText: { type: String, default: '生成API' },
    data: { type: Object, default: () => ({}) },
});

const emit = defineEmits(['generate-api', 'form-change', 'form-valid', 'form-invalid']);

// 响应式数据
const fieldValues = ref({
    nameCN: '',
    name: '',
    dataSource: '',
    database: '',
    tablename: '',
    context: '',
    method: 'get',
    params: '',
});

const buttonDisabledValue = ref(false);
const popoverVisible = ref({});
const hideTimer = ref({});
const isInteracting = ref({});
const showTips = ref(false);

// 数据源选项
const dataSourceOptions = ref([]);
const dataTableOptions = ref([]);

// 计算属性
const placeholders = computed(() => props.config.placeholders || {});
const visibleFields = computed(() => {
    const order = props.config.fieldOrder || [
        'nameCN',
        'name',
        'dataSource',
        'database',
        'tablename',
        'context',
        'method',
        'params',
    ];
    return order.map(key => ({ key }));
});
const hasFormContent = computed(() => visibleFields.value.length > 0);

// 工具函数
const getFieldValue = fieldKey => fieldValues.value[fieldKey] || '';
const getFieldText = textKey => props.config.texts?.[textKey] || '';
const isFieldRequired = fieldKey => {
    const fieldConfig = props.config.fieldsConfig?.find(config => config.key === fieldKey);
    return fieldConfig?.required || false;
};

// 判断是否为输入框字段
const isInputField = fieldKey => {
    return ['nameCN', 'name', 'database', 'context', 'params'].includes(fieldKey);
};

const getOptionsForField = fieldKey => {
    const optionMap = {
        dataSource: dataSourceOptions.value,
        tablename: dataTableOptions.value,
        method: [
            { label: 'GET', value: 'get' },
            { label: 'POST', value: 'post' },
            { label: 'PUT', value: 'put' },
            { label: 'DELETE', value: 'delete' },
        ],
    };
    return optionMap[fieldKey] || [];
};

// 事件处理函数
const handleMouseEnter = fieldKey => {
    clearTimeout(hideTimer.value[fieldKey]);
    hideTimer.value[fieldKey] = null;
    popoverVisible.value[fieldKey] = true;
};

const handleMouseLeave = fieldKey => {
    if (isInteracting.value[fieldKey]) return;
    hideTimer.value[fieldKey] = setTimeout(() => {
        if (!isInteracting.value[fieldKey]) {
            popoverVisible.value[fieldKey] = false;
        }
    }, 300);
};

const handlePopoverShow = fieldKey => {
    popoverVisible.value[fieldKey] = true;
};

const handlePopoverHide = fieldKey => {
    popoverVisible.value[fieldKey] = false;
};

const handleSelectFocus = fieldKey => {
    isInteracting.value[fieldKey] = true;
    clearTimeout(hideTimer.value[fieldKey]);
    hideTimer.value[fieldKey] = null;
};

const handleSelectBlur = fieldKey => {
    setTimeout(() => {
        isInteracting.value[fieldKey] = false;
    }, 200);
};

const handleSelectVisibleChange = (fieldKey, visible) => {
    if (visible) {
        isInteracting.value[fieldKey] = true;
        clearTimeout(hideTimer.value[fieldKey]);
        hideTimer.value[fieldKey] = null;
    } else {
        setTimeout(() => {
            isInteracting.value[fieldKey] = false;
        }, 300);
    }
};

const handleSelectChange = fieldKey => {
    isInteracting.value[fieldKey] = false;
    popoverVisible.value[fieldKey] = false;

    // 处理数据源变化
    if (fieldKey === 'dataSource') {
        fieldValues.value.database = '';
        fieldValues.value.tablename = '';
        dataTableOptions.value = [];
    }

    emit('form-change', { field: fieldKey, value: fieldValues.value[fieldKey] });
};

// 输入框事件处理
const handleInputFocus = fieldKey => {
    isInteracting.value[fieldKey] = true;
    clearTimeout(hideTimer.value[fieldKey]);
    hideTimer.value[fieldKey] = null;
};

const handleInputBlur = fieldKey => {
    setTimeout(() => {
        isInteracting.value[fieldKey] = false;
    }, 200);
};

const handleInputChange = fieldKey => {
    isInteracting.value[fieldKey] = false;
    popoverVisible.value[fieldKey] = false;
    emit('form-change', { field: fieldKey, value: fieldValues.value[fieldKey] });
};

// 生成API函数
const generateApiFun = () => {
    if (props.buttonDisabled) return;

    const requiredFields = props.config.fieldsConfig?.filter(config => config.required) || [];
    const missingFields = requiredFields.filter(config => !fieldValues.value[config.key]);

    if (missingFields.length > 0) {
        showTips.value = true;
        emit('form-invalid', missingFields);
        return;
    }

    showTips.value = false;
    buttonDisabledValue.value = true;

    const actionData = {
        actionCode: 'serviceTestAction',
        entity: fieldValues.value,
        params: fieldValues.value,
        message: `帮我生成一个${fieldValues.value.nameCN} ${fieldValues.value.name}的接口,API上下文为${fieldValues.value.context},方法类型为${fieldValues.value.method},参数信息见表.`,
    };
    emit('generate-api', actionData);
    resendWs(actionData);
    buttonDisabledValue.value = false;
};

// 表单管理函数
const resetForm = () => {
    fieldValues.value = {
        dataSource: '',
        database: '',
        tablename: '',
        context: '',
        method: 'get',
        params: '',
    };
    showTips.value = false;
};

const getFormData = () => ({ ...fieldValues.value });

const checkRequiredFields = () => {
    const requiredFields = props.config.fieldsConfig?.filter(config => config.required) || [];
    const missingFields = requiredFields.filter(config => !fieldValues.value[config.key]);
    return missingFields.length === 0;
};

// API调用函数
const getDataSourceList = async () => {
    try {
        const res = await selectDatabaseApi();
        if (res.data.data) {
            dataSourceOptions.value = res.data.data.map(item => ({
                label: item.name,
                value: item.name,
                id: item.id,
            }));
        }
    } catch (error) {
        ElMessage.error('获取数据源列表失败');
    }
};

const getDatabaseTables = async () => {
    if (!fieldValues.value.dataSource) {
        return;
    }

    try {
        const selectedDataSource = dataSourceOptions.value.find(item => item.value === fieldValues.value.dataSource);
        if (!selectedDataSource) {
            // ElMessage.warning('未找到选中的数据源');
            return;
        }

        const res = await listTableBySource({
            id: selectedDataSource.id,
            schemaName: fieldValues.value.database || '',
        });

        if (res.data && res.data.data) {
            dataTableOptions.value = res.data.data.map(item => ({
                label: item.tableComment || item.tableName || item.name,
                value: item.tableName || item.name,
                name: item.tableName || item.name,
            }));
        }
    } catch (error) {
        console.error('获取数据表列表失败:', error);
    }
};

// 监听数据源变化
watch(
    () => fieldValues.value.dataSource,
    (newVal, oldVal) => {
        if (oldVal !== newVal) {
            fieldValues.value.database = '';
            fieldValues.value.tablename = '';
            dataTableOptions.value = [];
            if (newVal) {
                getDatabaseTables();
            }
        }
    }
);

// 监听数据库变化
watch(
    () => fieldValues.value.database,
    (newVal, oldVal) => {
        if (oldVal !== newVal) {
            fieldValues.value.tablename = '';
            dataTableOptions.value = [];
            if (newVal && fieldValues.value.dataSource) {
                getDatabaseTables();
            }
        }
    }
);

// 监听器
watch(
    () => props.buttonDisabled,
    newVal => {
        buttonDisabledValue.value = newVal;
    }
);

// 组件挂载
onMounted(() => {
    getDataSourceList();
});

// 暴露组件方法
defineExpose({
    resetForm,
    getFormData,
    checkRequiredFields,
});
</script>

<style scoped lang="scss">
.api-form {
    font-size: 14px;
    width: 100%;
}

.api-tool-container {
    background-color: #f5f7fa;
    padding: 15px 20px;
    border-radius: 4px;
}

.api-text {
    line-height: 2.2;
    color: #333;
    margin-bottom: 15px;
}

.arrow-icon {
    margin-right: 5px;
    vertical-align: middle;
}

.field-label {
    display: inline-flex;
    align-items: center;

    .required-mark {
        color: #f56c6c;
        margin-right: 2px;
    }
}

.blue-text {
    color: #409eff;
    cursor: pointer;
    font-weight: normal;

    &:hover {
        opacity: 0.8;
    }
}

.btn-container {
    display: flex;
    justify-content: center;
    margin-top: 20px;

    button {
        height: 28px;
        padding: 0px 16px;
        font-size: 14px;
        gap: 4px;
        background: linear-gradient(90deg, #00c8ff 0%, #1570ef 100%);
        border-radius: 14px;
    }
}

.generate-btn {
    background-color: #409eff;
    border-color: #409eff;
    padding: 8px 25px;

    &:hover,
    &:focus {
        background-color: #66b1ff;
        border-color: #66b1ff;
    }
}

.btn-icon {
    margin-right: 8px;
    vertical-align: middle;
}

.tips {
    margin-top: 10px;
    color: #f56c6c;
    font-size: 14px;
}
</style>
