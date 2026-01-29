<template>
    <div class="answer" :class="{ 'selection-mode': isSelectionMode }">
        <!-- 选择复选框 -->
        <div class="selection-checkbox" v-if="isSelectionMode">
            <el-checkbox :model-value="isSelected" @change="handleSelectionChange" size="large" />
        </div>

        <div class="answer-content-wrapper">
            <div class="answer-warp">
                <div class="answer_content">
                    <p>{{ data.question }}</p>
                </div>
                <div class="ml-2">
                    <el-avatar :src="userStore.avatar" :size="34" shape="circle" />
                </div>
            </div>
        </div>
    </div>
</template>

<script setup>
import { isSelectionMode, isMessageSelected, toggleMessageSelection } from '@/components/chat/dialogue/store/input';
import { computed, inject, watch } from 'vue';
import { publicPath } from '@/components/chat/dialogue/store/main.js';
import { useUserStore } from '@/components/chat/dialogue/store/modules/user';

const userStore = useUserStore();

defineOptions({
    name: 'UserQuestion',
});

/**
 * 用户问题组件
 * 显示用户提问的内容和相关文件
 */

const props = defineProps({
    question: {
        type: String,
        required: true,
    },
    data: {
        type: Object,
        default: () => {},
    },
});

// 注入消息ID，用于选择功能
const messageId = inject('messageId', '');
// 计算是否被选中
const isSelected = computed(() => {
    return isMessageSelected(messageId);
});

// 处理选择状态变化
const handleSelectionChange = checked => {
    toggleMessageSelection(messageId);
};
</script>

<style lang="scss" scoped>
.answer {
    display: flex;
    margin-bottom: 16px;
    flex-direction: row;
    align-items: flex-start;
    gap: 8px;
    flex: 1;

    &.selection-mode {
        padding-left: 8px;
    }

    .selection-checkbox {
        display: flex;
        align-items: center;
        margin-top: 8px;
    }

    .answer-content-wrapper {
        flex: 1;
        display: flex;
        flex-direction: column;
    }

    .answer-warp {
        display: flex;
        justify-content: end;
    }

    .answer_icon {
        display: flex;
        justify-content: center;
        align-items: center;
        width: 40px;
        height: 40px;
        margin-left: 15px;
    }

    .answer_content {
        border-radius: 8px 0px 8px 8px;
        background: #267ef0;
        padding: 8px 12px;
        transition: all 0.2s ease;
        display: flex;
        justify-content: center;
        align-items: center;
        p {
            font-size: 14px;
            color: #fff;
            line-height: 22px;
        }
    }

    // 选择模式下的样式调整
    &.selection-mode .answer_content {
        box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
    }
}

.files-header {
    font-size: 14px;
    font-weight: 500;
    margin-bottom: 8px;
    color: #606266;
}

.files-list {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
}

.files-card {
    width: 100%;
}
</style>
