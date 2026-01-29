<template>
    <div class="chat-container">
        <div class="chat-with-id-container">
            <div class="chat-warp">
                <BubbleList :list="newMessageList" class="bubble-list mt-20px">
                    <template #content="{ item }">
                        <UserQuestion :question="item.question" v-if="item.isUser" :data="item" />

                        <SystemAnswer
                            v-if="!item.isUser"
                            :components="item.components"
                            :message="item.message"
                            :answerProps="item.answerProps"
                            :isLastItem="item.isLastItem"
                        />
                    </template>
                    <template #header="{ item }">
                        <!-- <Thinking
                            v-model="item.thinlCollapse"
                            :content="item.reasoning_content"
                            :status="item.thinkingStatus"
                            class="thinking-chain-warp"
                            @change="handleChange"
                        /> -->
                        <QuestionHeader v-if="item.fileUrl" :data="item" />
                    </template>
                </BubbleList>
                <div class="mb-4">
                    <dialogueInput @sendMessage="sendMessage" :is-new-session="false"></dialogueInput>
                </div>
            </div>
        </div>
    </div>
</template>

<script setup>
// 从index.js导入组件
import { dialogueInput, UserQuestion, SystemAnswer, componentMap } from '@/components/chat/dialogue';
import QuestionHeader from '@/components/chat/dialogue/components/BubbleList/QuestionHeader.vue';

import { useDialogueHandler } from '@/components/chat/dialogue/hooks/useDialogueHandler';
// 响应式状态
import { useSessionStore } from '@/components/chat/dialogue/store/modules/session';
import { useUserStore } from '@/components/chat/dialogue/store/modules/user';
import { computed } from 'vue';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';
import { useFilesStore } from '@/components/chat/dialogue/store/modules/files';
// 提供componentMap给子组件
provide('componentMap', componentMap);

const sessionStore = useSessionStore();
const userStore = useUserStore();
const rightPanelStore = useRightPanelStore();
// const { isRightVisible } = storeToRefs(rightPanelStore);
import { cjTestData, testHX } from '@/components/chat/dialogue/hooks/test';

// 使用对话处理钩子
const { sendMessage } = useDialogueHandler();

const route = useRoute();

// 监听路由变化
watch(
    () => route.params?.id,
    async (dialogueId, oldId) => {
        // 如果 dialogueId 没有变化，不处理
        if (!dialogueId || dialogueId === oldId) return;

        rightPanelStore.hideRightPanel();

        const pendingParamsBeforeGet = sessionStore.pendingParams;

        // 从 sessionStore 获取待发送消息和文件信息
        const {
            message: pendingMessage,
            files: pendingFiles,
            params: pendingParams,
        } = sessionStore.getPendingMessage();

        if (pendingMessage) {
            // 确保 dialogueId 已设置（从路由参数获取）
            sessionStore.setDialogueId(dialogueId);

            // 如果有文件信息，需要先设置到 filesStore 中（用于 setDialogIdMessageId）
            if (pendingFiles && pendingFiles.length > 0) {
                const filesStore = useFilesStore();
                // 设置文件列表
                filesStore.setFilesList(pendingFiles);
                // 如果有文件URL，也需要设置
                if (pendingFiles[0]?.fileUrl || pendingFiles[0]?.url) {
                    filesStore.setFileListUrl(pendingFiles[0]?.fileUrl || pendingFiles[0]?.url);
                }
            }

            // 只清空消息列表，不清空 dialogueId 和 messageId
            sessionStore.messageList = [];

            // 等待状态更新
            await nextTick();

            // 使用保存的 pendingParams（优先使用 getPendingMessage 返回的，如果为空则使用之前保存的）
            const finalParams = pendingParams || pendingParamsBeforeGet;

            // 发送消息，传递文件信息和 params（此时 dialogueId 和 messageId 已经设置好了，不会再次调用 generateDialogueMsg）
            sendMessage(pendingMessage, pendingFiles || [], finalParams);
        } else {
            try {
                // 先清空消息列表
                sessionStore.clearSession();

                await sessionStore.requestSessionList();
                sessionStore.setDialogueId(dialogueId);
                await sessionStore.requestChatList(`${dialogueId}`);
            } catch (error) {
                console.error('处理路由参数变化时出错:', error);
            }
        }
    },
    { immediate: true } // 移除 deep: true，因为 params.id 是简单值
);
/**
 * @description 处理消息列表，系统消息最后一个组件添加lastStep标记，所有消息添加placement属性
 */
const newMessageList = computed(() => {
    return sessionStore.messageList.map((item, index, arr) => {
        const placement = item.isUser ? 'end' : 'start';
        // 判断当前item是否为最后一个元素
        const isLastItem = index === arr.length - 1;
        // 仅对系统消息且有components数组的情况处理及系统回答
        if (!item.isUser) {
            if (Array.isArray(item.components) && item.components.length > 0) {
                const components = item.components;
                // 深拷贝最后一个组件并添加lastStep标记
                const newLastComponent = {
                    ...components[components.length - 1],
                    props: {
                        ...(components[components.length - 1].props || {}),
                        lastStep: true,
                    },
                };
                return {
                    ...item,
                    key: item.id,
                    isLastItem, // 标记是否为最后一个消息
                    components: [...components.slice(0, -1), newLastComponent],
                };
            }

            // 系统消息但没有 components 时，显示加载状态
            return {
                ...item,
                key: item.id,
                isLastItem,
                components: [],
            };
        }
        // 用户输入气泡属性
        return {
            ...item,
            placement,
        };
    });
});
</script>

<style lang="scss" scoped>
.class-10 {
    padding: 0 10px;
}
.class-320 {
    padding: 0 320px;
}
.chat-container {
    background: #fff;
    flex: 1;
    height: 100%;
    :deep(.el-bubble-list) {
        .el-bubble-content {
            background-color: #fff;
        }
        .el-bubble {
            padding: 0 12px;
            padding-bottom: 24px;
        }
        .el-typewriter {
            overflow: hidden;
            border-radius: 12px;
        }
    }
    .bubble-list {
        max-height: 850px;
        overflow-x: hidden;
    }
    .chat-with-id-container {
        position: relative;
        display: flex;
        align-items: center;
        justify-content: center;
        height: 100%;
        width: 100%;
        .chat-warp {
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            width: 900px;
            height: 100%;
            .thinking-chain-warp {
                margin-bottom: 12px;
            }
        }

        .chat-defaul-sender {
            width: 100%;
            margin-bottom: 22px;
        }
    }
}

.bubble-list-loading {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    padding: 16px;
    color: #606266;
    font-size: 14px;

    .is-loading {
        animation: rotating 2s linear infinite;
        font-size: 16px;
    }

    .loading-text {
        color: #909399;
    }
}

@keyframes rotating {
    0% {
        transform: rotate(0deg);
    }
    100% {
        transform: rotate(360deg);
    }
}
</style>
