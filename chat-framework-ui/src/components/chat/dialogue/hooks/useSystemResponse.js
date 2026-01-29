/**
 * @typedef {Object} DialogueComponent
 * @property {string} name 组件名
 * @property {Object} [props] 组件属性
 * @property {Object} [events] 组件事件对象，key为事件名，value为事件处理函数
 */
import { defineStore } from 'pinia';
import { useSessionStore } from '@/components/chat/dialogue/store/modules/session';
import { useFilesStore } from '@/components/chat/dialogue/store/modules/files';
import { currentBusinessType, senderInfo } from '@/components/chat/dialogue/store/input';
/**
 * 对话服务 Pinia Store
 */
export const useDialogueServiceStore = defineStore('dialogueService', () => {
    const sessionStore = useSessionStore();
    const filesStore = useFilesStore();

    /**
     * 添加系统回答到对话列表
     * @param {Object} options 配置项
     * @returns {string} 对话ID
     */
    const addSystemResponse = (options = {}) => {
        const messageId = options.id || sessionStore.messageId || `dialogue-${Date.now()}`;

        const dialogueItem = {
            id: messageId,
            dialogueId: sessionStore.dialogueId,
            container: options.container,
            isUser: false,
            components: options.components || [],
            answerProps: options.answerProps || {},
            timestamp: Date.now(),
        };

        let existingIndex = -1;
        if (options.container) {
            existingIndex = sessionStore.messageList.findIndex(
                item => item.container === options.container && !item.isUser
            );
        } else {
            existingIndex = sessionStore.messageList.findIndex(item => item.id === messageId);
        }

        if (existingIndex >= 0) {
            const existingItem = sessionStore.messageList[existingIndex];
            sessionStore.messageList[existingIndex] = {
                ...existingItem,
                ...dialogueItem,
                container: options.container || existingItem.container,
                components: options.components
                    ? [...existingItem.components, ...options.components]
                    : existingItem.components,
                answerProps: {
                    ...existingItem.answerProps,
                    ...(options.answerProps || {}),
                },
            };
        } else {
            sessionStore.messageList.push(dialogueItem);
        }

        return messageId;
    };

    /**
     * 添加用户问题到对话列表
     * @param {string} question 用户问题
     * @param {Array} files 用户上传的文件列表
     * @returns {string} 对话ID
     */
    /**
     * @description 添加用户问题到对话列表
     * @param {string} question 用户输入的问题
     * @param {Array} files 用户上传的文件列表
     * @returns {string} 对话ID
     */
    const addUserQuestion = (question, files = [], showFiles = true) => {
        const messageId = sessionStore.messageId;
        // 优先使用传入的 files 参数，如果没有则从 filesStore 读取
        let fileInfo = {};
        if (showFiles) {
            let fileSource = null;
            if (Array.isArray(files) && files.length > 0) {
                fileSource = files[0];
            } else if (Array.isArray(filesStore.filesList) && filesStore.filesList.length > 0) {
                fileSource = filesStore.filesList[0];
            }

            if (fileSource) {
                fileInfo = {
                    ...fileSource,
                    uid: Date.now() + (fileSource?.fileUrl || fileSource?.url || ''),
                    fileName: fileSource?.name || fileSource?.fileName,
                    fileUrl: fileSource?.fileUrl || fileSource?.url,
                };
            }
        }
        sessionStore.messageList.push({
            id: messageId,
            isUser: true,
            question,
            files,
            ...fileInfo,
            timestamp: Date.now(),
            // 保存 selectItem 相关数据，用于重新输入功能
            selectItemData: {
                value: currentBusinessType.value,
                headTitle: senderInfo.headTitle,
            },
        });
        return messageId;
    };

    /**
     * 根据ID更新对话项的属性
     * @param {string} id 对话ID
     * @param {Object} updates 要更新的属性
     */
    const updateDialogue = (id, updates) => {
        const index = sessionStore.messageList.findIndex(item => item.id === id);
        if (index >= 0) {
            const existingItem = sessionStore.messageList[index];
            sessionStore.messageList[index] = {
                ...existingItem,
                ...updates,
                components: updates.components
                    ? updates.mergeComponents
                        ? [...existingItem.components, ...updates.components]
                        : updates.components.map(comp => {
                              const existingComp = existingItem.components.find(ec => ec.name === comp.name);
                              if (existingComp && existingComp.events && comp.events) {
                                  return {
                                      ...comp,
                                      events: { ...existingComp.events, ...comp.events },
                                  };
                              }
                              return comp;
                          })
                    : existingItem.components,
                answerProps: updates.answerProps
                    ? { ...existingItem.answerProps, ...updates.answerProps }
                    : existingItem.answerProps,
            };
        }
    };

    /**
     * 根据容器标识更新对话项的属性
     * @param {string} container 容器标识
     * @param {Object} updates 要更新的属性
     */
    const updateDialogueByContainer = (container, updates) => {
        const index = sessionStore.messageList.findIndex(item => item.container === container && !item.isUser);
        if (index >= 0) {
            const existingItem = sessionStore.messageList[index];
            sessionStore.messageList[index] = {
                ...existingItem,
                ...updates,
                components: updates.components
                    ? updates.mergeComponents
                        ? [...existingItem.components, ...updates.components]
                        : updates.components.map(comp => {
                              const existingComp = existingItem.components.find(ec => ec.name === comp.name);
                              if (existingComp && existingComp.events && comp.events) {
                                  return {
                                      ...comp,
                                      events: { ...existingComp.events, ...comp.events },
                                  };
                              }
                              return comp;
                          })
                    : existingItem.components,
                answerProps: updates.answerProps
                    ? { ...existingItem.answerProps, ...updates.answerProps }
                    : existingItem.answerProps,
            };
        }
    };

    /**
     * 清空对话列表
     */
    const clearDialogue = () => {
        sessionStore.messageList = [];
    };

    /**
     * 设置当前对话ID
     * @param {string} dialogueID 对话ID
     */
    const setCurrentDialogueID = dialogueID => {
        if (dialogueID) {
            sessionStore.setDialogueId(dialogueID);
        }
    };

    return {
        addSystemResponse,
        addUserQuestion,
        updateDialogue,
        updateDialogueByContainer,
        clearDialogue,
        setCurrentDialogueID,
    };
});
