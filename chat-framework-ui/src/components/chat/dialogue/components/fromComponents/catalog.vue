<script setup>
defineOptions({
    name: 'catalog',
});

/**
 * 结构化数据目录表单组件
 * 用于配置结构化数据的资源目录信息
 */
import { onMounted, reactive, ref, useTemplateRef, watch, nextTick, computed } from 'vue';
import { getDictionary } from '@/api/system/dict';
import { selectClassification } from '@/api/chat/dialogue/data-catalog-util-api';
import { getDeptTree } from '@/api/system/dept';
import { isDisabled, form as formStore, senderValue, showHeaderFlog } from '@/components/chat/dialogue/store/input.js';
import { useDialogInput } from '@/components/chat/dialogue/hooks/useDialogInput.js';
import Cform from '@/components/chat/dialogue/common/Cform/index.vue';

const loading = ref(true); // 新增loading状态
const formRef = useTemplateRef('formRef');
const { buildPromptMessage } = useDialogInput();
/**
 * @description 初始化加载字典及分类等数据，并发逻辑
 */
onMounted(async () => {
    senderValue.value = buildPromptMessage();

    loading.value = true;
    try {
        const requestMap = [
            { req: getDictionary({ code: 'update_cycle' }), key: 'updateFrequency' },
            { req: getDictionary({ code: 'res_type' }), key: 'resourceCategory' },
            { req: selectClassification({ type: '4' }), key: 'baseCategory', isTree: true },
            { req: selectClassification({ type: '1' }), key: 'topicCategory', isTree: true },
            { req: getDeptTree(), key: 'department', isTree: true },
            { req: getDictionary({ code: 'open_type' }), key: 'openType' },
            { req: getDictionary({ code: 'share_type' }), key: 'shareType' },
            { req: getDictionary({ code: 'share_way' }), key: 'shareMethod' },
            { req: getDictionary({ code: 'share_scope' }), key: 'shareScope' },
        ];
        const results = await Promise.allSettled(requestMap.map(item => item.req));
        results.forEach((result, idx) => {
            if (result.status === 'fulfilled') {
                const key = requestMap[idx].key;
                const isTree = requestMap[idx].isTree;
                const data = result.value?.data?.data || [];
                dictData[key] = isTree ? formatTreeData(data) : data;
            }
        });

        // 检查是否有请求失败，提示用户
        if (results.some(r => r.status === 'rejected')) {
            // console.error();
        }
    } catch (e) {
    } finally {
        loading.value = false;
    }
    await nextTick();
    handleSubmit();
});
onUnmounted(() => {
    isDisabled.value = false;
});
/**
 * 遍历格式化树形结构内容，且保持树形结构
 */
function formatTreeData(data) {
    data.forEach(item => {
        item.label = item.title;
        item.value = item.title;
        if (item.children) {
            formatTreeData(item.children);
        }
    });
    return data;
}

const dictData = reactive({
    updateFrequency: [],
    resourceCategory: [],
    baseCategory: [],
    topicCategory: [],
    department: [],
    openType: [],
    shareType: [],
    shareMethod: [],
    shareScope: [],
});
/**
 * 表单属性
 */
const props = defineProps({
    /**
     * 表单数据对象
     */
    form: {
        type: Object,
        required: true,
    },
});

/**
 * 组件事件
 */
const emit = defineEmits(['getFormData']);

/**
 * 表单数据的本地副本
 * @type {<Object>}
 */
const formData = ref({ ...props.form });

/**
 * @description 表单配置
 */
