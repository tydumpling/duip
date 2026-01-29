<template>
    <div class="service-basic-info">
        <h3 class="section-title">服务基本信息</h3>
        <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px" :disabled="readonly">
            <el-row :gutter="10">
                <el-col :span="12">
                    <el-form-item label="服务名称:">
                        <el-input
                            v-model="formData.nameCn"
                            @input="handleNameCnInput"
                            placeholder="请输入服务名称"
                            :maxlength="20"
                        />
                    </el-form-item>
                </el-col>
                <el-col :span="12">
                    <el-form-item label="请求方式:">
                        <el-select
                            v-model="formData.methodType"
                            placeholder="请选择请求方式"
                            style="width: 100%"
                            :disabled="readonly"
                        >
                            <el-option label="GET" value="GET" />
                            <el-option label="POST" value="POST" />
                        </el-select>
                    </el-form-item>
                </el-col>
            </el-row>
            <el-row :gutter="10">
                <el-col :span="12">
                    <el-form-item label="数据源:">
                        <el-select
                            v-model="formData.genDatasource"
                            @change="handleDataSourceChange"
                            placeholder="请选择数据源"
                            style="width: 100%"
                            :disabled="readonly"
                            clearable
                        >
                            <el-option
                                v-for="item in dataSourceOptions"
                                :key="item.value"
                                :label="item.label"
                                :value="item.value"
                            />
                        </el-select>
                    </el-form-item>
                </el-col>
                <!-- <el-col :span="12">
                    <el-form-item label="模式名:">
                        <el-input
                            v-model="formData.genSchema"
                            @input="handleSchemaChange"
                            placeholder="请输入模式名"
                            :disabled="readonly"
                            :maxlength="20"
                        />
                    </el-form-item>
                </el-col> -->
                <el-col :span="12">
                    <el-form-item label="上下文:" prop="context">
                        <el-input
                            v-model="formData.context"
                            :disabled="readonly"
                            @input="handleContextInput"
                            placeholder="请输入API上下文"
                            :maxlength="20"
                        />
                    </el-form-item>
                </el-col>
                <el-col :span="12">
                    <el-form-item label="英文名称:" prop="name">
                        <el-input
                            v-model="formData.name"
                            :disabled="readonly"
                            @input="handleNameInput"
                            placeholder="请输入接口英文名"
                            :maxlength="20"
                        />
                    </el-form-item>
                </el-col>
            </el-row>
            <el-row :gutter="10">
                <el-col :span="12">
                    <el-form-item label="数据表:">
                        <el-select
                            v-model="formData.genTableName"
                            @change="handleTableChange"
                            placeholder="请选择数据表"
                            style="width: 100%"
                            :disabled="readonly"
                            clearable
                        >
                            <el-option
                                v-for="item in dataTableOptions"
                                :key="item.value"
                                :label="item.label"
                                :value="item.value"
                            />
                        </el-select>
                    </el-form-item>
                </el-col>
                <el-col :span="12">
                    <el-form-item label="字段名:">
                        <el-select
                            v-model="formData.outParams"
                            @change="handleFieldsChange"
                            placeholder="请选择字段"
                            style="width: 100%"
                            :disabled="readonly"
                            multiple
                            clearable
                            collapse-tags
                            collapse-tags-tooltip
                        >
                            <el-option
                                v-for="item in fieldListOptions"
                                :key="item.value"
                                :label="item.label"
                                :value="item.value"
                            />
                        </el-select>
                    </el-form-item>
                </el-col>
            </el-row>
            <el-form-item label="SQL表达式:">
                <el-input
                    v-model="formData.expression"
                    type="textarea"
                    :rows="3"
                    placeholder="请输入SQL表达式"
                    :disabled="true"
                />
            </el-form-item>
            <el-form-item label="请求地址:">
                <el-input :value="url" type="textarea" :rows="2" :disabled="true" />
            </el-form-item>
        </el-form>
    </div>
</template>

<script setup>
defineOptions({
    name: 'ServiceBasicInfo',
});

