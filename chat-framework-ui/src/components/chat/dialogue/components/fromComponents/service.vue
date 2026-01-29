<script setup name="service">
/**
 * 接口生成配置表单组件
 * 用于配置API接口的相关参数，包括基本信息、方法类型、参数定义和数据源连接
 */
import { ref, watch, onMounted, onUnmounted, useTemplateRef, nextTick } from 'vue';
import { isDisabled, form, senderValue, showHeaderFlog } from '@/components/chat/dialogue/store/input.js';
import { ElMessage } from 'element-plus';
import { useDataSourceInfo } from '@/components/chat/dialogue/components/DataCatalog/righStore.js';
import { useDialogInput } from '@/components/chat/dialogue/hooks/useDialogInput.js';
defineOptions({
    name: 'ApiInterfaceConfigForm',
});

const formRef = useTemplateRef('formRef');

/**
 * 表单数据的本地副本
 * @type {Object}
 */
const formData = ref({
    nameCn: form.nameCn || '',
    methodType: form.methodType || 'GET',
    dataSource: form.dataSource || '',
    database: form.database || '',
    dataTable: form.dataTable || '',
    fieldList: form.fieldList || [],
    context: form.context || '',
    name: form.name || '',
    inParams: form.inParams || [
        {
            paramName: 'offset',
            paramLocation: 'path',
            required: 'true',
            type: 'int',
            defaultValue: '0',
            description: '偏移量',
            remark: '偏移量',
        },
        {
            paramName: 'rows',
            paramLocation: 'path',
            required: 'true',
            type: 'int',
            defaultValue: '10',
            description: '分页大小',
            remark: '获取数据量',
        },
        // {
        //     paramName: 'name',
        //     paramLocation: 'path',
        //     required: 'true',
        //     type: 'string',
        //     defaultValue: '张三',
        //     description: '名字',
        //     remark: '名称',
        // },
    ],
    outParams: form.outParams || [],
});

/**
 * @description 验证英文名称格式（上下文和服务英文名称通用）
 * @param {String} value - 待验证的值
 * @returns {Boolean|String} 验证通过返回true，失败返回错误信息
 */
const validateEnglishName = (value, fieldName = '') => {
    if (!value) {
        return `${fieldName}不能为空`;
    }
    // 只允许英文字母、数字、下划线和连字符
    if (!/^[a-zA-Z0-9_-]+$/.test(value)) {
        return `${fieldName}只能包含英文字母、数字、下划线和连字符`;
    }
    // 不能以数字开头
    if (/^\d/.test(value)) {
        return `${fieldName}不能以数字开头`;
    }
    // 不能以连字符开头
    if (/^-/.test(value)) {
        return `${fieldName}不能以连字符开头`;
    }
    // 不能以连字符结尾
    if (/-$/.test(value)) {
        return `${fieldName}不能以连字符结尾`;
    }
    // 不能包含连续的两个连字符
    if (/--/.test(value)) {
        return `${fieldName}不能包含连续的连字符`;
    }
    // 长度限制（最大20个字符）
    if (value.length > 20) {
        return `${fieldName}长度不能超过20个字符`;
    }
    return true;
};

/**
 * 表单验证规则
 */
const formRules = {
    nameCn: [
        { required: true, message: '请输入服务名称', trigger: 'blur' },
        {
            validator: (rule, value, callback) => {
                if (!value) {
                    callback();
                    return;
                }
                if (value.length > 20) {
                    callback(new Error('服务名称长度不能超过20个字符'));
                } else {
                    callback();
                }
            },
            trigger: ['blur', 'change'],
        },
    ],
    methodType: [{ required: true, message: '请选择方法类型', trigger: 'change' }],
    dataSource: [{ required: true, message: '请选择数据源', trigger: 'change' }],
    // database: [{ required: false, message: '请输入模式名称', trigger: 'blur' }],
    dataTable: [{ required: true, message: '请选择数据表', trigger: 'change' }],

    context: [
        {
            required: true,
            message: '请输入上下文',
            trigger: 'blur',
        },
        {
            validator: (rule, value, callback) => {
                const result = validateEnglishName(value, '上下文');
                if (result === true) {
                    callback();
                } else {
                    callback(new Error(result));
                }
            },
            trigger: ['blur', 'change'],
        },
    ],
    name: [
        {
            required: true,
            message: '请输入服务英文名称',
            trigger: 'blur',
        },
        {
            validator: (rule, value, callback) => {
                const result = validateEnglishName(value, '服务英文名称');
                if (result === true) {
                    callback();
                } else {
                    callback(new Error(result));
                }
            },
            trigger: ['blur', 'change'],
        },
    ],
    inParams: [{ required: true, message: '请输入参数', trigger: 'blur' }],
};

