<template>
    <!-- 命令列表 -->
    <common-TemplateFile
        v-if="isShowFileList && currentBusinessType.includes('ws2')"
        :search-keyword="senderValue.replace('/', '')"
        @select-file="handleFileSelect"
        @select-additional-content="handleAdditionalContentSelect"
    ></common-TemplateFile>

    <div class="dialogue-input-container">
        <!-- 标签显示区域 -->

        <!-- 输入框区域 -->
        <!-- 菜单快捷入口 -->
        <AgentMenu v-if="isShowSimpleTree" class="AgentMenu"></AgentMenu>

        <Sender
            ref="senderRef"
            v-model="senderValue"
            :auto-size="{ minRows: 2, maxRows: 5 }"
            allow-speech
            :placeholder="defaultWord"
            :submit-btn-disabled="isDisabled"
            :trigger-strings="['/', '@']"
            @trigger="onTrigger"
            @submit="sendMessage"
            @cancel="cancelConnect"
        >
            <template #header>
                <SenderHeader />
            </template>

            <!-- <template #prefix>
                <SenderPrefix />
            </template> -->

            <template #action-list>
                <SenderActionList @sendMessage="sendMessage" />
            </template>
        </Sender>
    </div>
</template>

<script setup>
import { onMounted } from 'vue';
defineOptions({
    name: 'DialogInput',
});
import { ElMessage } from 'element-plus';
import AgentMenu from '@/components/chat/dialogue/main/AgentMenu.vue';
import SenderHeader from './SenderHeader.vue';
import SenderActionList from './SenderActionList.vue';

import {
    senderValue,
    senderRef,
    isShowSimpleTree,
    isShowFileList,
    defaultWord,
    currentBusinessType,
    isDisabled,
    senderInfo,
    isExpandFrom,
} from '@/components/chat/dialogue/store/input.js';
import { useDialogInput } from '@/components/chat/dialogue/hooks/useDialogInput.js';
import { useSessionStore } from '@/components/chat/dialogue/store/modules/session';
import { useFilesStore } from '@/components/chat/dialogue/store/modules/files';

const props = defineProps({
    isNewSession: {
        type: Boolean,
        required: true,
    },
});
const emit = defineEmits(['sendMessage']);

const { initInputContent, buildPromptMessage } = useDialogInput();
const dialogueHandler = useDialogueHandler();
const sessionStore = useSessionStore();
const filesStore = useFilesStore();
const { filesList } = storeToRefs(filesStore);

/**
 * @description 发送消息
 */
const sendMessage = async () => {
    if (!senderValue.value) return;

    if (props.isNewSession) {
        // 保存消息和文件信息
        sessionStore.setPendingMessage(senderValue.value, filesList.value);
        // 不在这里调用 setDialogIdMessageId，让 createSessionList 处理
    } else {
        // 非新会话，需要设置 dialogueId 和 messageId
        // 准备 params 参数，包含 labels 和 currentBusinessType
        const paramsData = {
            labels: senderInfo.headTitle || '',
            currentBusinessType: currentBusinessType.value || '',
        };
        await sessionStore.setDialogIdMessageId(senderValue.value, paramsData);
    }

    let messageToSend = buildPromptMessage();

    if (!messageToSend.trim()) return;

    await emit('sendMessage', messageToSend, filesList.value);
    // 仅当前会话（非新建）才清空输入框
    if (!props.isNewSession) {
        initInputContent(); // 清空输入框
        filesStore.setFilesList([]);
    }
};
const cancelConnect = () => {
    dialogueHandler.disconnectAllConnections();
};

/**
 * @description 处理文件选择事件
 * @param {Object} file - 选中的文件对象
 */
const handleFileSelect = file => {
    // 关闭文件列表
    isShowFileList.value = false;

    // 设置输入框内容为固定模板
    senderValue.value = `帮我查询最新指标数据填充模版`;
};

/**
 * @description 处理附加内容选择事件
 * @param {String} content - 附加内容
 */
const handleAdditionalContentSelect = content => {
    // 关闭文件列表
    isShowFileList.value = false;

    // 设置输入框内容为附加内容
    senderValue.value = content;
};

/**
 * @description 处理触发事件
 */
const onTrigger = event => {
    const { triggerString, isOpen } = event;

    // 重置状态，确保每次触发只显示一个面板
    if (isOpen) {
        isShowSimpleTree.value = false;
        isShowFileList.value = false;
        isExpandFrom.value = false;
    }

    // 处理 @ 触发逻辑
    if (triggerString === '@') {
        isShowSimpleTree.value = !!isOpen;
    }

    // 处理 / 触发逻辑
    if (triggerString === '/') {
        if (isOpen) {
            if (currentBusinessType.value.includes('ws')) {
                isShowFileList.value = true;
            } else {
                ElMessage.warning('只有选择智能问数相关业务类型才能使用此功能');
            }
        } else {
            isShowFileList.value = false;
        }
    }
};

/**
 * 监听 currentBusinessType 变化：当切换为 knowledgeFile 时触发文件选择器
 */
watch(
    () => currentBusinessType.value, // 监听业务类型变化
    (newType, oldType) => {
        // 当新类型是 knowledgeFile
        if (newType === 'knowledgeFile' && newType !== oldType) {
            senderValue.value = '上传知识库';
            senderInfo.headerType = 'file';
        }
    },
    { immediate: false }
);

onMounted(() => {
    initInputContent();
});
</script>

<style scoped lang="scss">
.dialogue-input-container {
    display: flex;
    flex-direction: column;
    position: relative;
}
.AgentMenu {
    position: absolute;
    bottom: 120px;
    left: 0;
    z-index: 10;
}
:deep(.el-sender) {
    .el-sender-content {
        display: flex;
        flex-direction: column;
    }
    .el-sender-prefix {
        width: 100%;
    }
    .el-sender-action-list {
        width: 100%;
        display: flex;

        align-items: center;
        justify-content: space-between;
    }
}

.divider-line {
    width: 2px;
    height: 16px;
    background-color: #dcdfe6;
    margin: 0 10px;
}
</style>
