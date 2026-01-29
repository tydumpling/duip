<script setup>
defineOptions({
    name: 'ThinkingProcess',
});

/**
 * @description 思考过程展示组件，用于展示AI的思考过程和内容
 */

const props = defineProps({
    /**
     * @description 思考内容
     */
    thinkingContent: {
        type: [String, Object],
        default: '',
    },
    /**
     * @description 思考过程状态：0-正在思考, 1-已完成思考
     */
    processState: {
        type: [Number, Object],
        default: 0,
    },
    /**
     * @description 是否深度思考模式
     */
    isDeepThink: {
        type: Boolean,
        default: true,
    },
});

/**
 * @description 计算当前思考状态值
 */
const statusValue = computed(() => {
    return props.processState === 0 ? 'thinking' : 'end';
});

// 控制展开/收起状态
const isExpanded = ref(true);
</script>

<template>
    <div class="thinking-process-container">
        <Thinking
            :status="statusValue"
            v-model="isExpanded"
            :content="thinkingContent"
            button-width="200px"
            :max-width="`calc(100% - 80px)`"
            background-color="#f0f2f5"
            border-color="#e4e7ed"
            duration="2"
            autoCollapse
        >
            <!-- 状态图标插槽 -->
            <!-- <template #status-icon="{ status }">
                <Icon v-if="status === 'end'" name="rock" class="status-icon" />
                <div v-else-if="status === 'thinking'" class="thinking-dots">
                    <span class="dot"></span>
                    <span class="dot"></span>
                    <span class="dot"></span>
                </div>
            </template> -->

            <!-- 内容插槽 -->
            <!-- <template #content="{ content }">
                <Bubble :content="content" is-markdown max-width="100%" class="thinking-bubble">
                    <template #avatar>
                        <el-avatar v-if="false" />
                    </template>
                </Bubble>
            </template> -->

            <!-- 标签插槽 -->
            <!-- <template #label="{ status }">
                <div class="thinking-label">
                    <span v-if="status === 'thinking'" class="label-text">思考中</span>
                    <span v-else-if="status === 'end'" class="label-text">已完成思考</span>
                </div>
            </template> -->

            <!-- 箭头图标插槽 -->
            <!-- <template #arrow>
                <el-icon class="arrow-icon">
                    <ArrowDown />
                </el-icon>
            </template> -->
        </Thinking>
    </div>
</template>

<style scoped lang="scss">
.thinking-process-container {
}

.thinking-component {
    border-radius: 8px;
    transition: all 0.3s ease;

    // 禁用悬停效果
    &:hover {
        box-shadow: none;
        color: inherit;
        background-color: inherit;
    }
}

// 思考中的动画点
.thinking-dots {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    padding: 4px;

    .dot {
        display: inline-block;
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background-color: #409eff;
        animation: thinking-pulse 1.4s infinite ease-in-out both;

        &:nth-child(1) {
            animation-delay: -0.32s;
        }

        &:nth-child(2) {
            animation-delay: -0.16s;
        }

        &:nth-child(3) {
            animation-delay: 0s;
        }
    }
}

// 状态图标
.status-icon {
    font-size: 18px;
    color: #67c23a;
}

// 思考标签
.thinking-label {
    display: flex;
    align-items: center;

    .label-text {
        font-size: 14px;
        font-weight: 500;
        color: #667085;
        line-height: 1.5;
    }
}

// 箭头图标
.arrow-icon {
    color: #667085;
    transition: transform 0.3s ease;
    font-size: 16px;
}

// 深层样式覆盖
:deep(.el-bubble-content) {
    background-color: #f0f2f5;
    border-radius: 8px;
    padding: 12px 16px;
    font-size: 14px;
    line-height: 1.6;
}

:deep(.el-bubble) {
    gap: 0;
    margin: 8px 0;
}

:deep(.thinking-bubble) {
    width: 100%;

    .markdown-body {
        background-color: transparent;
        font-family: inherit;
    }
}

// 隐藏箭头图标 - 隐藏 Thinking 组件内所有可能的箭头元素
:deep([class*='arrow']),
:deep([class*='Arrow']),
:deep(.arrow-icon),
:deep(.ArrowIcon) {
    display: none;
    visibility: hidden;
}

// 隐藏所有可能的箭头图标（包括 el-icon 中的箭头）
:deep(.el-icon) {
    // 通过检查父元素或类名来判断是否是箭头图标
    &[class*='arrow'],
    &[class*='Arrow'] {
        display: none;
        visibility: hidden;
    }
}

// 禁用悬停变色效果和点击效果 - 针对 Thinking 组件的按钮和可点击区域
.thinking-process-container {
    // 禁用 Thinking 组件内所有元素的悬停变色
    :deep(*) {
        &:hover {
            color: inherit;
            background-color: inherit;
            box-shadow: none;
            border-color: inherit;
            opacity: 1;
        }
    }

    // 禁用按钮和可点击元素的交互和悬停效果
    :deep(button),
    :deep([role='button']),
    :deep([class*='button']),
    :deep([class*='btn']),
    :deep([class*='Button']),
    :deep([class*='collapse']),
    :deep([class*='expand']) {
        pointer-events: none;
        cursor: default;

        &:hover {
            color: inherit;
            background-color: inherit;
            box-shadow: none;
            border-color: inherit;
            opacity: 1;
        }
    }
}

// 思考动画关键帧
@keyframes thinking-pulse {
    0%,
    80%,
    100% {
        transform: scale(0);
        opacity: 0.3;
    }
    40% {
        transform: scale(1);
        opacity: 1;
    }
}

// 响应式设计
@media (max-width: 768px) {
    .thinking-process-container {
        margin: 8px 0;
    }

    .thinking-label .label-text {
        font-size: 13px;
    }

    :deep(.el-bubble-content) {
        padding: 10px 12px;
        font-size: 13px;
    }
}
</style>