/**
 * 方法类型选项
 */
const methodTypeOptions = ref([
    { label: 'GET', value: 'GET' },
    { label: 'POST', value: 'POST' },
]);

/**
 * 使用公共的数据源信息管理
 */
const {
    dataSourceOptions,
    getDataSourceList: fetchDataSourceList,
    getDatabaseTables: fetchDatabaseTables,
    getTableFields: fetchTableFields,
    getDataSourceLabel,
} = useDataSourceInfo();

/**
 * 使用对话框输入相关的 store
 */
const { buildPromptMessage } = useDialogInput();

/**
 * 数据库选项 - 从API获取
 */
const databaseOptions = ref([]);

/**
 * 数据表选项 - 从API获取
 */
const dataTableOptions = ref([]);

/**
 * 字段列表选项 - 从API获取
 */
const fieldListOptions = ref([]);

/**
 * @description 统一监听表单相关字段变化，优化依赖收集与重置逻辑
 */
watch(
    formData,
    (newVal, oldVal) => {
        // 监听数据源变化，重置相关字段并获取数据表
        if (oldVal.dataSource !== newVal.dataSource) {
            console.log('数据源变化:', oldVal.dataSource, '->', newVal.dataSource); // 调试日志
            getDataSourceDatabases();
        }

        // 监听数据库变化，重置数据表并重新获取
        if (oldVal.database !== newVal.database) {
            formData.value.dataTable = '';
            formData.value.fieldList = '';
            dataTableOptions.value = [];
            fieldListOptions.value = [];
            // 如果选择了数据源，重新获取数据表列表
            if (newVal.dataSource) {
                getDatabaseTables();
            }
        }

        // 监听数据表变化，获取字段列表
        if (oldVal.dataTable !== newVal.dataTable) {
            formData.value.fieldList = '';
            fieldListOptions.value = [];
            if (newVal.dataTable) {
                getTableFields();
            }
        }

        // 监听输入参数和输出参数变化
        const inParamsChanged = JSON.stringify(oldVal.inParams) !== JSON.stringify(newVal.inParams);
        const outParamsChanged = JSON.stringify(oldVal.outParams) !== JSON.stringify(newVal.outParams);

        if (inParamsChanged || outParamsChanged) {
            console.log('参数变化:', {
                inParamsChanged,
                outParamsChanged,
                newInParams: newVal.inParams,
                newOutParams: newVal.outParams,
            });
        }

        getFormData();
        handleSubmit();
    },
    { deep: true }
);

/**
 * @description 监听数据源列表变化，如果数据源名称还是ID，则重新更新
 */
watch(
    () => dataSourceOptions.value,
    () => {
        if (formData.value.dataSource) {
            // 如果dataSource还是数字ID，说明之前数据源列表还没加载，现在重新获取名称
            const dataSourceName = getDataSourceLabel(formData.value.dataSource);
            if (dataSourceName && dataSourceName !== formData.value.dataSource) {
                // 更新 form store 中的数据源名称
                if (form.dataSource === formData.value.dataSource) {
                    form.dataSource = dataSourceName;
                    if (showHeaderFlog.value) {
                        const promptMessage = buildPromptMessage();
                        senderValue.value = promptMessage;
                    }
                }
            }
        }
    },
    { deep: true }
);

/**
 * 在组件挂载完成后触发componentMounted事件
 */
onMounted(() => {
    senderValue.value = buildPromptMessage();

    fetchDataSourceList();
    handleSubmit();
    // 初始化时同步数据到父组件
    getFormData();
});

onUnmounted(() => {
    isDisabled.value = false;
});

/**
 * 提交表单
 */
async function handleSubmit() {
    try {
        await formRef.value.validate();
        isDisabled.value = false;
    } catch (error) {
        isDisabled.value = true;
    }
}

/**
 * @description 同步数据到 form store（用于提示词生成）
 */
