<template>
    <div class="edit-base-info">
        <Cform
            ref="formRef"
            :form-config="formConfig"
            :model-value="form"
            :rules="rules"
            :label-width="labelWidth"
            :readonly="readonly"
            :options-map="optionsMap"
            class="edit-form"
            @update:model-value="handleFormChange"
        >
            <template #extra>
                <!-- 操作按钮区域 -->
                <div class="form-footer" v-if="showActions">
                    <el-button @click="handleCancel" class="btn-cancel">取消</el-button>
                    <el-button type="primary" @click="handleSubmit" class="btn-confirm">确定</el-button>
                </div>
            </template>
        </Cform>
    </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue';
import { ElMessage } from 'element-plus';
import { useDebounceFn } from '@vueuse/core';
import { getDictionary } from '@/api/system/dict';
import { selectClassification } from '@/api/chat/dialogue/data-catalog-util-api';
import { getDeptTree } from '@/api/system/dept';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';
import { form } from '@/components/chat/dialogue/components/DataCatalog/righStore';
import Cform from '@/components/chat/dialogue/common/Cform/index.vue';
import { nameCheck } from '@/api/chat/dialogue/data-catalog-util-api';
// 定义组件名称
defineOptions({
    name: 'EditBaseInfo',
});

// 获取右侧面板控制函数
const { hideRightPanel } = useRightPanelStore();

/**
 * 组件事件定义
 * @description 定义组件对外暴露的事件
 */
const emit = defineEmits(['handleHide', 'confirm']);

/**
 * 组件属性定义
 * @description 定义组件接收的props
 */
const props = defineProps({
    /** 表单数据对象 */
    formValue: {
        type: Object,
        default: () => ({}),
    },
    /** 是否显示操作按钮 */
    showActions: {
        type: Boolean,
        default: true,
    },
    /** 是否为只读模式 */
    readonly: {
        type: Boolean,
        default: false,
    },
});
/**
 * 初始化字典数据
 * @description 并行获取所有字典数据，提高加载性能
 */
const initDictionaryData = async () => {
    try {
        // 并行获取所有字典数据
        const [
            update_cycle,
            resTypeRes,
            baseCategoryRes,
            subjectTypeRes,
            deptRes,
            open_type,
            share_type,
            share_way,
            share_scope,
        ] = await Promise.all([
            getDictionary({ code: 'update_cycle' }),
            getDictionary({ code: 'res_type' }),
            selectClassification({ type: '4' }),
            selectClassification({ type: '1' }),
            getDeptTree(),
            getDictionary({ code: 'open_type' }),
            getDictionary({ code: 'share_type' }),
            getDictionary({ code: 'share_way' }),
            getDictionary({ code: 'share_scope' }),
        ]);

        // 处理基础分类数据
        const baseCategoryData = baseCategoryRes.data.data;
        baseCategoryData.forEach(item => {
            item.label = item.title;
            item.value = item.title;
        });

        // 批量设置字典数据
        Object.assign(dictData, {
            updateCycle: formatDictData(update_cycle.data.data),
            resType: formatDictData(resTypeRes.data.data),
            baseCategory: formatTreeData(baseCategoryData),
            subjectType: formatTreeDataNumber(subjectTypeRes.data.data),
            deptId: formatTreeData(deptRes.data.data),
            openType: formatDictData(open_type.data.data),
            shareType: formatDictData(share_type.data.data),
            shareWay: formatDictData(share_way.data.data),
            shareScope: formatDictData(share_scope.data.data),
        });
    } catch (error) {
        ElMessage.error(error);
    }
};

/**
 * 初始化表单数据
 * @description 根据传入的props初始化表单数据
 */
const initFormData = () => {
    const formFields = [
        'name',
        'shareBasis',
        'updateCycle',
        'resType',
        'baseType',
        'subjectType',
        'deptId',
        'shareType',
        'shareCondition',
        'shareWay',
        'shareScope',
        'shareBase',
        'openType',
        'shareReason',
    ];

    formFields.forEach(field => {
        if (props.formValue[field] !== undefined) {
            form[field] = props.formValue[field];
        }
    });
    form.subjectType = form.subjectType + '';
    console.log(form, 'fmrio====================');
};

/**
 * 处理表单数据变化
 * @description 当表单数据变化时更新 form 对象
 */
