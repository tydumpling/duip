<template>
    <div class="parameter-table-wrapper">
        <!-- 输入参数表格 -->
        <div v-if="type === 'input'" class="parameter-section">
            <div class="section-title">
                {{ title || '输入参数' }}
            </div>
            <div class="parameter-list">
                <el-table :data="localParameters" border size="small" class="parameter-table" empty-text="暂无参数">
                    <el-table-column width="60" type="index">
                        <template #header>
                            <el-button
                                v-if="!readonly"
                                type="primary"
                                size="small"
                                icon="el-icon-plus"
                                circle
                                @click="handleAddParameter"
                                title="新增参数"
                            />
                            <span v-else>#</span>
                        </template>
                    </el-table-column>
                    <el-table-column prop="name" label="参数名">
                        <template #default="{ row, $index }">
                            <el-input
                                v-if="!readonly"
                                v-model="row.name"
                                size="small"
                                placeholder="请输入参数名"
                                :class="{ 'is-error': row.nameError }"
                                @blur="handleParameterNameBlur(row, $index)"
                                @input="handleParameterNameInput(row)"
                            />
                            <span v-else>{{ row.name }}</span>
                            <div v-if="row.nameError" class="error-message">
                                {{ row.nameError }}
                            </div>
                        </template>
                    </el-table-column>

                    <el-table-column prop="isRequired" label="必选" width="80" align="center">
                        <template #default="{ row }">
                            <el-switch
                                v-if="!readonly"
                                v-model="row.isRequired"
                                :active-value="'1'"
                                :inactive-value="'0'"
                                @change="handleParameterChange"
                            />
                            <span v-else>{{ row.isRequired === '1' ? '是' : '否' }}</span>
                        </template>
                    </el-table-column>

                    <el-table-column prop="type" label="类型" width="100">
                        <template #default="{ row }">
                            <el-select v-if="!readonly" v-model="row.type" size="small" @change="handleTypeChange(row)">
                                <el-option label="string" :value="0" />
                                <el-option label="int" :value="1" />
                            </el-select>
                            <span v-else>{{ getTypeLabel(row.type) }}</span>
                        </template>
                    </el-table-column>

                    <!-- <el-table-column prop="apiDescribe" label="说明" min-width="150">
                        <template #default="{ row }">
                            <el-input
                                v-if="!readonly"
                                v-model="row.apiDescribe"
                                size="small"
                                placeholder="请输入参数说明"
                                @blur="handleParameterChange"
                            />
                            <span v-else>{{ row.apiDescribe }}</span>
                        </template>
                    </el-table-column> -->

                    <el-table-column prop="defaultValue" label="参数值" width="150">
                        <template #default="{ row }">
                            <el-input
                                v-if="!readonly"
                                v-model="row.defaultValue"
                                :type="row.type === 1 ? 'number' : 'text'"
                                size="small"
                                placeholder="请输入参数值"
                                @blur="handleDefaultValueBlur(row)"
                                @input="handleDefaultValueInput(row)"
                            />
                            <span v-else>{{ row.defaultValue || '-' }}</span>
                            <div v-if="row.defaultValueError" class="error-message">
                                {{ row.defaultValueError }}
                            </div>
                        </template>
                    </el-table-column>

                    <el-table-column v-if="!readonly" label="操作" width="80" align="center">
                        <template #default="{ $index }">
                            <el-button
                                type="danger"
                                size="small"
                                icon="el-icon-delete"
                                @click="handleDeleteParameter($index)"
                            />
                        </template>
                    </el-table-column>
                </el-table>
            </div>
        </div>

        <!-- 输出参数表格 -->
        <div v-else class="parameter-section">
            <div class="section-title">
                {{ title || '输出参数' }}
            </div>

            <div class="parameter-list">
                <el-table :data="localParameters" border size="small" class="parameter-table" empty-text="暂无输出参数">
                    <el-table-column label="#" width="60" type="index" />
                    <el-table-column prop="name" label="参数名称" width="200">
                        <template #default="{ row }">
                            {{ row.name }}
                        </template>
                    </el-table-column>
                    <el-table-column prop="type" label="类型" width="120">
                        <template #default="{ row }">
                            {{ getTypeLabel(row.type) }}
                        </template>
                    </el-table-column>
                    <el-table-column prop="remarks" label="说明" min-width="150">
                        <template #default="{ row }">
                            {{ row.remarks }}
                        </template>
                    </el-table-column>
                </el-table>
            </div>
        </div>
    </div>
</template>

<script setup>
import { ref, watch } from 'vue';

defineOptions({
    name: 'Parameters',
});

/**
 * @description 参数表格组件，支持输入参数和输出参数两种类型
 */