const syncDataToFormStore = () => {
    // 获取数据源名称（如果数据源列表已加载）
    const dataSourceName = formData.value.dataSource ? getDataSourceLabel(formData.value.dataSource) : '';

    // 确保 inParams 和 outParams 是数组格式，并且包含正确的字段
    const inParams = (formData.value.inParams || [])
        .filter(param => param && param.paramName && param.paramName.trim() !== '') // 过滤掉空参数
        .map(param => ({
            paramName: param.paramName || '',
            required: param.required === 'true' || param.required === true ? 'true' : 'false', // 确保是字符串格式
            type: param.type || 'string',
            description: param.description || '',
            defaultValue: param.defaultValue || '',
            remark: param.remark || '',
        }));

    const outParams = (formData.value.outParams || [])
        .filter(param => param && param.paramName && param.paramName.trim() !== '') // 过滤掉空参数
        .map(param => ({
            paramName: param.paramName || '',
            type: param.type || 'string',
            description: param.description || '',
            remark: param.remark || '',
        }));

    // 准备提示词格式的数据
    const promptData = {
        // 基本信息
        nameCn: formData.value.nameCn || '',
        name: formData.value.name || '',
        context: formData.value.context || '',
        methodType: formData.value.methodType || '',
        // 数据源配置：将dataSource(ID)转换为名称
        dataSource: dataSourceName,
        database: formData.value.database || '',
        dataTable: formData.value.dataTable || '',
        fieldList: formData.value.fieldList || [],
        // 参数配置：确保格式正确
        inParams: inParams,
        outParams: outParams,
    };

    // 批量更新 form store - 使用 Object.assign 避免重复赋值
    Object.assign(form, {
        nameCn: promptData.nameCn,
        name: promptData.name,
        context: promptData.context,
        methodType: promptData.methodType,
        dataSource: promptData.dataSource,
        database: promptData.database,
        dataTable: promptData.dataTable,
        fieldList: promptData.fieldList,
        // 确保数组被正确赋值（使用展开运算符创建新数组，确保响应式更新）
        inParams: [...inParams],
        outParams: [...outParams],
    });

    // 调试日志
    console.log('form store 更新后:', {
        formInParams: form.inParams,
        formOutParams: form.outParams,
        formInParamsLength: form.inParams?.length,
        formOutParamsLength: form.outParams?.length,
    });

    // 更新提示词 - 使用 nextTick 确保响应式更新完成后再生成提示词
    if (showHeaderFlog.value) {
        nextTick(() => {
            const promptMessage = buildPromptMessage();
            console.log('生成的提示词:', promptMessage);
            senderValue.value = promptMessage;
        });
    }
};

/**
 * 向父组件发送表单数据
 * 使用与API数据一致的字段名，便于数据处理和传递
 */
const getFormData = () => {
    // 生成SQL表达式（如果字段列表存在）
    let expression = '';
    if (formData.value.fieldList && formData.value.fieldList.length > 0) {
        const fields = formData.value.fieldList.join(', ');
        const tableName = formData.value.dataTable || '';
        expression = `SELECT ${fields} FROM ${tableName}`;
    }

    // 确保所有字段都有值，避免undefined
    const convertedData = {
        // 服务基本信息（API格式）
        name: formData.value.name || '', // 服务英文名称
        nameCn: formData.value.nameCn || '', // 服务中文名称
        description: '', // 服务描述
        methodType: formData.value.methodType, // HTTP方法类型（1=GET, 2=POST）
        context: formData.value.context || '', // 上下文

        // 数据源配置信息（API格式）
        genDatasource: formData.value.dataSource || '', // 数据源ID
        // genSchema: formData.value.database || '', // 数据库模式名称
        genTableName: formData.value.dataTable || '', // 数据表名称
        genFields: formData.value.fieldList || [], // 选中的字段列表（数组格式）
        expression: expression, // SQL表达式
    };

    // 同步数据到 form store（用于提示词生成）
    syncDataToFormStore();

    return convertedData;
};

/**
 * 获取数据源对应的数据库列表
 */
const getDataSourceDatabases = async () => {
    // 重置相关字段
    formData.value.database = '';
    formData.value.dataTable = '';
    databaseOptions.value = [];
    dataTableOptions.value = [];

    // 如果选择了数据源，获取对应的数据表
    if (formData.value.dataSource) {
        await getDatabaseTables();
    }
};

/**
 * 获取数据库对应的数据表列表
 */
const getDatabaseTables = async () => {
    if (!formData.value.dataSource) {
        return;
    }

    try {
        // 使用公共方法获取数据表列表
        const tables = await fetchDatabaseTables(formData.value.dataSource, formData.value.database || '');
        dataTableOptions.value = tables;
    } catch (error) {
        console.error('获取数据表列表失败:', error);
    }
};

/**
 * 获取数据表对应的字段列表
 */
const getTableFields = async () => {
    if (!formData.value.dataSource || !formData.value.dataTable) {
        return;
    }

    try {
        // 使用公共方法获取字段列表
        const fields = await fetchTableFields(
            formData.value.dataSource,
            formData.value.dataTable,
            formData.value.database || ''
        );
        fieldListOptions.value = fields;
    } catch (error) {
        console.error('获取字段列表失败:', error);
        ElMessage.error('获取字段列表失败');
    }
};