const handleFormChange = newFormData => {
    Object.assign(form, newFormData);
};
onMounted(async () => {
    // 组件挂载时立即开始加载字典数据
    await initDictionaryData();
    // 初始化表单数据
    if (props.formValue && Object.keys(props.formValue).length > 0) {
        initFormData();
    }
});
/**
 * 监听props变化，自动更新表单数据
 * 注意：移除 deep: true 避免在 formValue 内部属性变化时重新初始化
 * 这样可以避免当用户修改基本信息后，切换目录分类导致数据被重置的问题
 */
watch(
    () => props.formValue,
    async (newValue, oldValue) => {
        // 如果字典数据还没加载，先加载
        if (dictData.updateCycle.length === 0) {
            await initDictionaryData();
        }
        // 只有当 formValue 引用真正改变时才重新初始化
        // 避免因为 catalogType 等字段变化而触发重新初始化
        if (newValue && Object.keys(newValue).length > 0 && newValue !== oldValue) {
            initFormData();
        }
    },
    { immediate: true }
);

/**
 * 格式化树形数据结构
 * @description 将树形数据转换为el-tree-select组件需要的格式
 * @param {Array} data - 原始树形数据
 * @returns {Array} 格式化后的树形数据
 */
const formatTreeData = data => {
    if (!Array.isArray(data)) return [];

    return data.map(item => ({
        ...item,
        label: item.title,
        value: item.id,
        children: item.children ? formatTreeData(item.children) : undefined,
    }));
};

/**
 * 格式化树形数据结构（数值类型）
 * @description 将树形数据转换为el-tree-select组件需要的格式，value为数值类型
 * @param {Array} data - 原始树形数据
 * @returns {Array} 格式化后的树形数据
 */
const formatTreeDataNumber = data => {
    if (!Array.isArray(data)) return [];

    return data.map(item => ({
        ...item,
        label: item.title,
        value: item.id,
        children: item.children ? formatTreeDataNumber(item.children) : undefined,
    }));
};

/**
 * 格式化字典数据
 * @description 将字典数据的dictKey转换为数值类型
 * @param {Array} data - 原始字典数据
 * @returns {Array} 格式化后的字典数据
 */
const formatDictData = data => {
    if (!Array.isArray(data)) return [];

    return data.map(item => ({
        ...item,
        dictKey: Number(item.dictKey),
    }));
};

/**
 * 字典数据存储
 * @description 存储所有下拉选项和树形选择器的数据
 */
const dictData = reactive({
    updateCycle: [], // 更新周期
    // resType: [], // 属性分类
    // baseCategory: [], // 基础分类
    subjectType: [], // 主题分类
    deptId: [], // 部门
    openType: [], // 开放类型
    shareType: [], // 共享类型
    shareWay: [], // 共享方式
    shareScope: [], // 共享范围
});

/**
 * 选项数据映射
 * @description 将字典数据转换为 Cform 需要的 optionsMap 格式
 */
const optionsMap = computed(() => ({
    updateCycle: dictData.updateCycle.map(item => ({
        label: item.dictValue,
        value: item.dictKey,
    })),
    resType: dictData.resType.map(item => ({
        label: item.dictValue,
        value: item.dictKey,
    })),
    baseCategory: dictData.baseCategory,
    subjectType: dictData.subjectType,
    deptId: dictData.deptId,
    openType: dictData.openType.map(item => ({
        label: item.dictValue,
        value: item.dictKey,
    })),
    shareType: dictData.shareType.map(item => ({
        label: item.dictValue,
        value: item.dictKey,
    })),
    shareWay: dictData.shareWay.map(item => ({
        label: item.dictValue,
        value: item.dictKey,
    })),
    shareScope: dictData.shareScope.map(item => ({
        label: item.dictValue,
        value: item.dictKey,
    })),
}));

/**
 * 表单配置
 * @description 定义表单字段配置
 */
