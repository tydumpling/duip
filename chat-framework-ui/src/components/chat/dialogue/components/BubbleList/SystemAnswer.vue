<template>
    <div class="ai-answer" :class="{ 'selection-mode': isSelectionMode }">
        <!-- 选择复选框 -->
        <div class="selection-checkbox" v-if="isSelectionMode">
            <el-checkbox :model-value="isSelected" @change="handleSelectionChange" size="large" />
        </div>

        <div class="ai-content-wrapper">
            <Bubble
                :content="message"
                placement="start"
                avatar-size="40px"
                avatar-gap="12px"
                max-width="100%"
                class="ai-bubble"
            >
                <template #avatar>
                    <el-avatar src="chat/dialogue/ask_icon.png" :size="40" fit="fit" shape="circle" />
                </template>
                <template #content>
                    <div class="ai_content">
                        <!-- 动态渲染组件 -->
                        <template v-for="(comp, idx) in components" :key="idx">
                            <component
                                :is="getComponent(comp.name)"
                                v-bind="{ ...comp.props }"
                                v-on="comp.events || {}"
                            ></component>
                        </template>
                    </div>
                </template>
                <template #footer>
                    <div v-if="shouldShowLoading" class="el-bubble-loading-wrap">
                        <div
                            v-for="(_, index) in 3"
                            :key="index"
                            class="dot"
                            :style="{ animationDelay: `${index * 0.2}s` }"
                        />
                    </div>
                </template>
            </Bubble>
        </div>
    </div>
    <div class="feedback-container" v-if="answerProps.showFeedback">
        <div class="feedback-wrapper">
            <Icon name="copy" @click="handleCopy" class="copy-icon" />
            <div class="divider-line"></div>

            <span class="feedback-title">这个回答正确吗？</span>
            <div class="icon-container">
                <Icon
                    name="dianzan"
                    @click="handleFeedback('like')"
                    :class="['feedback-icon', { active: feedbackStatus === 'like' }]"
                />
                <Icon
                    name="dianzan2"
                    @click="handleFeedback('dislike')"
                    :class="['feedback-icon', { active: feedbackStatus === 'dislike' }]"
                />
            </div>
        </div>

        <!-- 问题推荐部分 -->
        <problem-recommend
            v-if="answerProps.showProblemRecommend"
            :problemList="answerProps.problemsData"
            @problem-click="handleProblemClick"
        ></problem-recommend>
    </div>
</template>

<script setup>
/**
 * 系统回答组件
 * 显示系统回答的内容，支持多种回答类型
 */
import { inject, computed, ref } from 'vue';
import ProblemRecommend from '@/components/chat/dialogue/common/ProblemRecommend.vue';
import { ElMessage } from 'element-plus';
import { Bubble } from 'vue-element-plus-x';
import {
    isSelectionMode,
    isMessageSelected,
    toggleMessageSelection,
    hasActiveConnections,
} from '@/components/chat/dialogue/store/input';
import { publicPath } from '@/components/chat/dialogue/store/main.js';
// import ava form '/chat/dialogue/ask_icon.png'
defineOptions({
    name: 'SystemAnswer',
});

// 定义组件props
const props = defineProps({
    /**
     * 要渲染的组件配置数组，每个元素包含name和props
     */
    components: {
        type: Array,
        default: () => [],
    },
    /**
     * 消息内容
     */
    message: {
        type: String,
        default: '',
    },
    showProblemRecommend: {
        type: Boolean,
        default: true,
    },
    showFeedback: {
        type: Boolean,
        default: true,
    },
    loading: {
        type: Boolean,
        default: false,
    },

    /**
     * answer回答容器的属性
     */
    answerProps: {
        type: Object,
        default: () => ({
            showProblemRecommend: false,
            showFeedback: false,
            problemsData: [
                { id: '1', title: '生成关联指标看板' },
                { id: '2', title: '5月佛山市办件量TOP10单位' },
                { id: '3', title: '一市五区各渠道5月数据采集情况' },
            ],
        }),
    },
    /**
     * @description 是否为最后一个消息项
     */
    isLastItem: {
        type: Boolean,
        default: false,
    },
});

// 定义事件
const emit = defineEmits(['feedback', 'problem-click']);

// 注入组件映射表
const componentMap = inject('componentMap', {});

// 注入消息ID，用于选择功能
const messageId = inject('messageId', '');

// 反馈状态：null, 'like', 'dislike'
const feedbackStatus = ref(null);

// 计算是否被选中
const isSelected = computed(() => {
    return isMessageSelected(messageId);
});

/**
 * @description 计算是否应该显示加载状态
 * 只有在最后一个消息且正在生成中时才显示加载状态
 * 历史记录中的已完成消息不应该显示加载状态
 */
const shouldShowLoading = computed(() => {
    // 只有在最后一个消息时才可能显示加载状态
    if (!props.isLastItem) {
        return false;
    }
    // 如果有活跃连接，说明正在生成中
    if (hasActiveConnections.value) {
        return true;
    }
    return false;
});

// 处理选择状态变化
const handleSelectionChange = () => {
    toggleMessageSelection(messageId);
};

/**
 * 获取组件实例
 * @param {string} name 组件名称
 * @returns {Component} 组件实例
 */
const getComponent = name => {
    return componentMap[name] || null;
};

/**
 * 处理反馈点击事件
 * @param {string} type 反馈类型：'like' 或 'dislike'
 */