const formConfig = computed(() => [
    // 第一行
    {
        name: '资源标题',
        field: 'resourceTitle',
        type: 'input',
        required: true,
        row: 1,
        span: 8,
        props: { placeholder: '请输入资源标题', clearable: true },
    },
    {
        name: '更新周期',
        field: 'updateFrequency',
        type: 'select',
        required: true,
        row: 1,
        span: 8,
        optionsSource: 'updateFrequency',
        optionLabelKey: 'dictValue',
        optionValueKey: 'dictValue',
        props: { placeholder: '请选择', clearable: true, style: 'width: 100%' },
    },
    // {
    //     name: '属性分类',
    //     field: 'resourceCategory',
    //     type: 'select',
    //     required: true,
    //     row: 1,
    //     span: 8,
    //     optionsSource: 'resourceCategory',
    //     optionLabelKey: 'dictValue',
    //     optionValueKey: 'dictValue',
    //     props: { placeholder: '请选择', clearable: true },
    // },
    // // 第二行
    // {
    //     name: '基础分类',
    //     field: 'baseCategory',
    //     type: 'tree',
    //     required: false,
    //     row: 2,
    //     span: 8,
    //     optionsSource: 'baseCategory',
    //     props: { clearable: true },
    // },
    {
        name: '主题分类',
        field: 'topicCategory',
        type: 'tree',
        required: false,
        row: 1,
        span: 8,
        optionsSource: 'topicCategory',
        props: { clearable: true },
    },
    {
        name: '部门',
        field: 'department',
        type: 'tree',
        required: true,
        row: 2,
        span: 8,
        optionsSource: 'department',
        props: { clearable: true },
    },
    // 第三行
    {
        name: '开放类型',
        field: 'openType',
        type: 'select',
        required: true,
        row: 2,
        span: 8,
        optionsSource: 'openType',
        optionLabelKey: 'dictValue',
        optionValueKey: 'dictValue',
        props: { placeholder: '请选择', clearable: true, style: 'width: 100%' },
    },
    {
        name: '共享类型',
        field: 'shareType',
        type: 'select',
        required: true,
        row: 3,
        span: 8,
        optionsSource: 'shareType',
        optionLabelKey: 'dictValue',
        optionValueKey: 'dictValue',
        props: { placeholder: '请选择', clearable: true, style: 'width: 100%' },
        onChange: handleShareTypeChange,
    },
    {
        name: '不共享理由',
        field: 'shareReason',
        type: 'input',
        required: false,
        row: 3,
        span: 8,
        showWhen: data => data.shareType === '不共享',
        props: { placeholder: '请输入不共享理由', clearable: true },
    },
    {
        name: '共享条件',
        field: 'shareCondition',
        type: 'input',
        required: true,
        row: 3,
        span: 8,
        showWhen: data => data.shareType === '有条件共享',
        props: { placeholder: '请输入共享条件', clearable: true },
    },
    {
        name: '共享依据',
        field: 'shareBasis',
        type: 'input',
        required: true,
        row: 3,
        span: 8,
        showWhen: data => data.shareType === '有条件共享',
        props: { placeholder: '请输入共享依据', clearable: true },
    },
    {
        name: '共享方式',
        field: 'shareMethod',
        type: 'select',
        required: false,
        row: 3,
        span: 8,
        showWhen: data => data.shareType !== '不共享',
        optionsSource: 'shareMethod',
        optionLabelKey: 'dictValue',
        optionValueKey: 'dictValue',
        props: { placeholder: '请选择', clearable: true, style: 'width: 100%' },
    },
    {
        name: '共享范围',
        field: 'shareScope',
        type: 'select',
        required: false,
        row: 3,
        span: 8,
        showWhen: data => data.shareType !== '不共享',
        optionsSource: 'shareScope',
        optionLabelKey: 'dictValue',
        optionValueKey: 'dictValue',
        props: { placeholder: '请选择', clearable: true, style: 'width: 100%' },
    },
]);

/**
 * @description 处理共享类型变化
 */
const handleShareTypeChange = (value, formData) => {
    if (value === '不共享') {
        formData.shareMethod = '';
        formData.shareScope = '';
        formData.shareBasis = '';
        nextTick(() => {
            formRef.value?.clearValidate(['shareCondition', 'shareBasis']);
        });
    } else if (value === '无条件共享') {
        formData.shareCondition = '';
        formData.shareBasis = '';
        nextTick(() => {
            formRef.value?.clearValidate(['shareCondition', 'shareBasis', 'shareReason']);
        });
    } else if (value !== '有条件共享') {
        formData.shareCondition = '';
        formData.shareBasis = '';
        nextTick(() => {
            formRef.value?.clearValidate(['shareCondition', 'shareBasis', 'shareReason']);
        });
    }
    getFormData();
};

/**
 * 表单验证规则
 */