const formConfig = computed(() => [
    {
        name: '资源标题',
        field: 'name',
        type: 'input',
        required: true,
        row: 1,
        span: 24,
        props: { placeholder: '请输入资源标题' },
    },
    {
        name: '更新周期',
        field: 'updateCycle',
        type: 'radio',
        required: true,
        row: 2,
        span: 24,
        optionsSource: 'updateCycle',
        props: { class: 'update-date-item' },
    },
    // {
    //     name: '属性分类',
    //     field: 'resType',
    //     type: 'radio',
    //     required: true,
    //     row: 3,
    //     span: 24,
    //     optionsSource: 'resType',
    //     props: { class: 'attribute-type-item' },
    // },
    // {
    //     name: '基础分类',
    //     field: 'baseType',
    //     type: 'tree',
    //     required: false,
    //     row: 4,
    //     span: 12,
    //     optionsSource: 'baseCategory',
    // },
    {
        name: '主题分类',
        field: 'subjectType',
        type: 'tree',
        required: false,
        row: 4,
        span: 12,
        optionsSource: 'subjectType',
    },
    {
        name: '部门',
        field: 'deptId',
        type: 'tree',
        required: true,
        row: 5,
        span: 12,
        optionsSource: 'deptId',
    },
    {
        name: '共享类型',
        field: 'shareType',
        type: 'select',
        required: true,
        row: 5,
        span: 12,
        optionsSource: 'shareType',
        props: { placeholder: '请选择共享类型' },
    },
    {
        name: '共享条件',
        field: 'shareCondition',
        type: 'input',
        required: false,
        row: 6,
        span: 24,
        props: { placeholder: '请输入共享条件' },
        showWhen: formData => formData.shareType === 1,
    },
    {
        name: '共享方式',
        field: 'shareWay',
        type: 'select',
        required: false,
        row: 7,
        span: 12,
        optionsSource: 'shareWay',
        props: { placeholder: '请选择共享方式' },
        showWhen: formData => formData.shareType !== 3,
    },
    {
        name: '共享范围',
        field: 'shareScope',
        type: 'select',
        required: false,
        row: 7,
        span: 12,
        optionsSource: 'shareScope',
        props: { placeholder: '请选择共享范围' },
        showWhen: formData => formData.shareType !== 3,
    },
    {
        name: '不共享理由',
        field: 'shareReason',
        type: 'input',
        required: false,
        row: 8,
        span: 12,
        props: { placeholder: '请输入不共享理由' },
        showWhen: formData => formData.shareType === 3,
    },
    {
        name: '共享依据',
        field: 'shareBasis',
        type: 'input',
        required: false,
        row: 8,
        span: 12,
        props: { placeholder: '请输入共享依据' },
        showWhen: formData => formData.shareType === 1,
    },
    {
        name: '开放类型',
        field: 'openType',
        type: 'select',
        required: true,
        row: 8,
        span: 12,
        optionsSource: 'openType',
        props: { placeholder: '请选择标签' },
    },
]);

/**
 * 标签宽度
 */
const labelWidth = '100px';

/**
 * 表单引用
 * @description Cform 组件的引用
 */
const formRef = ref(null);

/**
 * 名称校验缓存
 * @description 缓存已校验的名称结果，避免重复校验
 */
const nameCheckCache = new Map();

/**
 * 当前正在校验的名称
 * @description 用于防止重复请求
 */
const checkingName = ref('');

/**
 * 执行名称校验
 * @description 调用 API 检查名称是否已存在
 * @param {string} name - 要校验的名称
 * @returns {Promise<boolean>} 返回校验结果，true 表示名称可用，false 表示名称已存在
 */
const doNameCheck = async name => {
    const trimmedName = name.trim();
    if (!trimmedName) {
        return true;
    }

    // 如果正在校验相同的名称，直接返回
    if (checkingName.value === trimmedName) {
        return true;
    }

    // 检查缓存
    if (nameCheckCache.has(trimmedName)) {
        return nameCheckCache.get(trimmedName);
    }

    try {
        checkingName.value = trimmedName;
        const result = await nameCheck({
            catalogName: trimmedName,
        });
        const isValid = result.success !== false; // success 为 false 表示名称已存在
        nameCheckCache.set(trimmedName, isValid);
        return isValid;
    } catch (error) {
        console.error('名称校验失败:', error);
        // 校验失败时，不清除缓存，允许用户继续操作
        return true;
    } finally {
        checkingName.value = '';
    }
};

/**
 * 防抖的名称校验函数
 * @description 使用防抖优化，避免频繁调用 API
 */
const debouncedNameCheck = useDebounceFn(async (rule, value, callback) => {
    if (!value || value.trim() === '') {
        callback();
        return;
    }

    const isValid = await doNameCheck(value);
    if (!isValid) {
        callback(new Error('资源名称已存在,请重新输入'));
    } else {
        callback();
    }
}, 500);