const handleFeedback = type => {
    // 如果点击的是当前已选状态，则取消选择
    if (feedbackStatus.value === type) {
        feedbackStatus.value = null;
    } else {
        feedbackStatus.value = type;
    }

    // 向父组件发送反馈事件
    emit('feedback', {
        type: feedbackStatus.value,
        timestamp: new Date().getTime(),
    });
};

/**
 * 处理复制内容事件
 */
const handleCopy = () => {
    // 获取回答内容
    let content = '';
    try {
        // 尝试获取所有文本内容
        const textElements = document.querySelectorAll('.ai_content .text-message');
        textElements.forEach(el => {
            content += el.textContent + '\n';
        });

        // 如果没有找到内容，尝试获取整个回答区域的内容
        if (!content) {
            content = document.querySelector('.ai_content').textContent;
        }

        // 复制到剪贴板
        navigator.clipboard
            .writeText(content.trim())
            .then(() => {
                ElMessage({
                    message: '内容已复制到剪贴板',
                    type: 'success',
                    duration: 2000,
                });
            })
            .catch(err => {
                console.error('复制失败:', err);
                ElMessage({
                    message: '复制失败，请手动复制',
                    type: 'error',
                    duration: 2000,
                });
            });
    } catch (error) {
        console.error('复制操作出错:', error);
        ElMessage({
            message: '复制失败，请手动复制',
            type: 'error',
            duration: 2000,
        });
    }
};

/**
 * 处理问题点击事件
 * @param {Object} problem 问题对象
 */
const handleProblemClick = problem => {
    emit('problem-click', problem);
};
</script>

<style lang="scss" scoped>
.ai-answer {
    display: flex;
    margin-bottom: 20px;
    gap: 8px;
    width: 820px;
    &.selection-mode {
        padding-left: 8px;
    }

    .selection-checkbox {
        display: flex;
        align-items: center;
        margin-top: 8px;
    }

    .ai-content-wrapper {
        flex: 1;
        display: flex;
        width: 100%;
    }

    .ai_icon {
        width: 40px;
        height: 40px;
        flex-shrink: 0;

        img {
            width: 100%;
            height: 100%;
        }
    }

    .ai-bubble {
        flex: 1;
        width: 100%;
        min-width: 0; // 确保 flex 子元素可以收缩

        :deep(.el-bubble-content) {
            background: #fff;
            box-shadow: 0px 0px 10px 0px rgba(222, 230, 240, 0.6);
            padding: 8px 12px;
            width: 100%;
            box-sizing: border-box; // 确保 padding 不会影响宽度
        }
    }

    .ai_content {
        width: 100%;
        max-width: 100%; // 防止内容溢出
        box-sizing: border-box; // 确保 padding 和 border 包含在宽度内
        transition: all 0.2s ease;

        > p {
            font-size: 16px;
            color: #1d2939;
            line-height: 28px;
            margin-bottom: 5px;
            font-weight: bold;

            a {
                color: #1677ff;
                font-size: 20px;
            }
        }

        > small {
            color: #98a2b3;
            font-size: 14px;
        }
    }

    .loading-content {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 8px 0;
        color: #606266;
        font-size: 14px;

        .is-loading {
            animation: rotating 2s linear infinite;
        }

        .loading-text {
            color: #909399;
        }
    }

    .loading-text {
        color: #909399;
        font-size: 14px;
        text-align: center;
    }

    @keyframes rotating {
        0% {
            transform: rotate(0deg);
        }
        100% {
            transform: rotate(360deg);
        }
    }

    .text-message {
        font-size: 14px;
        line-height: 1.5;
        white-space: pre-wrap;
    }

    // 选择模式下的样式调整
    &.selection-mode {
        :deep(.el-bubble-content) {
            box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
            border-radius: 8px;
            padding: 8px;
        }
    }
}

.feedback-container {
    padding-left: 50px;
    margin-bottom: 20px;

    .feedback-wrapper {
        display: flex;
        align-items: center;
        margin-bottom: 12px;

        .divider-line {
            width: 1px;
            height: 16px;
            background-color: #dcdfe6;
            margin: 0 12px;
        }
    }

    .feedback-title {
        font-size: 14px;
        color: #606266;
        margin-right: 12px;
    }

    .icon-container {
        display: flex;
        gap: 16px;
    }

    .copy-icon {
        cursor: pointer;
        color: #606266;

        &:hover {
            color: #409eff;
        }
    }

    .feedback-icon {
        cursor: pointer;
        transition: all 0.3s;
        color: #606266;

        &:hover {
            transform: scale(1.1);
        }

        &.active {
            color: #409eff;
            transform: scale(1.1);
        }
    }
}

.el-bubble-loading-wrap {
    display: flex;
    justify-content: center;
    align-items: center;
    gap: 5px;
    .dot {
        will-change: transform;
        width: 5px;
        height: 5px;
        background-color: var(--el-color-primary);
        border-radius: 50%;
        animation: wave 1s infinite ease-in-out;
    }

    .dot-2 {
        animation-delay: 0.2s;
    }

    .dot-3 {
        animation-delay: 0.4s;
    }

    /* 波浪动画 */
    @keyframes wave {
        0%,
        100% {
            transform: translateY(-2px);
        }

        50% {
            transform: translateY(2px);
        }
    }
}
</style>
