<template>
    <mlPzTool
        :title="title"
        :defaultFieldsConfig="defaultFieldsConfig"
        :resourceInfo="defaultResourceInfo"
        :data="editData"
        :other="other"
        @edit="handleEditConfig"
        @confirm="handleConfirm"
    />
</template>

<script setup name="dialogueInfoPzTool">
import { reactive } from 'vue';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';

import { useDialogueHandler } from '@/components/chat/dialogue/hooks/useDialogueHandler';
import mlPzTool from '@/components/chat/dialogue/common/mlPzTool.vue';

// 获取右侧面板控制函数
const { setRightPanel } = useRightPanelStore();
// 获取对话处理函数
const { resendWs } = useDialogueHandler();

const props = defineProps({
    resourceData: {
        type: Object,
        default: () => ({}),
    },
    /**
     * 组件标题
     */
    title: {
        type: String,
        default: '目录基本信息配置工具',
    },

    data: {
        type: Object,
        default: () => ({}),
    },
});

// 默认资源字段配置
const defaultFieldsConfig = [
    { key: 'title', label: '资源标题', required: true, isShow: true },
    { key: 'updateDate', label: '更新日期', required: true, isShow: true },
    // { key: 'attributeType', label: '属性分类', required: true, isShow: true },
    // { key: 'baseType', label: '基础分类', required: false, isShow: true },
    { key: 'themeType', label: '主题分类', required: false, isShow: true },
    { key: 'department', label: '部门', required: true, isShow: true },
    { key: 'shareType', label: '共享类型', required: true, isShow: true },
    {
        key: 'shareCondition',
        label: '共享条件',
        required: false,
        isShow: props.data?.result.entity.shareType === 1,
    },
    { key: 'shareMethod', label: '共享方式', required: false, isShow: props.data?.result.entity.shareType !== 3 },
    { key: 'shareRange', label: '共享范围', required: false, isShow: props.data?.result.entity.shareType !== 3 },
    { key: 'shareReason', label: '不共享理由', required: false, isShow: props.data?.result.entity.shareType === 3 },
    { key: 'shareBasis', label: '共享依据', required: false, isShow: props.data?.result.entity.shareType === 1 },
    { key: 'openType', label: '开放类型', required: true, isShow: true },
];
// 默认资源数据
const defaultResourceInfo = {
    title: '',
    updateDate: '',
    attributeType: '',
    baseType: '',
    themeType: '',
    department: '',
    shareType: '',
    shareCondition: '',
    shareMethod: '',
    shareRange: '',
    shareBasis: '',
    openType: '',
};
const handleEditConfig = data => {
    handleEdit(data);
};
let editData = reactive({ ...props.data });
let other = 'info';

const handleEdit = () => {
    setRightPanel(
        'editBaseInfo',
        {
            formValue: props.data.result.entity,
        },
        {
            // 自定义事件处理函数
            confirm: formData => {
                if (formData.shareType == 1) {
                    defaultFieldsConfig.find(item => item.key === 'shareCondition').isShow = true;
                    defaultFieldsConfig.find(item => item.key === 'shareBasis').isShow = true;
                } else {
                    defaultFieldsConfig.find(item => item.key === 'shareCondition').isShow = false;
                    defaultFieldsConfig.find(item => item.key === 'shareBasis').isShow = false;
                }
                if (formData.shareType == 3) {
                    defaultFieldsConfig.find(item => item.key === 'shareMethod').isShow = false;
                    defaultFieldsConfig.find(item => item.key === 'shareRange').isShow = false;
                } else {
                    defaultFieldsConfig.find(item => item.key === 'shareMethod').isShow = true;
                    defaultFieldsConfig.find(item => item.key === 'shareRange').isShow = true;
                }
                // 更新资源配置
                Object.assign(editData.result.entity, formData);
                // 可以在这里执行其他操作，如调用API保存数据等
            },
            cancel: () => {},
        }
    );
};

/**
 * 默认的确认事件处理函数
 */
const handleConfirm = async formData => {
    console.log('🚀 ~ handleConfirm ~ item:', formData);
    // 添加用户确认信息
    const userMessage = `确认目录基本信息`;
    const params = {
        preMessageId: props.data?.messageId,
    };

    try {
        await resendWs({
            message: userMessage,
            actionCode: 'catalogInfoCheckAction',
            entity: { ...props.data.result.entity },
            params: params,
            onSuccess: () => {},
            onError: error => {},
        });
    } catch (error) {
        console.error('🚀 ~ handleConfirm ~ 执行失败:', error);
    }
};
</script>

<style lang="scss" scoped></style>
