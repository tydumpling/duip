<template>
    <el-form ref="formRef" :model="formData" :rules="rules" :label-width="labelWidth">
        <el-row v-for="(rowItems, rowIndex) in visibleFieldsByRow" :key="rowIndex" :gutter="gutter">
            <el-col v-for="item in rowItems" :key="item.field" :span="item.span || 8">
                <el-form-item
                    :label="item.name"
                    :prop="item.field"
                    :required="item.required"
                    :class="item.fullWidth ? 'full-width-item' : ''"
                >
                    <!-- Input 类型 -->
                    <el-input
                        v-if="item.type === 'input'"
                        :model-value="formData[item.field]"
                        v-bind="item.props"
                        :disabled="readonly || item.props?.disabled"
                        clearable
                        @update:model-value="val => handleFieldChange(item, val)"
                    />

                    <!-- Textarea 类型 -->
                    <el-input
                        v-else-if="item.type === 'textarea'"
                        :model-value="formData[item.field]"
                        type="textarea"
                        v-bind="item.props"
                        :disabled="readonly || item.props?.disabled"
                        clearable
                        @update:model-value="val => handleFieldChange(item, val)"
                    />

                    <!-- Select 类型 -->
                    <el-select
                        v-else-if="item.type === 'select'"
                        :model-value="formData[item.field]"
                        v-bind="item.props"
                        :disabled="readonly || item.props?.disabled"
                        clearable
                        @change="val => handleFieldChange(item, val)"
                    >
                        <el-option
                            v-for="opt in getFieldOptions(item)"
                            :key="opt.value"
                            :label="opt.label"
                            :value="opt.value"
                        />
                    </el-select>

                    <!-- TreeSelect 类型 -->
                    <el-tree-select
                        v-else-if="item.type === 'tree'"
                        :model-value="formData[item.field]"
                        :data="getTreeData(item)"
                        v-bind="item.props"
                        :check-strictly="item.checkStrictly"
                        :render-after-expand="false"
                        clearable
                        :disabled="readonly || item.props?.disabled"
                        @change="val => handleFieldChange(item, val)"
                    />

                    <!-- Radio 类型 -->
                    <el-radio-group
                        v-else-if="item.type === 'radio'"
                        :model-value="formData[item.field]"
                        v-bind="item.props"
                        :disabled="readonly || item.props?.disabled"
                        clearable
                        @change="val => handleFieldChange(item, val)"
                    >
                        <el-radio
                            v-for="opt in getFieldOptions(item)"
                            :key="opt.value"
                            :label="opt.value"
                            :value="opt.value"
                        >
                            {{ opt.label }}
                        </el-radio>
                    </el-radio-group>

                    <!-- DatePicker 类型 -->
                    <el-date-picker
                        v-else-if="
                            item.type === 'date' ||
                            item.type === 'daterange' ||
                            item.type === 'datetime' ||
                            item.type === 'datetimerange'
                        "
                        :model-value="formData[item.field]"
                        :type="item.type"
                        v-bind="item.props"
                        :disabled="readonly || item.props?.disabled"
                        clearable
                        @update:model-value="val => handleFieldChange(item, val)"
                    />

                    <!-- 其他类型可以继续扩展 -->
                </el-form-item>
            </el-col>
        </el-row>
        <!-- 额外内容插槽，用于添加表单外的字段（如只读字段、计算字段等） -->
        <slot name="extra" :formData="formData" />
    </el-form>
</template>

<script setup>
import { ref, computed, onMounted, watch, isReactive, toRaw } from 'vue';

defineOptions({
    name: 'Cform',
});

/**
 * @description 通用动态表单组件
 * 支持通过 form-config 配置自动渲染表单
 * 支持的表单类型：
 * - input: 输入框
 * - textarea: 文本域
 * - select: 下拉选择
 * - tree: 树形选择
 * - radio: 单选按钮组
 * - date: 日期选择器
 * - daterange: 日期范围选择器
 * - datetime: 日期时间选择器
 * - datetimerange: 日期时间范围选择器
 */
