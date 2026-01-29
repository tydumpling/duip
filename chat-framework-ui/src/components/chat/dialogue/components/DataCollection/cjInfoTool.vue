<template>
    <thinkingContentStep :stepTitle="ToolConfig.title">
        <template #content>
            <div class="info-container">
                <el-descriptions
                    :column="itemsPerRow"
                    border
                    :label-style="{ width: '120px', textAlign: 'right', color: '#666' }"
                    :content-style="{ color: '#333', fontWeight: 500 }"
                    class="info-descriptions"
                >
                    <el-descriptions-item v-for="(item, index) in displayData" :key="index" :label="item.label">
                        {{ item.value }}
                    </el-descriptions-item>
                </el-descriptions>
            </div>
            <ActionButtons :show="showButton" :buttons="buttons" @button-click="handleButtonClick" />
        </template>
    </thinkingContentStep>
</template>

<script setup>
import { computed, watch } from 'vue';
import thinkingContentStep from '@/components/chat/dialogue/common/thinkingContentStep.vue';
import ActionButtons from '@/components/chat/dialogue/common/ActionButtons.vue';
import { ToolConfig } from './cjStore';

defineOptions({
    name: 'CjInfoTool',
});

/**
 * @typedef {Object} InfoItem
 * @property {string} label - 信息项标签
 * @property {string} value - 信息项值
 */

/**
 * @typedef {Object} ButtonConfig
 * @property {string} editText - 编辑按钮文本
 * @property {string} confirmText - 确认按钮文本
 */

// 定义组件的props
const props = defineProps({
    /**
     * @description 数据对象，包含result字段
     */
    data: {
        type: Object,
        default: () => ({}),
    },
    /**
     * @description 是否显示按钮
     */
    showButton: {
        type: Boolean,
        default: false,
    },
    /**
     * @description 信息数据数组，如果提供则直接使用，否则从data.result中提取
     */
    infoData: {
        type: Array,
        default: () => [],
    },
    /**
     * @description 每行显示的列数
     */
    itemsPerRow: {
        type: Number,
        default: 2,
    },
    /**
     * @description 按钮配置对象
     */
    configData: {
        type: Object,
        default: () => ({
            editText: '修改',
            confirmText: '确认',
        }),
    },
    /**
     * @description 编辑按钮点击回调函数
     */
    clickEdit: {
        type: Function,
        default: null,
    },
    /**
     * @description 确认按钮点击回调函数
     */
    clickConfirm: {
        type: Function,
        default: null,
    },
});

const emit = defineEmits(['edit', 'confirm']);

/**
 * @description 显示的数据列表，优先使用props.infoData，否则从data.result中提取
 */
const displayData = computed(() => {
    // 优先级1：强制使用 ToolConfig（核心改动）
    if (ToolConfig.infoData && ToolConfig.infoData.length > 0) {
        return JSON.parse(JSON.stringify(ToolConfig.infoData));
    }
    // 优先级2：props.infoData
    if (props.infoData && props.infoData.length > 0) {
        return props.infoData;
    }
    // 优先级3：props.data.result
    if (props.data?.result) {
        const result = props.data.result;
        return [
            { label: '来源数据源', value: result.sourceDatabase || '' },
            { label: '待采集数据表', value: result.sourceTable || '' },
            { label: '目标数据源', value: result.targetDatabase || '' },
            { label: '目标数据表', value: result.targetTable || '' },
        ];
    }
    return [];
});

// 兼容旧版本：如果通过ToolConfig设置数据，则同步更新
watch(
    () => props.data,
    () => {
        if (props.data?.result && (!props.infoData || props.infoData.length === 0)) {
            const result = props.data.result;
            ToolConfig.infoData = [
                { label: '来源数据源', value: result.sourceDatabase || '' },
                { label: '待采集数据表', value: result.sourceTable || '' },
                { label: '目标数据源', value: result.targetDatabase || '' },
                { label: '目标数据表', value: result.targetTable || '' },
            ];
        }
    },
    {
        deep: true,
        immediate: true,
    }
);

/**
 * @description 按钮配置的计算属性，转换为 ActionButtons 需要的格式
 */
const buttons = computed(() => {
    const config = props.configData || { editText: '修改', confirmText: '确认' };
    return [
        {
            key: 'edit',
            text: config.editText || '修改',
            type: 'info',
            size: 'default',
            disabled: false,
        },
        {
            key: 'confirm',
            text: config.confirmText || '确认',
            type: 'primary',
            size: 'default',
            disabled: false,
        },
    ];
});

/**
 * @description 处理按钮点击事件
 * @param {Object} button - 按钮配置对象
 */
const handleButtonClick = button => {
    if (button.key === 'edit') {
        if (props.clickEdit) {
            props.clickEdit();
        } else {
            emit('edit');
        }
    } else if (button.key === 'confirm') {
        if (props.clickConfirm) {
            props.clickConfirm();
        } else {
            emit('confirm');
        }
    }
};
</script>

<style scoped lang="scss">
.info-container {
    margin-bottom: 20px;

    .info-descriptions {
        :deep(.el-descriptions__label) {
            background-color: #f5f7fa;
        }

        :deep(.el-descriptions__content) {
            background-color: #fff;
        }
    }
}
</style>