const props = defineProps({
    /** 参数类型：input-输入参数，output-输出参数 */
    type: {
        type: String,
        default: 'input',
        validator: value => ['input', 'output'].includes(value),
    },
    /** 参数列表数据 */
    parameters: {
        type: Array,
        default: () => [],
    },
    /** 是否只读 */
    readonly: {
        type: Boolean,
        default: false,
    },
    /** 标题 */
    title: {
        type: String,
        default: '',
    },
});

const emit = defineEmits(['update:parameters', 'change']);

// 本地参数列表
const localParameters = ref([]);

/**
 * @description 获取类型标签
 * @param {number} type - 类型值
 * @returns {string} 类型标签
 */
const getTypeLabel = type => {
    const typeMap = {
        0: 'string',
        1: 'int',
    };
    return typeMap[type] || 'string';
};

/**
 * @description 初始化参数数据
 */
const initParameters = () => {
    localParameters.value = JSON.parse(JSON.stringify(props.parameters || [])).map(param => {
        // 处理参数值：确保能在input中正确显示
        let defaultValue = param.defaultValue;

        // 处理 null 和 undefined，转换为空字符串
        if (defaultValue === null || defaultValue === undefined) {
            defaultValue = '';
        } else if (param.type === 1) {
            // int类型：将数字转换为字符串以便在input中显示
            defaultValue = String(defaultValue);
        } else if (param.type === 0) {
            // string类型：确保是字符串
            defaultValue = String(defaultValue);
        }

        return {
            ...param,
            defaultValue,
            nameError: '', // 添加错误信息字段
            defaultValueError: '', // 添加参数值错误信息字段
        };
    });
};

/**
 * @description 监听外部参数变化
 */
watch(
    () => props.parameters,
    () => {
        initParameters();
    },
    { immediate: true, deep: true }
);

/**
 * @description 校验参数名格式
 * @param {string} name - 参数名
 * @returns {string} 错误信息，空字符串表示校验通过
 */
const validateParameterName = name => {
    if (!name || !name.trim()) {
        return '参数名不能为空';
    }

    const trimmedName = name.trim();

    // 长度校验
    if (trimmedName.length > 50) {
        return '参数名长度不能超过50个字符';
    }

    // 格式校验：只能包含字母、数字、下划线，不能以数字开头
    const nameRegex = /^[a-zA-Z_][a-zA-Z0-9_]*$/;
    if (!nameRegex.test(trimmedName)) {
        return '参数名只能包含字母、数字、下划线，且不能以数字开头';
    }

    return '';
};

/**
 * @description 校验参数值格式
 * @param {Object} row - 参数行数据
 * @returns {string} 错误信息，空字符串表示校验通过
 */
const validateDefaultValue = row => {
    // 如果参数值为空，不校验
    if (!row.defaultValue || row.defaultValue === '') {
        return '';
    }

    // 如果类型是 int (值为1)，则参数值必须是数字
    if (row.type === 1) {
        const value = String(row.defaultValue).trim();
        // 检查是否为有效的整数（包括负数）
        if (!/^-?\d+$/.test(value)) {
            return 'int类型的参数值只能是数字';
        }
    }

    return '';
};

/**
 * @description 处理参数名输入
 * @param {Object} row - 参数行数据
 */
const handleParameterNameInput = row => {
    // 清除之前的错误信息
    row.nameError = '';
    handleParameterChange();
};

/**
 * @description 处理参数名失焦校验
 * @param {Object} row - 参数行数据
 * @param {number} index - 参数索引
 */
const handleParameterNameBlur = (row, index) => {
    const error = validateParameterName(row.name);
    row.nameError = error;

    // 检查是否有重复的参数名
    if (!error) {
        const trimmedName = row.name.trim();
        const duplicateIndex = localParameters.value.findIndex(
            (param, idx) => idx !== index && param.name.trim() === trimmedName
        );

        if (duplicateIndex !== -1) {
            row.nameError = '参数名不能重复';
        }
    }

    handleParameterChange();
};

/**
 * @description 处理参数值输入
 * @param {Object} row - 参数行数据
 */
const handleDefaultValueInput = row => {
    // 清除之前的错误信息
    row.defaultValueError = '';
    handleParameterChange();
};

/**
 * @description 处理参数值失焦校验
 * @param {Object} row - 参数行数据
 */
const handleDefaultValueBlur = row => {
    // 如果类型是int且参数值不为空，转换为数字类型
    if (row.type === 1 && row.defaultValue !== null && row.defaultValue !== undefined && row.defaultValue !== '') {
        const value = String(row.defaultValue).trim();
        if (/^-?\d+$/.test(value)) {
            // 验证通过，转换为数字（但为了在input中显示，仍保持字符串格式）
            // 实际转换会在handleParameterChange中进行
        }
    }

    const error = validateDefaultValue(row);
    row.defaultValueError = error;
    handleParameterChange();
};

/**
 * @description 处理类型改变
 * @param {Object} row - 参数行数据
 */