const props = defineProps({
    /**
     * 表单配置数组
     * @example
     * [
     *   {
     *     name: '资源标题',
     *     field: 'resourceTitle',
     *     type: 'input',
     *     required: true,
     *     row: 1,
     *     span: 8,
     *     props: { placeholder: '请输入资源标题', clearable: true },
     *   },
     *   {
     *     name: '更新周期',
     *     field: 'updateFrequency',
     *     type: 'select',
     *     required: true,
     *     row: 1,
     *     span: 8,
     *     ajax: {
     *       url: 'getDictionary',
     *       params: { code: 'update_cycle' },
     *       callback: (res) => res.data.data,
     *     },
     *     props: { placeholder: '请选择', clearable: true },
     *   },
     *   {
     *     name: '创建日期',
     *     field: 'createDate',
     *     type: 'date',
     *     required: false,
     *     row: 2,
     *     span: 8,
     *     props: { placeholder: '请选择日期', format: 'YYYY-MM-DD', valueFormat: 'YYYY-MM-DD' },
     *   },
     *   {
     *     name: '日期范围',
     *     field: 'dateRange',
     *     type: 'daterange',
     *     required: false,
     *     row: 2,
     *     span: 8,
     *     props: { format: 'YYYY-MM-DD', valueFormat: 'YYYY-MM-DD' },
     *   },
     * ]
     */
    formConfig: {
        type: Array,
        default: () => [],
    },
    /**
     * 表单验证规则
     */
    rules: {
        type: Object,
        default: () => ({}),
    },
    /**
     * 标签宽度
     */
    labelWidth: {
        type: String,
        default: '100px',
    },
    /**
     * 栅格间距
     */
    gutter: {
        type: Number,
        default: 20,
    },
    /**
     * 是否只读模式
     */
    readonly: {
        type: Boolean,
        default: false,
    },
    /**
     * 选项数据映射（用于外部传入的选项数据）
     * @example { dataSourceOptions: [...], methodTypeOptions: [...] }
     */
    optionsMap: {
        type: Object,
        default: () => ({}),
    },
    /**
     * 是否开启调试模式（打印表单变更日志）
     */
    debug: {
        type: Boolean,
        default: false,
    },
    /**
     * 通用异步请求函数，用于加载字典/树等异步数据
     * @description
     * 接收 ajax 配置对象，返回 Promise
     * (ajaxConfig) => Promise<any[]>
     */
    fetcher: {
        type: Function,
        default: null,
    },
});

const emit = defineEmits(['change', 'field-change', 'option-change']);

/**
 * @description 使用 defineModel 处理 v-model
 */
const formData = defineModel({
    type: Object,
    default: () => ({}),
});

const formRef = ref(null);

/**
 * 字段选项缓存（用于异步加载的数据）
 */
const fieldOptionsCache = ref({});

/**
 * @description 根据 schema 计算每一行需要展示的字段（按 row 分组并排序）
 */
const visibleFieldsByRow = computed(() => {
    const rowsMap = new Map();

    props.formConfig.forEach(item => {
        const rowIndex = item.row || 1;
        // 检查是否应该显示
        const visible = !item.showWhen || item.showWhen(formData.value);
        if (!visible) return;

        if (!rowsMap.has(rowIndex)) {
            rowsMap.set(rowIndex, []);
        }
        rowsMap.get(rowIndex).push(item);
    });

    const sortedRowKeys = Array.from(rowsMap.keys()).sort((a, b) => a - b);
    return sortedRowKeys.map(key => rowsMap.get(key));
});

/**
 * @description 获取字段的选项列表
 * @param {Object} item schema 配置项
 * @returns {Array} 选项列表
 */
const getFieldOptions = item => {
    // 如果直接提供了 options
    if (item.options && Array.isArray(item.options)) {
        return item.options.map(opt => ({
            label: opt.label || opt.dictValue || opt.name || opt.comment,
            value: opt.value || opt.dictKey || opt.id || opt.name || opt.comment,
        }));
    }

    // 如果配置了 optionsSource，从 optionsMap 中获取
    if (item.optionsSource && props.optionsMap[item.optionsSource]) {
        const list = props.optionsMap[item.optionsSource] || [];
        const labelKey = item.optionLabelKey || 'label';
        const valueKey = item.optionValueKey || 'value';
        return list.map(opt => ({
            label: opt[labelKey] || opt.dictValue || opt.name || opt.comment,
            // value: opt[valueKey] || opt.dictKey || opt.id || opt.name || opt.comment,
            // 有其他问题导致字典报错，先屏蔽
            value: opt[valueKey],
        }));
    }

    // 如果配置了 ajax，从缓存中获取
    if (item.ajax && fieldOptionsCache.value[item.field]) {
        return fieldOptionsCache.value[item.field];
    }

    return [];
};

/**
 * @description 获取树形数据
 * @param {Object} item schema 配置项
 * @returns {Array} 树形数据
 */
const getTreeData = item => {
    // 如果直接提供了 data
    if (item.data && Array.isArray(item.data)) {
        return item.data;
    }

    // 如果配置了 optionsSource，从 optionsMap 中获取
    if (item.optionsSource && props.optionsMap[item.optionsSource]) {
        return props.optionsMap[item.optionsSource] || [];
    }

    // 如果配置了 ajax，从缓存中获取
    if (item.ajax && fieldOptionsCache.value[item.field]) {
        return fieldOptionsCache.value[item.field];
    }

    return [];
};

/**
 * @description 处理字段变化
 * @param {Object} item schema 配置项
 * @param {any} value 字段值
 */