/**
 * @description 添加输入参数，最大限制为6条
 */
const addParameter = () => {
    if (formData.value.inParams.length >= 6) {
        ElMessage.warning('参数最多只能添加6条');
        return;
    }
    formData.value.inParams.push({
        paramName: '',
        paramLocation: 'path',
        required: 'true',
        type: 'string',
        defaultValue: '',
        description: '',
        remark: '',
    });
};

/**
 * 删除输入参数
 * @param {number} index - 参数索引
 */
const removeParameter = index => {
    if (formData.value.inParams.length > 1) {
        formData.value.inParams.splice(index, 1);
    }
};

/**
 * 处理字段选择变化
 * @param {Array} selectedFields - 选中的字段数组
 */
const handleFieldSelectionChange = selectedFields => {
    console.log('字段选择变化:', selectedFields);

    // 清空输出参数表格
    formData.value.outParams = [];

    // 根据选中的字段生成输出参数
    selectedFields.forEach(fieldName => {
        // 从字段选项中找到对应的字段信息
        const fieldInfo = fieldListOptions.value.find(item => item.value === fieldName);
        formData.value.outParams.push({
            paramName: fieldName,
            type: 'string',
            description: fieldInfo ? fieldInfo.comment : fieldName,
            remark: fieldInfo ? fieldInfo.comment : fieldName,
        });
    });

    console.log('输出参数已更新:', formData.value.outParams);
};
</script>
<template>
    <el-form ref="formRef" :model="formData" :rules="formRules" class="my_form_edit" label-width="120px">
        <div class="customer_write_form_box">
            <div class="customer_write_form_box_block">
                <el-row :gutter="20">
                    <el-col :span="8">
                        <el-form-item label="服务名称:" prop="nameCn" required>
                            <el-input
                                v-model="formData.nameCn"
                                placeholder="请输入服务名称"
                                clearable
                                :maxlength="20"
                            />
                        </el-form-item>

                        <el-form-item label="数据源:" prop="dataSource" required>
                            <el-select
                                v-model="formData.dataSource"
                                @change="getDataSourceDatabases"
                                placeholder="请选择数据源"
                                style="width: 100%"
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
                        <el-form-item label="方法类型:" prop="methodType" required>
                            <el-select
                                v-model="formData.methodType"
                                placeholder="请选择方法类型"
                                style="width: 100%"
                                clearable
                            >
                                <el-option
                                    v-for="item in methodTypeOptions"
                                    :key="item.value"
                                    :label="item.label"
                                    :value="item.value"
                                />
                            </el-select>
                        </el-form-item>
                    </el-col>
                    <el-col :span="8">
                        <el-form-item label="服务英文名称:" prop="name" required>
                            <el-input
                                v-model="formData.name"
                                placeholder="请输入服务英文名称"
                                clearable
                                :maxlength="20"
                            />
                        </el-form-item>

                        <el-form-item label="数据表:" prop="dataTable" required>
                            <el-select
                                v-model="formData.dataTable"
                                @change="getTableFields"
                                placeholder="请选择数据表"
                                style="width: 100%"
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
                        <!-- <el-form-item label="模式名称:" prop="database">
                            <el-input
                                v-model="formData.database"
                                placeholder="请输入模式名称"
                                clearable
                                :maxlength="20"
                                
                            />
                        </el-form-item> -->
                    </el-col>
                    <el-col :span="8">
                        <el-form-item label="上下文:" prop="context" required>
                            <el-input v-model="formData.context" placeholder="请输入上下文" clearable :maxlength="20" />
                        </el-form-item>
                        <el-form-item label="字段名:" prop="fieldList">
                            <el-select
                                v-model="formData.fieldList"
                                placeholder="请选择字段"
                                style="width: 100%"
                                multiple
                                clearable
                                collapse-tags
                                collapse-tags-tooltip
                                @change="handleFieldSelectionChange"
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

                <!-- 输入参数表格 -->
                <el-row class="mt-20px">
                    <el-col :span="24">
                        <el-form-item label="输入参数:" prop="inParams">
                            <el-table :data="formData.inParams" border style="width: 100%" class="transparent-table">
                                <el-table-column width="60" type="index">
                                    <template #header>
                                        <el-button
                                            type="primary"
                                            size="small"
                                            icon="el-icon-plus"
                                            circle
                                            @click="addParameter"
                                            title="新增参数"
                                        />
                                    </template>
                                </el-table-column>
                                <el-table-column label="参数名称" width="120">
                                    <template #default="{ row }">
                                        <el-input v-model="row.paramName" placeholder="请输入参数名" size="small" />
                                    </template>
                                </el-table-column>
                                <el-table-column label="参数位置" width="100">
                                    <template #default="{ row }">
                                        <el-select v-model="row.paramLocation" size="small" style="width: 100%">
                                            <el-option label="path" value="path" />
                                            <el-option label="query" value="query" />
                                            <el-option label="body" value="body" />
                                            <el-option label="header" value="header" />
                                        </el-select>
                                    </template>
                                </el-table-column>
                                <el-table-column label="参数类型" width="100">
                                    <template #default="{ row }">
                                        <el-select v-model="row.type" size="small" style="width: 100%">
                                            <el-option label="string" value="string" />
                                            <el-option label="int" value="int" />
                                        </el-select>
                                    </template>
                                </el-table-column>
                                <el-table-column label="是否必填" width="100">
                                    <template #default="{ row }">
                                        <el-select v-model="row.required" size="small" style="width: 100%">
                                            <el-option label="是" value="true" />
                                            <el-option label="否" value="false" />
                                        </el-select>
                                    </template>
                                </el-table-column>
                                <el-table-column label="参数值" width="80">
                                    <template #default="{ row }">
                                        <el-input v-model="row.defaultValue" placeholder="参数值" size="small" />
                                    </template>
                                </el-table-column>
                                <!-- <el-table-column label="说明">
                                    <template #default="{ row }">
                                        <el-input v-model="row.description" placeholder="请输入说明" size="small" />
                                    </template>
                                </el-table-column> -->
                                <!-- <el-table-column label="备注">
                                    <template #default="{ row }">
                                        <el-input v-model="row.remark" placeholder="备注" size="small" />
                                    </template>
                                </el-table-column> -->
                                <el-table-column label="操作" width="80">
                                    <template #default="{ $index }">
                                        <el-button
                                            type="danger"
                                            size="small"
                                            @click="removeParameter($index)"
                                            :disabled="formData.inParams.length <= 1"
                                        >
                                            删除
                                        </el-button>
                                    </template>
                                </el-table-column>
                            </el-table>
                        </el-form-item>
                    </el-col>
                </el-row>

                <!-- 输出参数表格 -->
                <el-row>
                    <el-col :span="24">
                        <el-form-item label="输出参数:" prop="outParams">
                            <el-table :data="formData.outParams" border style="width: 100%" class="transparent-table">
                                <el-table-column label="#" width="60" type="index"></el-table-column>
                                <el-table-column label="参数名称" width="200">
                                    <template #default="{ row }">
                                        <el-input v-model="row.paramName" placeholder="请输入参数名" size="small" />
                                    </template>
                                </el-table-column>
                                <el-table-column label="参数类型" width="120">
                                    <template #default="{ row }">
                                        <el-select v-model="row.type" size="small" style="width: 100%">
                                            <el-option label="string" value="string" />
                                            <el-option label="int" value="int" />
                                            <el-option label="number" value="number" />
                                            <el-option label="boolean" value="boolean" />
                                            <el-option label="array" value="array" />
                                            <el-option label="object" value="object" />
                                        </el-select>
                                    </template>
                                </el-table-column>
                                <el-table-column label="说明">
                                    <template #default="{ row }">
                                        <el-input v-model="row.description" placeholder="请输入说明" size="small" />
                                    </template>
                                </el-table-column>
                                <!-- <el-table-column label="备注">
                                    <template #default="{ row }">
                                        <el-input v-model="row.remark" placeholder="备注" size="small" />
                                    </template>
                                </el-table-column> -->
                            </el-table>
                        </el-form-item>
                    </el-col>
                </el-row>
            </div>
        </div>
    </el-form>
</template>

<style scoped lang="scss">
.my_form_edit {
    font-size: 14px;
    margin-top: 10px;
    border-top: 1px solid #eaeaea;
    .label-flex {
        font-size: 16px;
        font-weight: 500;
        color: #333333;
        line-height: 24px;
        text-align: left;
        font-style: normal;
        margin-bottom: 10px;
    }

    .form-actions {
        display: flex;
        justify-content: center;
        gap: 12px;
        margin-top: 24px;
    }

    // 参数信息表格透明背景
    :deep(.transparent-table) {
        background: transparent !important;

        .el-table__header-wrapper,
        .el-table__body-wrapper {
            background: transparent !important;
        }

        .el-table__header th,
        .el-table__header tr,
        .el-table__body td {
            background: transparent !important;
        }

        .el-table__row {
            background: transparent !important;
        }

        .el-table__row:hover {
            background: rgba(255, 255, 255, 0.1) !important;
        }
    }
}
</style>