const formRules = reactive({
    resourceTitle: [
        { required: true, message: '请输入资源标题', trigger: 'blur' },
        { min: 1, max: 100, message: '资源标题长度在1到100个字符', trigger: 'blur' },
    ],
    updateFrequency: [{ required: true, message: '请选择更新周期', trigger: 'change' }],
    topicCategory: [{ required: false, message: '请选择主题分类', trigger: 'change' }],
    department: [{ required: true, message: '请选择部门', trigger: 'change' }],
    openType: [{ required: true, message: '请选择开放类型', trigger: 'change' }],
    shareType: [{ required: true, message: '请选择共享类型', trigger: 'change' }],
    shareCondition: [
        {
            validator: (rule, value, callback) => {
                if (formData.value.shareType === '有条件共享') {
                    if (!value || value.trim() === '') {
                        callback(new Error('请输入共享条件'));
                    } else if (value.length > 200) {
                        callback(new Error('共享条件不能超过200个字符'));
                    } else {
                        callback();
                    }
                } else {
                    callback();
                }
            },
            trigger: 'blur',
        },
    ],
    shareBasis: [
        {
            validator: (rule, value, callback) => {
                if (formData.value.shareType === '有条件共享') {
                    if (!value || value.trim() === '') {
                        callback(new Error('请输入共享依据'));
                    } else if (value.length > 200) {
                        callback(new Error('共享依据不能超过200个字符'));
                    } else {
                        callback();
                    }
                } else {
                    callback();
                }
            },
            trigger: 'blur',
        },
    ],
    // shareReason: [
    //     {
    //         validator: (rule, value, callback) => {
    //             if (formData.value.shareType === '不共享') {
    //                 if (!value || value.trim() === '') {
    //                 } else if (value.length > 200) {
    //                     callback(new Error('不共享理由不能超过200个字符'));
    //                 } else {
    //                     callback();
    //                 }
    //             } else {
    //                 callback();
    //             }
    //         },
    //         trigger: 'blur',
    //     },
    // ],
});

/**
 * @description 处理表单变化
 */
const handleFormChange = () => {
    getFormData();
    handleSubmit();
};

/**
 * 监听表单数据变化，向父组件传递更新后的数据
 */
watch(
    formData,
    () => {
        handleFormChange();
    },
    { deep: true }
);

/**
 * 提交表单
 */
async function handleSubmit() {
    try {
        await formRef.value.validate();
        // ElMessage.success('表单提交成功');
        // 添加提交逻辑
        isDisabled.value = false;
    } catch (error) {
        // ElMessage.error('请检查表单填写是否缺少必填项');
        isDisabled.value = true;
    }
}

/**
 * @description 处理树形选择器的值，确保返回字符串
 * @param {any} value - 树形选择器的值（可能是字符串、数组或对象）
 * @returns {string} 处理后的字符串值
 */
const normalizeTreeValue = value => {
    // 处理 null、undefined 或空字符串
    if (value === null || value === undefined || value === '') {
        return '';
    }
    // 如果是数组，取第一个值
    if (Array.isArray(value)) {
        return value.length > 0 ? String(value[0]) : '';
    }
    // 如果是对象，尝试获取 value 或 label 属性
    if (typeof value === 'object') {
        return value.value || value.label || value.title || String(value);
    }
    // 其他情况直接转换为字符串
    return String(value);
};

/**
 * 向父组件发送表单数据
 */
const getFormData = () => {
    // 处理树形选择器的值（主题分类和部门可能是树形选择）
    const topicCategoryValue = normalizeTreeValue(formData.value.topicCategory);
    const departmentValue = normalizeTreeValue(formData.value.department);
    const baseCategoryValue = normalizeTreeValue(formData.value.baseCategory);

    // 确保所有字段都有默认值，避免undefined
    const data = {
        resourceTitle: formData.value.resourceTitle || '',
        updateFrequency: formData.value.updateFrequency || '',
        resourceCategory: formData.value.resourceCategory || '',
        baseCategory: baseCategoryValue,
        topicCategory: topicCategoryValue,
        department: departmentValue,
        openType: formData.value.openType || '',
        shareType: formData.value.shareType || '',
        shareCondition: formData.value.shareCondition || '',
        shareReason: formData.value.shareReason || '',
        shareBasis: formData.value.shareBasis || '',
        shareMethod: formData.value.shareMethod || '',
        shareScope: formData.value.shareScope || '',
    };

    // 批量更新 form store - 使用 Object.assign 避免重复赋值
    Object.assign(formStore, data);

    // 更新提示词 - 使用 nextTick 确保响应式更新完成后再生成提示词
    if (showHeaderFlog.value) {
        nextTick(() => {
            const promptMessage = buildPromptMessage();
            senderValue.value = promptMessage;
        });
    }

    // 立即触发事件，通知父组件更新
    emit('getFormData', data);

    return data;
};
</script>
<template>
    <el-skeleton :loading="loading" animated>
        <template #template>
            <el-skeleton :rows="9" animated />
        </template>
        <template #default>
            <div class="my_form_edit">
                <Cform
                    ref="formRef"
                    v-model="formData"
                    :form-config="formConfig"
                    :rules="formRules"
                    :options-map="dictData"
                    label-width="100px"
                    @change="handleFormChange"
                />
            </div>
        </template>
    </el-skeleton>
</template>

<style>
.my_form_edit {
    margin-top: 10px;
    border-top: 1px solid #eaeaea;
}
</style>