const handleFieldChange = (item, value) => {
    const currentData = formData.value || {};

    // 对于 reactive 对象，直接修改属性以保持响应式
    if (isReactive(currentData)) {
        // 直接修改 reactive 对象的属性，这会自动触发响应式更新
        currentData[item.field] = value;
    } else {
        // 对于普通对象，创建新对象来触发 defineModel 的更新
        formData.value = {
            ...currentData,
            [item.field]: value,
        };
    }

    const nextFormData = formData.value;

    // 触发 onChange 回调
    if (item.onChange && typeof item.onChange === 'function') {
        item.onChange(value, nextFormData);
    }

    // 触发事件
    emit('change', { field: item.field, value, formData: nextFormData });
    emit('field-change', { field: item.field, value, item });
};

/**
 * @description 加载异步数据
 * @param {Object} item schema 配置项
 */
const loadAsyncData = async item => {
    if (!item.ajax) return;

    try {
        if (!props.fetcher || typeof props.fetcher !== 'function') {
            console.warn('Cform: 需要异步加载数据但未提供 fetcher 函数，请通过 props.fetcher 注入通用请求方法');
            return;
        }

        const ajaxConfig = item.ajax;
        const res = await props.fetcher(ajaxConfig);
        const data = (ajaxConfig && typeof ajaxConfig.callback === 'function' ? ajaxConfig.callback(res) : res) || [];

        fieldOptionsCache.value[item.field] = Array.isArray(data) ? data : [];
    } catch (error) {
        console.error(`加载字段 ${item.field} 的异步数据失败:`, error);
    }
};

/**
 * 初始化时加载所有需要异步加载的数据
 */
onMounted(() => {
    props.formConfig.forEach(item => {
        if (item.ajax) {
            loadAsyncData(item);
        }
    });
});

/**
 * @description 监听表单数据变化，按需打印当前表单内容值
 */
watch(
    () => formData.value,
    newVal => {
        if (props.debug) {
            console.log('表单内容已改变，当前表单数据：', JSON.parse(JSON.stringify(newVal)));
        }
    },
    { deep: true, immediate: false }
);

/**
 * @description 根据当前配置自动将 select 类型字段中存储的 label 转换为对应的 value
 * @returns {Object|null} 返回归一化后的表单数据，如果无变更则返回 null
 */
const normalizeSelectValuesByOptions = () => {
    const updatedData = { ...formData.value };
    let hasChanged = false;

    props.formConfig.forEach(item => {
        // 只处理 select 类型的字段
        if (item.type !== 'select') return;

        const fieldValue = formData.value[item.field];
        if (fieldValue === null || fieldValue === undefined || fieldValue === '') return;

        const options = getFieldOptions(item);
        if (!options || options.length === 0) return;

        // 检查当前值是否已经是有效的 value（在 options 的 value 列表中）
        const isValue = options.some(opt => opt.value === fieldValue);
        if (isValue) return;

        // 如果当前值不是有效的 value，尝试匹配 label
        const matchedOption = options.find(opt => {
            // 支持多种 label 匹配方式
            return (
                opt.label === fieldValue ||
                opt.dictValue === fieldValue ||
                opt.name === fieldValue ||
                opt.comment === fieldValue
            );
        });

        if (matchedOption && matchedOption.value !== fieldValue) {
            // 找到匹配的 label，更新为对应的 value
            updatedData[item.field] = matchedOption.value;
            hasChanged = true;
        }
    });

    if (!hasChanged) return null;
    return updatedData;
};

/**
 * @description 监听 optionsMap 变化，自动将 formData 中的 label 转换为 value
 * 当 options 改变时，如果 formData 中存储的是 label（文本），则自动转换为对应的 value
 */
watch(
    () => props.optionsMap,
    () => {
        const normalized = normalizeSelectValuesByOptions();
        // 如果有变化，更新 formData
        if (normalized) {
            if (formData.value && typeof formData.value === 'object' && !Array.isArray(formData.value)) {
                Object.assign(formData.value, normalized);
            } else {
                formData.value = normalized;
            }
        }
    },
    { deep: true, immediate: true }
);

/**
 * @description 监听 formConfig 中直接提供的 options 变化，自动将 formData 中的 label 转换为 value
 */
watch(
    () => props.formConfig,
    () => {
        const normalized = normalizeSelectValuesByOptions();
        // 如果有变化，更新 formData
        if (normalized) {
            if (formData.value && typeof formData.value === 'object' && !Array.isArray(formData.value)) {
                Object.assign(formData.value, normalized);
            } else {
                formData.value = normalized;
            }
        }
    },
    { deep: true, immediate: false }
);

/**
 * 暴露表单验证方法
 */
defineExpose({
    validate: () => formRef.value?.validate(),
    validateField: props => formRef.value?.validateField(props),
    resetFields: () => formRef.value?.resetFields(),
    clearValidate: props => formRef.value?.clearValidate(props),
});
</script>

<style scoped lang="scss">
.full-width-item {
    :deep(.el-form-item__content) {
        width: 100%;
    }
}
</style>