const handleTypeChange = row => {
    // 当类型改变时，如果参数值存在，需要根据新类型进行转换
    if (row.defaultValue !== null && row.defaultValue !== undefined && row.defaultValue !== '') {
        if (row.type === 1) {
            // 改为int类型：将参数值转换为字符串以便在input中显示（实际数字转换在handleParameterChange中）
            row.defaultValue = String(row.defaultValue);
        } else if (row.type === 0) {
            // 改为string类型：确保是字符串
            row.defaultValue = String(row.defaultValue);
        }
    }

    // 验证参数值
    const error = validateDefaultValue(row);
    row.defaultValueError = error;
    handleParameterChange();
};

/**
 * @description 处理新增参数
 */
const handleAddParameter = () => {
    const newParameter = {
        name: '',
        isRequired: '0',
        type: 1,
        apiDescribe: '',
        defaultValue: '',
        nameError: '',
        defaultValueError: '',
    };
    localParameters.value.push(newParameter);
    handleParameterChange();
};

/**
 * @description 处理删除参数
 * @param {number} index - 参数索引
 */
const handleDeleteParameter = index => {
    localParameters.value.splice(index, 1);
    handleParameterChange();
};

/**
 * @description 处理参数变化，触发更新事件
 */
const handleParameterChange = () => {
    // 创建副本以避免直接修改
    const parametersData = JSON.parse(JSON.stringify(localParameters.value)).map(param => {
        // 处理参数值类型转换：int类型的defaultValue应该是数字类型（或空字符串）
        if (
            param.type === 1 &&
            param.defaultValue !== null &&
            param.defaultValue !== undefined &&
            param.defaultValue !== ''
        ) {
            const value = String(param.defaultValue).trim();
            // 如果是有效的整数，转换为数字类型
            if (/^-?\d+$/.test(value)) {
                param.defaultValue = parseInt(value, 10);
            } else {
                // 如果不是有效整数，保持原值（会有验证错误提示）
                param.defaultValue = value;
            }
        } else if (
            param.type === 1 &&
            (param.defaultValue === '' || param.defaultValue === null || param.defaultValue === undefined)
        ) {
            // int类型且为空，设置为空字符串
            param.defaultValue = '';
        }
        // string类型保持字符串格式
        return param;
    });
    emit('update:parameters', parametersData);
    emit('change', parametersData);
};

/**
 * @description 验证所有参数，返回是否有错误
 * @returns {boolean} 是否有验证错误
 */
const validateAll = () => {
    let hasError = false;
    localParameters.value.forEach((param, index) => {
        const error = validateParameterName(param.name);
        if (error) {
            param.nameError = error;
            hasError = true;
        } else {
            // 检查重复
            const trimmedName = param.name.trim();
            const duplicateIndex = localParameters.value.findIndex(
                (p, idx) => idx !== index && p.name.trim() === trimmedName
            );

            if (duplicateIndex !== -1) {
                param.nameError = '参数名不能重复';
                hasError = true;
            } else {
                param.nameError = '';
            }
        }

        // 验证参数值
        const defaultValueError = validateDefaultValue(param);
        if (defaultValueError) {
            param.defaultValueError = defaultValueError;
            hasError = true;
        } else {
            param.defaultValueError = '';
        }
    });

    return hasError;
};

// 暴露方法给父组件
defineExpose({
    validateAll,
    getParameters: () => localParameters.value,
});
</script>

<style scoped lang="scss">
.parameter-table-wrapper {
    .parameter-section {
        margin-bottom: 16px;
        border-radius: 8px;
        overflow: hidden;

        .section-title {
            font-size: 16px;
            font-weight: 600;
            color: #409eff;
            margin: 20px 0 16px 0;
        }

        .parameter-list {
            .parameter-table {
                :deep(.el-table__header) {
                    background-color: #f8f9fa;

                    th {
                        background-color: #f8f9fa !important;
                        color: #606266;
                        font-weight: 500;
                        font-size: 13px;
                    }

                    // 序号列的按钮样式
                    th:first-child {
                        .cell {
                            display: flex;
                            align-items: center;
                            justify-content: center;
                        }
                    }
                }

                :deep(.el-table__body) {
                    td {
                        padding: 8px 0;
                        font-size: 13px;

                        .el-input,
                        .el-select {
                            width: 100%;
                        }

                        .el-switch {
                            transform: scale(0.8);
                        }
                    }
                }
            }
        }
    }

    // 错误提示样式
    .error-message {
        color: #f56c6c;
        font-size: 12px;
        line-height: 1.2;
        margin-top: 4px;
        word-break: break-all;
    }

    // 输入框错误状态样式
    :deep(.is-error .el-input__inner) {
        border-color: #f56c6c;
        box-shadow: 0 0 0 2px rgba(245, 108, 108, 0.2);
    }

    :deep(.is-error .el-input__inner:focus) {
        border-color: #f56c6c;
        box-shadow: 0 0 0 2px rgba(245, 108, 108, 0.2);
    }
}
</style>