/**
 * 表单验证规则
 * @description 定义表单字段的验证规则
 */
const rules = reactive({
    name: [
        { required: true, message: '请输入资源标题', trigger: ['blur', 'change'] },
        {
            validator: debouncedNameCheck,
            trigger: ['blur'], // 只在失焦时触发，避免输入过程中频繁调用
        },
    ],
    updateCycle: [{ required: true, message: '请选择更新周期', trigger: ['change', 'blur'] }],
    // resType: [{ required: true, message: '请选择属性分类', trigger: ['change', 'blur'] }],
    deptId: [{ required: true, message: '请选择部门', trigger: ['change', 'blur'] }],
    shareType: [{ required: true, message: '请选择共享类型', trigger: ['change', 'blur'] }],
    openType: [{ required: true, message: '请选择开放类型', trigger: ['change', 'blur'] }],
    shareCondition: [
        {
            validator: (rule, value, callback) => {
                if (form.shareType === 1) {
                    if (!value || value.trim() === '') {
                        // callback(new Error('请输入共享条件'));
                    } else {
                        callback();
                    }
                } else {
                    callback();
                }
            },
            trigger: ['blur', 'change'],
        },
    ],
});

/**
 * 提交表单
 * @description 验证表单并提交数据
 */
const handleSubmit = async () => {
    if (!formRef.value) return;

    try {
        // 先验证所有字段
        await formRef.value.validate();

        // 触发确认事件，传递表单数据
        emit('confirm', form);
        hideRightPanel();
        ElMessage({
            message: '提交成功',
            type: 'success',
        });
    } catch (error) {
        console.error('表单验证失败:', error);
        // Element Plus 的 validate 方法在验证失败时会抛出错误
        // 错误对象中包含验证失败的字段信息
        if (error && error.fields) {
            const invalidMessages = Object.values(error.fields)
                .flat()
                .map(item => item.message)
                .filter((msg, index, arr) => arr.indexOf(msg) === index); // 去重

            if (invalidMessages.length > 0) {
                ElMessage.warning(`请完善以下必填项：${invalidMessages.join('、')}`);
            } else {
                ElMessage.error('请检查表单填写是否正确');
            }
        } else {
            ElMessage.error('请检查表单填写是否正确');
        }
    }
};

/**
 * 取消操作
 * @description 重置表单并关闭右侧面板
 */
const handleCancel = () => {
    formRef.value?.resetFields();
    hideRightPanel();
};
</script>

<style lang="scss" scoped>
@use '@/styles/chat/dialogue/colors' as *;

.edit-base-info {
    padding: 20px 10px;
    font-size: 14px;
    font-family: Source Han Sans CN;
}

.edit-form {
    width: 100%;
}

/* 资源标题输入框背景颜色 */
:deep(.el-input__wrapper) {
    background: $form-input-bg;
    border-radius: 6px;
    border: 1px solid $form-input-border;
}

/* 单选按钮样式 */
:deep(.el-radio) {
    margin-right: 10px;
    margin-bottom: 5px;
}

/* 强制单选按钮组在小屏幕上换行 */
.update-date-item :deep(.el-radio-group),
.attribute-type-item :deep(.el-radio-group) {
    display: flex;
    flex-wrap: wrap;
}

/* 下拉选择框背景颜色 */
:deep(.el-select .el-input__wrapper) {
    background: $form-input-bg;
}

/* 表单项间距 */
:deep(.el-form-item) {
    margin-bottom: 20px;

    .el-form-item__label {
        color: #606266;
        font-size: 14px;
        text-align: right;
        margin-right: 8px;
        padding: 0;
        white-space: nowrap; /* 防止标签换行 */

        &::before {
            color: #f56c6c;
            margin-right: 4px;
        }
    }

    .el-form-item__content {
        width: 100%;
    }
}

/* 表单项标签颜色 */
:deep(.el-form-item__label) {
    color: $form-label-color;
}

/* 按钮区域样式 */
.form-footer {
    display: flex;
    justify-content: center;
    margin-top: 30px;
    padding-bottom: 10px;
}

/* 取消按钮 */
.btn-cancel {
    border: 1px solid $border-base;
    background-color: $button-cancel-bg;
    margin-right: 15px;
    min-width: 80px;
}

/* 确定按钮 */
.btn-confirm {
    min-width: 80px;
    background-color: $primary-color;
}
</style>
