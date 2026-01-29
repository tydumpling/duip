<template>
    <div class="workflow-container" :class="customClass">
        <!-- 意图和目标展示区域 -->
        <div v-if="showIntention || showTarget" class="intention-section">
            <table class="workflow-table">
                <tbody>
                    <tr>
                        <template v-for="field in displayFields" :key="field.key">
                            <template v-if="intentionData[field.key]">
                                <td class="workflow-label-cell">{{ labels[field.key] }}：</td>
                                <td>
                                    <p class="workflow-block-container">
                                        <span class="workflow-block" :class="field.class">
                                            {{ intentionData[field.key] }}
                                        </span>
                                    </p>
                                </td>
                            </template>
                        </template>
                        <td class="workflow-label-cell"></td>
                        <td></td>
                    </tr>
                </tbody>
            </table>
        </div>

        <!-- 工作流程展示区域 -->
        <div v-if="showWorkflow && intentionData.flow?.length" class="workflow-section">
            <table class="workflow-table">
                <tbody>
                    <tr>
                        <td class="workflow-label-cell">{{ labels.flow }}：</td>
                        <td colspan="5">
                            <p class="workflow-block-container">
                                <template v-for="(step, index) in intentionData.flow" :key="index">
                                    <span
                                        class="workflow-block"
                                        :class="[
                                            workflowClass,
                                            { 'workflow-block-default': useDefaultColor },
                                            { 'workflow-block-active': index === activeStepIndex },
                                        ]"
                                        @click="onStepClick(index)"
                                    >
                                        {{ step }}
                                    </span>
                                    <img
                                        v-if="index < intentionData.flow.length - 1"
                                        :src="arrowImgSrc"
                                        class="workflow-arrow"
                                    />
                                </template>
                            </p>
                        </td>
                    </tr>
                </tbody>
            </table>
        </div>

        <!-- 额外信息区域 -->
        <div v-if="hasAdditionalInfo" class="additional-info-section">
            <table class="workflow-table">
                <tbody>
                    <tr v-if="intentionData.additionalInfo">
                        <td class="workflow-label-cell">{{ labels.additionalInfo || '附加信息' }}：</td>
                        <td colspan="5">
                            <p class="workflow-block-container">
                                <span class="workflow-block">{{ intentionData.additionalInfo }}</span>
                            </p>
                        </td>
                    </tr>
                    <slot name="extraRows"></slot>
                </tbody>
            </table>
        </div>
    </div>
</template>

<script setup>
defineOptions({
    name: 'workFlow',
});

/**
 * @description 用于展示对话意图、目标定位和工作流程等信息，支持工作流点击交互
 */
import { computed, ref } from 'vue';
import { publicPath } from '@/components/chat/dialogue/store/main.js';
const props = defineProps({
    intentionData: {
        type: Object,
        required: true,
        default: () => ({
            intent: '数据采集',
            target: '采集数据到数据表',
            source: '数据来源',
            flow: ['数据采集', '采集任务生成工具', '采集结果展示', '后续任务推荐'],
            additionalInfo: '',
            stepContents: {},
        }),
    },
    labels: {
        type: Object,
        default: () => ({
            intent: '意图定位',
            target: '目标定位',
            source: '数据来源',
            flow: '工作流程',
            additionalInfo: '附加信息',
        }),
    },
    showIntention: { type: Boolean, default: true },
    showTarget: { type: Boolean, default: true },
    showWorkflow: { type: Boolean, default: true },
    intentionClass: { type: [String, Array, Object], default: '' },
    targetClass: { type: [String, Array, Object], default: '' },
    workflowClass: { type: [String, Array, Object], default: '' },
    useDefaultColor: { type: Boolean, default: true },
    arrowImgSrc: { type: String, default: publicPath + '/chat/dialogue/tdjt.png' },
    customClass: { type: [String, Array, Object], default: '' },
    defaultActiveStep: { type: Number, default: null },
});

const emit = defineEmits(['step-click']);

// 用于显示的字段配置
const displayFields = computed(() => [
    { key: 'intent', class: props.intentionClass },
    { key: 'target', class: props.targetClass },
    { key: 'source', class: props.targetClass },
]);

// 计算当前是否有附加信息要显示
const hasAdditionalInfo = computed(() => !!props.intentionData.additionalInfo);

// 当前激活的步骤索引
const activeStepIndex = ref(props.defaultActiveStep);

// 当前活动步骤的内容
const activeStepContent = computed(() => {
    if (activeStepIndex.value === null) return '';
    return props.intentionData.stepContents?.[activeStepIndex.value] || '';
});

// 步骤点击事件
const onStepClick = index => {
    activeStepIndex.value = index;
    emit('step-click', {
        index,
        name: props.intentionData.flow[index],
        content: activeStepContent.value,
    });
};
</script>

<style scoped lang="scss">
.workflow-container {
    width: 100%;
    margin-bottom: 15px;

    .intention-section,
    .workflow-section,
    .additional-info-section {
        margin-bottom: 10px;
    }
}

// 工作流表格样式
.workflow-table {
    width: 100%;
    border-collapse: collapse;
    border-spacing: 0;

    tr {
        td {
            height: 40px;
            line-height: 20px;
            empty-cells: show;
            word-break: break-all;
            padding: 4px 0px;
            color: #1d2939;
            font-size: 14px;

            &.workflow-label-cell {
                width: 100px;
                text-align: right;
            }
        }
    }
}

// 工作流块容器样式
.workflow-block-container {
    display: flex;
    align-items: center;

    .workflow-block {
        display: inline-flex;
        height: 32px;
        padding: 0px 12px;
        align-items: center;
        border-radius: 6px;
        background: #eff8ff;
        color: #1570ef;
        font-size: 12px;
        cursor: default;

        // 默认颜色样式
        &.workflow-block-default {
            color: #1d2939;
        }

        // 激活状态样式
        &.workflow-block-active {
            font-weight: bold;
        }

        // 工作流步骤可点击样式
        .workflow-section & {
            cursor: pointer;
            transition: all 0.3s;

            &:hover {
                background-color: #ecf5ff;
                transform: scale(1.05);
            }
        }
    }

    // 箭头样式
    .workflow-arrow {
        margin: 0px 5px;
    }
}

// 工作流块颜色变体
.workflow-block {
    // 成功状态
    &.workflow-block-success {
        color: #16b364;
        background-color: #edfcf2;
    }

    // 失败状态
    &.workflow-block-fail {
        color: #d00d23;
        background-color: #fef2f2;
    }

    // 警告状态
    &.workflow-block-warning {
        color: #ef6820;
        background-color: #fef6ee;
    }
}
</style>
