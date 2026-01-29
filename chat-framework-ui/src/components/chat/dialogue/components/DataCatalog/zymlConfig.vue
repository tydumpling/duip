<template>
    <mlPzTool
        :title="title"
        :defaultFieldsConfig="defaultFieldsConfig"
        :resourceInfo="resourceConfig"
        :other="other"
        @edit="handleEdit"
        @confirm="handleConfirm"
        @detailConfig="handleDetail"
    />
</template>

<script setup name="zymlConfig">
import { onMounted, ref } from 'vue';

import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';
import mlPzTool from '@/components/chat/dialogue/common/mlPzTool.vue';
import { useDialogueHandler } from '@/components/chat/dialogue/hooks/useDialogueHandler';

const { setRightPanel } = useRightPanelStore();
const { resendWs } = useDialogueHandler();
const resourceConfig = ref({}); // 资源配置数据，与图片匹配

const props = defineProps({
    /**
     * 组件标题
     */
    title: {
        type: String,
        default: '资源类别配置工具',
    },
    /**
     * 资源数据
     */
    resourceData: {
        type: Object,
        default: () => ({}),
    },
    data: {
        type: Object,
        default: () => ({}),
    },
});

// 默认字段配置，根据图片所示内容
const defaultFieldsConfig = ref([
    { key: 'category', label: '目录分类', required: true, isShow: true },
    // { key: 'system', label: '应用系统', required: true, isShow: true },
    { key: 'db', label: '来源数据库', required: true, isShow: true },
    // { key: 'schema', label: '模式名称', required: false, isShow: true },
    { key: 'table', label: '表名', required: true, isShow: true },
    // { key: 'range', label: '数据范围', required: true, isShow: true },
    { key: 'level', label: '数据分级', required: true, isShow: true },
    // { key: 'dateRange', label: '时间范围', required: true, isShow: true },
]);
let other = 'source';

const handleDetail = () => {
    setRightPanel(
        'updataConfig',
        {
            formData: resourceConfig.value,
            title: '详细配置信息',
        },
        {
            // 自定义事件处理函数
            confirm: formData => {
                let mapping = {
                    getWay: formData.dsjcqfs,
                    updateFiled: formData.ywgxsjzd,
                    incrementFiled: formData.zlcqzd,
                    isMain: formData.sfwzsj,
                    isThisSystem: formData.sfbxtcssj,
                    isOtherSub: formData.sfwbdysj,
                    subSystem: formData.dylyxt,
                    subDept: formData.dylydy,
                    subTable: formData.dylybmc,
                };
                // 更新资源配置
                resourceConfig.value = {
                    ...mapping,
                    ...resourceConfig.value,
                };
            },
            cancel: () => {
                console.log('用户取消了编辑');
            },
        }
    );
};

/**
 * 编辑采集任务
 */
const handleEdit = () => {
    setRightPanel(
        'editCategory',
        {
            data: resourceConfig.value,
            title: '编辑目录资源信息',
            config: {
                title: '编辑目录资源信息',
                successMessage: '目录资源信息更新成功',
            },
        },
        {
            // 自定义事件处理函数
            confirm: formData => {
                console.log('formData', formData);
                let mapping = {
                    catalogType: formData.catalogType,
                    // sourceSystemId: formData.appSystem,
                    sourceDatabaseId: formData.sourceDatabaseId,
                    sourceFileServerId: formData.sourceFileServerId,
                    serviceId: formData.serviceId,
                    sourceFolderPath: formData.sourceFolderPath,
                    sourceSchema: formData.sourceSchema,
                    sourceTableName: formData.sourceTableName,
                    // dataRange: formData.dataScope,
                    dataLevel: formData.dataLevel,
                    // timeRange: formData.dateRange,
                };
                // 更新资源配置
                Object.assign(resourceConfig.value, mapping);
                // 可以在这里执行其他操作，如调用API保存数据等
                // 更新配置
                makeConfig(mapping.catalogType);
            },
            cancel: () => {
                console.log('用户取消了编辑');
            },
        }
    );
};

// 处理确认按钮点击
const handleConfirm = () => {
    console.log('handleConfirm', resourceConfig.value);
    // 调用生成目录函数
    generateCatalog();
};

const generateCatalog = async () => {
    const userMessage = `确认生成数据编目`;
    const params = {
        preMessageId: props.data?.messageId,
    };

    try {
        await resendWs({
            message: userMessage,
            actionCode: 'catalogCreateAction',
            entity: {
                ...props.data.result.entity,
                ...resourceConfig.value,
            },
            params: params,
            onSuccess: () => {},
            onError: error => {},
        });
    } catch (error) {
        console.error('🚀 ~ generateCatalog ~ 执行失败:', error);
    }
};

const makeConfig = type => {
    if (type) {
        switch (type) {
            case 1:
                defaultFieldsConfig.value = [
                    { key: 'category', label: '目录分类', required: true },
                    // { key: 'system', label: '应用系统', required: true },
                    { key: 'db', label: '来源数据库', required: true },
                    // { key: 'schema', label: '模式名称', required: false },
                    { key: 'table', label: '表名', required: true },
                    // { key: 'range', label: '数据范围', required: true },
                    { key: 'level', label: '数据分级', required: true },
                    // { key: 'dateRange', label: '时间范围', required: true },
                ];
                break;
            case 2:
                defaultFieldsConfig.value = [
                    { key: 'category', label: '目录分类', required: true },
                    // { key: 'system', label: '应用系统', required: true },
                    { key: 'file', label: '文件系统', required: true },
                    { key: 'path', label: '文件路径', required: true },
                ];
                break;
            case 3:
                defaultFieldsConfig.value = [
                    { key: 'category', label: '目录分类', required: true },
                    // { key: 'system', label: '应用系统', required: true },
                    { key: 'service', label: '接口', required: true },
                ];
                break;
        }
    }
};

// 组件挂载时处理数据
onMounted(() => {
    // 如果有传入的resourceData，则使用传入的数据
    if (props.data && Object.keys(props.data).length > 0) {
        resourceConfig.value = {
            // ...resourceConfig.value,
            ...props.data.result.entity,
            messageStatus: props.data?.messageStatus,
        };
        makeConfig(props.data.result.entity.catalogType);
    }
});
</script>

<style lang="scss" scoped></style>