import { reactive, watch, toRefs, nextTick, onMounted, computed, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { useDataSourceInfo } from '@/components/chat/dialogue/components/DataCatalog/righStore.js';

/**
 * @description 组件属性定义
 */
const props = defineProps({
    /** 完整的服务数据对象 */
    data: {
        type: Object,
        default: () => ({}),
    },
    /** 是否只读 */
    readonly: {
        type: Boolean,
        default: true,
    },
});

/**
 * @description 组件事件定义
 */
const emit = defineEmits(['update:data']);

// 使用数据源信息管理
const { dataSourceOptions, getDataSourceList, getDatabaseTables, getTableFields, getDataSourceNameById } =
    useDataSourceInfo();

const state = reactive({
    dataTableOptions: [],
    fieldListOptions: [],
    draftData: {}, // 统一使用 draftData 作为数据源
});

const { dataTableOptions, fieldListOptions } = toRefs(state);

// 表单引用
const formRef = ref(null);

// 用于判断是否需要触发更新的标记
let isInternalUpdate = false;

/**
 * @description 验证英文名称格式（只允许英文字母、数字、下划线和连字符）
 */
const validateEnglishName = (rule, value, callback) => {
    if (!value) {
        callback();
        return;
    }
    // 检查是否包含非英文字符
    if (!/^[a-zA-Z0-9_-]+$/.test(value)) {
        callback(new Error('只能输入英文字母、数字、下划线和连字符'));
    } else {
        callback();
    }
};

/**
 * @description 表单验证规则
 */
const formRules = {
    context: [
        {
            validator: validateEnglishName,
            trigger: ['blur', 'input'],
        },
    ],
    name: [
        {
            validator: validateEnglishName,
            trigger: ['blur', 'input'],
        },
    ],
};

/**
 * @description 计算请求地址
 */
const url = computed(() => {
    /**
     * @description 计算服务接口的请求地址，将/rest后面的内容替换为 context 和 name
     */
    if (props.data?.url && formData.context && formData.name) {
        // 查找/rest在url中的位置
        const restIndex = props.data.url.indexOf('/rest');
        if (restIndex !== -1) {
            // 拼接新的url, /rest 之后替换为 /context/name
            return (
                props.data.url.substring(0, restIndex + 5) + '/genWebService/' + formData.context + '/' + formData.name
            );
        }
    }
    return props.data?.url || '';
});

/**
 * @description 获取方法数据（兼容两种数据结构）
 */
const getMethodData = () => {
    return state.draftData.genMethod || {};
};

/**
 * @description 过滤非英文字符，只允许英文字母、数字、下划线和连字符
 */
const filterEnglishOnly = value => {
    if (!value) return '';
    // 只保留英文字母、数字、下划线和连字符
    return value.replace(/[^a-zA-Z0-9_-]/g, '');
};

/**
 * @description 处理服务名称输入，限制最大长度为20个字符
 */
const handleNameCnInput = value => {
    // 限制最大长度为20个字符
    const limitedValue = value ? value.slice(0, 20) : '';
    if (limitedValue !== value) {
        ElMessage.warning('服务名称最多只能输入20个字符');
    }
    formData.nameCn = limitedValue;
};

/**
 * @description 处理上下文输入，限制只能输入英文，最大长度为20个字符
 */
const handleContextInput = value => {
    const filteredValue = filterEnglishOnly(value);
    if (filteredValue !== value) {
        // 显示提示信息
        ElMessage.warning('上下文只能输入英文字母、数字、下划线和连字符');
    }
    // 限制最大长度为20个字符
    const limitedValue = filteredValue ? filteredValue.slice(0, 20) : '';
    if (limitedValue !== filteredValue && filteredValue.length > 20) {
        ElMessage.warning('上下文最多只能输入20个字符');
    }
    // 更新 formData.context，watch 监听器会自动同步到 draftData
    formData.context = limitedValue;
    // 触发表单验证
    nextTick(() => {
        formRef.value?.validateField('context');
    });
};

/**
 * @description 处理英文名称输入，限制只能输入英文，最大长度为20个字符
 */
const handleNameInput = value => {
    const filteredValue = filterEnglishOnly(value);
    if (filteredValue !== value) {
        // 显示提示信息
        ElMessage.warning('英文名称只能输入英文字母、数字、下划线和连字符');
    }
    // 限制最大长度为20个字符
    const limitedValue = filteredValue ? filteredValue.slice(0, 20) : '';
    if (limitedValue !== filteredValue && filteredValue.length > 20) {
        ElMessage.warning('英文名称最多只能输入20个字符');
    }
    // 更新 formData.name，watch 监听器会自动同步到 draftData
    formData.name = limitedValue;
    // 触发表单验证
    nextTick(() => {
        formRef.value?.validateField('name');
    });
};

/**
 * @description 表单数据（从 draftData 中提取，用于表单绑定）
 */
const formData = reactive({
    name: '',
    nameCn: '',
    context: '', // 添加上下文字段用于表单验证
    methodType: '',
    genDatasource: '',
    // genSchema: '',
    genTableName: '',
    outParams: [], // 字段名数组，用于字段选择器
    expression: '',
});

/**
 * @description 从 draftData 同步数据到 formData
 */
const syncDraftToForm = () => {
    const methodData = getMethodData();

    // 转换 methodType：数字转字符串（1->GET, 2->POST）
    let methodTypeValue = methodData.methodType;
    if (typeof methodTypeValue === 'number') {
        const methodTypeMap = { 1: 'GET', 2: 'POST' };
        methodTypeValue = methodTypeMap[methodTypeValue] || 'GET';
    } else if (methodTypeValue === '1') {
        methodTypeValue = 'GET';
    } else if (methodTypeValue === '2') {
        methodTypeValue = 'POST';
    }

    formData.name = methodData.name;
    formData.nameCn = methodData.nameCn;
    formData.context = state.draftData?.context || '';
    formData.methodType = methodTypeValue;
    formData.genDatasource = methodData.genDatasource;
    // formData.genSchema = methodData.genSchema;
    formData.genTableName = methodData.genTableName;
    // 从输出参数对象数组中提取字段名，组成字段名数组
    if (methodData.outParams && Array.isArray(methodData.outParams)) {
        formData.outParams = methodData.outParams.map(param => param.name || param).filter(Boolean);
    } else if (methodData.outParams && typeof methodData.outParams === 'string') {
        // 兼容字符串格式
        formData.outParams = methodData.outParams
            .split(',')
            .map(f => f.trim())
            .filter(f => f);
    } else {
        formData.outParams = [];
    }
    formData.expression = methodData.expression;
};

/**
 * @description 加载数据表列表
 */
const loadDatabaseTables = async dataSourceName => {
    if (!dataSourceName) return;

    try {
        const tables = await getDatabaseTables(dataSourceName);
        state.dataTableOptions = tables;
    } catch (error) {
        console.error('加载数据表列表失败:', error);
    }
};

/**
 * @description 加载字段列表
 */
const loadTableFields = async () => {
    if (!formData.genDatasource || !formData.genTableName) return;

    try {
        const fields = await getTableFields(formData.genDatasource, formData.genTableName, formData.genSchema || '');
        state.fieldListOptions = fields;
    } catch (error) {
        console.error('加载字段列表失败:', error);
    }
};

/**
 * @description 初始化数据源相关数据
 */
const initDataSourceData = async () => {
    await getDataSourceList();

    // 将 genDatasource 转换为ID（如果是名称，转换为ID；如果是ID，保持不变）
    const currentDataSource = formData.genDatasource;
    if (currentDataSource) {
        const dataSourceId = getDataSourceNameById(currentDataSource);
        if (dataSourceId) {
            // 更新 draftData 中的数据源ID
            state.draftData.genMethod.genDatasource = dataSourceId;
            // 同步到 formData（使用ID）
            formData.genDatasource = dataSourceId;
        }

        // 加载数据表列表（使用ID）
        if (dataSourceId || currentDataSource) {
            await loadDatabaseTables(dataSourceId || currentDataSource);
        }
    }

    // 如果已有数据表，加载字段列表
    if (formData.genTableName) {
        await loadTableFields();
    }
};

/**
 * @description 初始化表单数据
 */
const initFormData = async newData => {
    try {
        state.draftData = JSON.parse(JSON.stringify(newData || {}));

        // 同步数据到 formData
        syncDraftToForm();

        // 初始化时加载数据源列表并处理数据
        const methodData = getMethodData();
        if (methodData.genDatasource) {
            await initDataSourceData();
        }
    } catch (e) {
        console.error('初始化表单数据失败:', e);
        state.draftData = { ...(newData || {}) };
        syncDraftToForm();
    }
};

/**
 * @description 同步表单数据到草稿数据
 */
const syncFormDataToDraft = () => {
    // 确保 draftData 和 genMethod 存在
    if (!state.draftData) {
        state.draftData = {};
    }
    if (!state.draftData.genMethod) {
        state.draftData.genMethod = {};
    }

    // 转换 methodType：字符串转数字（GET->1, POST->2）
    let methodTypeValue = formData.methodType;
    if (typeof methodTypeValue === 'string') {
        const methodTypeMap = { GET: 1, POST: 2 };
        methodTypeValue = methodTypeMap[methodTypeValue] || 1;
    } else if (methodTypeValue === '1') {
        methodTypeValue = 1;
    } else if (methodTypeValue === '2') {
        methodTypeValue = 2;
    }

    // 确保数据结构存在（兼容对象和数组）
    // 同步数据到 genMethod（兼容对象和数组）
    const targetMethod = state.draftData.genMethod;
    // 确保服务名称同步到 genMethod.nameCn
    targetMethod.nameCn = formData.nameCn || '';
    // 同步英文名称到 genMethod.name
    targetMethod.name = formData.name || '';
    // 同步上下文到 draftData
    if (!state.draftData) {
        state.draftData = {};
    }
    state.draftData.context = formData.context || '';
    targetMethod.methodType = methodTypeValue;
    // 确保保存的是数据源ID，而不是名称
    // formData.genDatasource 现在应该是ID（因为value是id）
    targetMethod.genDatasource = formData.genDatasource;
    // targetMethod.genSchema = formData.genSchema;
    targetMethod.genTableName = formData.genTableName;
    // 注意：outParams 不应该在这里同步，因为它存储的是字段名数组
    // 而 targetMethod.outParams 应该存储输出参数对象数组，由 updateOutputParameters 函数维护
    targetMethod.expression = formData.expression;
};

/**
 * @description 触发父组件更新
 */
const emitUpdate = () => {
    emit('update:data', { ...state.draftData });
};

/**
 * @description 监听外部数据变化
 */
watch(
    () => props.data,
    async newVal => {
        isInternalUpdate = true;
        await initFormData(newVal);
        await nextTick();
        isInternalUpdate = false;
    },
    { immediate: true, deep: true }
);

/**
 * @description 监听表单数据变化，同步到草稿数据并触发父组件更新
 */
watch(
    () => formData,
    () => {
        if (!isInternalUpdate) {
            syncFormDataToDraft();
            emitUpdate();
        }
    },
    { deep: true }
);

/**
 * @description 处理数据源变化
 */
const handleDataSourceChange = async () => {
    // 重置相关字段
    formData.genTableName = '';
    formData.outParams = [];
    // formData.genSchema = '';

    state.dataTableOptions = [];
    state.fieldListOptions = [];

    // 清空输出参数
    if (state.draftData.genMethod) {
        state.draftData.genMethod.outParams = [];
    }

    // 加载数据表列表
    if (formData.genDatasource) {
        await loadDatabaseTables(formData.genDatasource);

        // 自动选择数据表的第一条
        if (state.dataTableOptions.length > 0) {
            formData.genTableName = state.dataTableOptions[0].value;
            // 加载字段列表
            await loadTableFields();
        }
    }

    // 同步到 draftData
    syncFormDataToDraft();

    // 更新输出参数
    updateOutputParameters();
    emitUpdate();
};

/**
 * @description 处理数据表变化
 */
const handleTableChange = async () => {
    // 重置字段
    formData.outParams = [];
    state.fieldListOptions = [];

    // 清空输出参数
    if (state.draftData.genMethod) {
        state.draftData.genMethod.outParams = [];
    }

    // 同步到 draftData
    syncFormDataToDraft();

    // 加载字段列表
    if (formData.genTableName) {
        await loadTableFields();
    }

    // 更新输出参数
    updateOutputParameters();
    emitUpdate();
};

/**
 * @description 处理字段变化
 */
const handleFieldsChange = () => {
    // 更新输出参数
    updateOutputParameters();
    // 同步到 draftData 并触发父组件更新
    emitUpdate();
};

/**
 * @description 更新输出参数（根据选中的字段）
 */
const updateOutputParameters = () => {
    // 处理 outParams 可能是字符串或数组的情况
    let selectedFields = [];
    const currentFields = formData.outParams;
    if (currentFields) {
        if (Array.isArray(currentFields)) {
            selectedFields = currentFields;
        } else if (typeof currentFields === 'string') {
            selectedFields = currentFields
                .split(',')
                .map(f => f.trim())
                .filter(f => f);
        }
    }

    // 如果没有选中字段，清空输出参数
    if (selectedFields.length === 0) {
        state.draftData.genMethod.outParams = [];
        return;
    }

    const outParams = selectedFields.map(fieldName => {
        const fieldInfo = state.fieldListOptions.find(item => item.value === fieldName);
        let existingParam;
        // 根据数据结构获取现有参数
        const methodData = getMethodData();
        if (methodData?.outParams) {
            existingParam = methodData.outParams.find(param => param.name === fieldName);
        }

        return {
            name: fieldName,
            type: existingParam?.type || 0,
            remarks: fieldInfo ? fieldInfo.comment : fieldName,
        };
    });

    // 设置输出参数到 genMethod（兼容对象和数组）
    state.draftData.genMethod.outParams = outParams;
};

// 组件挂载时初始化
onMounted(async () => {
    await getDataSourceList();
    if (formData.genDatasource) {
        await initDataSourceData();
    }
});
</script>

<style scoped lang="scss">
.service-basic-info {
    margin-bottom: 32px;
}

.section-title {
    font-size: 16px;
    font-weight: 600;
    color: #409eff;
    padding-bottom: 8px;
}
</style>
