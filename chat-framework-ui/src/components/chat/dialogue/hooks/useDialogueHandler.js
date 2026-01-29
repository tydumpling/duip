import { Ws } from '@/utils/WS.js';
import { getToken } from '@/utils/auth';
import { fetchEventSource } from '@microsoft/fetch-event-source';

import { useDialogueServiceStore } from '@/components/chat/dialogue/hooks/useSystemResponse';
import { generateDialogueMsg, reply, replySync } from '@/api/chat/dialogue/index.js';

import { isDeepThink, hasActiveConnections } from '@/components/chat/dialogue/store/input';
import { useSessionStore } from '@/components/chat/dialogue/store/modules/session';
import { defineStore } from 'pinia';
import { useUserStore } from '@/components/chat/dialogue/store/modules/user';
import { senderInfo, currentBusinessType } from '@/components/chat/dialogue/store/input';
import { useFilesStore } from '@/components/chat/dialogue/store/modules/files';
import { useDialogInput } from '@/components/chat/dialogue/hooks/useDialogInput';
// 移除全局作用域的sessionStore

const wsUrl = window.location.origin + '/api/com-diup-chat/ws';

// 创建全局 WebSocket 实例
let wsInstance = null;

/**
 * 获取或创建 WebSocket 实例
 */
const getWsInstance = () => {
    if (!wsInstance) {
        wsInstance = new Ws();

        // 设置连接回调
        wsInstance.onConnect(() => {});

        // 设置断开连接回调
        wsInstance.onDisconnect(() => {});

        // 设置错误回调
        wsInstance.onError(error => {});
    }
    return wsInstance;
};

/**
 * 等待 WebSocket 连接就绪
 * @param {number} timeout - 超时时间（毫秒）
 * @returns {Promise<boolean>}
 */
const waitWsConnected = (timeout = 10000) => {
    return new Promise(resolve => {
        const ws = getWsInstance();

        // 如果已经连接，直接返回
        if (ws.getConnectionStatus()) {
            resolve(true);
            return;
        }

        // 设置超时
        const timer = setTimeout(() => {
            resolve(false);
        }, timeout);

        // 监听连接成功
        const checkConnection = setInterval(() => {
            if (ws.getConnectionStatus()) {
                clearTimeout(timer);
                clearInterval(checkConnection);
                resolve(true);
            }
        }, 100);
    });
};

const replyUrl = '/api/com-diup-chat/noauth/dialogue/reply';
/**
 * 对话处理钩子
 * 用于处理发送消息和接收响应
 * @param {Object} options 配置选项
 * @param {Object} options.dialogueList ref类型的对话列表
 * @returns {Object} 对话处理相关方法和状态
 */
export const useDialogueHandler = defineStore('dialogueHandler', () => {
    // 在函数内部获取sessionStore，避免循环依赖
    const sessionStore = useSessionStore();
    const DialogueService = useDialogueServiceStore();
    const filesStore = useFilesStore();
    const inputStore = useDialogInput();
    // 思考过程状态：0-正在思考, 1-已完成思考，以messageId为键的映射
    const processState = ref({});
    // SSE返回的思考过程数据映射，以 messageId 为键
    const sseData = ref({});

    // 存储每个messageId对应的控制器，用于取消请求
    const controllerMap = ref(new Map());
    const userStore = useUserStore();
    const token = computed(() => userStore.token);
    const userInfo = computed(() => userStore.userInfo);

    /**
     * 添加文件URL到消息内容
     */
    const appendFileUrlToMessage = option => {
        if (!filesStore.fileListUrl) return option;

        return {
            ...option,
            msg:
                option.msg +
                '，附件地址：' +
                filesStore.fileListUrl +
                '，文件名：' +
                filesStore.filesList.map(item => item.name).join(','),
        };
    };
    /**
     * 发送消息处理函数
     * @param {string} message 用户输入的消息内容
     * @param {Array} files 文件列表
     * @param {Object} params 可选参数，包含 labels 和 currentBusinessType
     */
    const sendMessage = async (message, files, params = null) => {
        if (!token.value) return;
        disconnectAllConnections();
        // 添加用户消息到对话列表，同时传递文件信息，showFiles 默认为 true（手动发送时显示文件）
        DialogueService.addUserQuestion(message, files, true);

        // 如果 dialogueId 和 messageId 已经存在，说明已经在 createSessionList 中设置过了，不需要再次调用
        if (!sessionStore.dialogueId || !sessionStore.messageId) {
            await sessionStore.setDialogIdMessageId(message);
        }

        // 准备消息内容，优先使用传入的 params，其次使用 pendingParams，最后使用当前状态的值
        const pendingParams = params || sessionStore.pendingParams;
        const labels = pendingParams?.labels ?? senderInfo?.headTitle ?? '';
        const currentBusinessTypeValue = pendingParams?.currentBusinessType ?? currentBusinessType?.value ?? '';

        let option = {
            dialogueId: sessionStore.dialogueId,
            messageId: sessionStore.messageId,
            userId: userInfo.value.user_id,
            isDeepThinking: 1,
            msg: message,
            params: {
                labels: labels,
                currentBusinessType: currentBusinessTypeValue,
            },
        };
        // 添加文件URL（如果有）
        option = appendFileUrlToMessage(option);

        // 处理思考过程和WebSocket连接
        handleSSEThinking(option);
        await handleWebSocket(option);
        // 清空文件列表和文件URL
        filesStore.clear();
        // 更新历史记录
        sessionStore.requestSessionList();
        inputStore.initInputContent();
        // 设置活跃连接状态
        hasActiveConnections.value = true;
    };

    /**
     * 处理WebSocket连接
     * @param {Object} option 连接选项
     * @param {string} option.userId - 用户ID
     * @param {string} option.dialogueId - 对话ID
     */
    const handleWebSocket = async option => {
        const ws = getWsInstance();

        // 准备连接参数
        const params = {
            userId: option.userId,
            dialogueId: option.dialogueId,
        };

        // 消息处理函数
        const msgHandler = message => {
            const wsMsg = message.data;

            if (wsMsg.includes('工具执行完毕')) {
                disconnectAllConnections();
                return;
            }

            try {
                const wsData = typeof wsMsg === 'string' ? JSON.parse(wsMsg) : wsMsg;
                console.log('🚀 ~ useDialogueHandler.js ~ handleWebSocket ~ wsData:', wsData);

                // 如果是call则1s之后关闭连接
                if (wsData && wsData.result && wsData.result.end === 'call') {
                    // 延迟关闭，确保消息处理完成
                    setTimeout(() => disconnectAllConnections(), 1000);
                    return;
                }

                const { messageId, stepName, showProblemRecommend, showFeedback } = wsData;

                DialogueService.addSystemResponse({
                    container: messageId,
                    components: [
                        {
                            name: stepName,
                            props: { data: wsData },
                        },
                    ],
                    answerProps: {
                        showProblemRecommend: !!showProblemRecommend,
                        showFeedback: !!showFeedback,
                    },
                });
            } catch (error) {
                console.error('❌ 解析WebSocket消息失败:', error, wsMsg);
            }
        };

        // 连接配置
        const connectOptions = {
            maxReconnectAttempts: 5, // 最大重连次数
            reconnectDelay: 3000, // 重连延迟3秒
            heartbeatIncoming: 10000, // 接收心跳间隔10秒
            heartbeatOutgoing: 10000, // 发送心跳间隔10秒
            debug: false, // 生产环境关闭调试日志
        };

        try {
            // 建立连接
            await ws.connect(wsUrl, params, msgHandler, connectOptions);

            // 等待连接就绪
            const isConnected = await waitWsConnected(10000);
            if (!isConnected) {
                console.error('❌ WebSocket连接超时/失败');
            } else {
                console.log('✅ WebSocket连接已就绪');
            }
        } catch (error) {
            console.error('❌ WebSocket连接失败:', error);
        }
    };

    /**
     * @description 优化后的SSE流式思考过程处理函数，支持中断、状态管理与组件复用
     * @param {object} option 用户消息内容
     */
    const handleSSEThinking = async option => {
        const messageId = option.messageId;
        if (!messageId) {
            console.log('未找到对话ID，不建立SSE连接');
            return;
        }

        // 终止已有的SSE请求
        const prevController = controllerMap.value.get(messageId);
        if (prevController) {
            prevController.abort();
        }

        // 初始化思考状态与内容
        processState.value = { ...processState.value, [messageId]: 0 };
        sseData.value = { ...sseData.value, [messageId]: '' };

        // 添加思考过程组件
        DialogueService.addSystemResponse({
            container: messageId,
            components: [
                {
                    name: 'thinkingProcess',
                    props: {
                        processState: computed(() => processState.value[messageId]),
                        thinkingContent: computed(() => sseData.value[messageId]),
                        isDeepThink: isDeepThink.value,
                    },
                },
            ],
        });

        // 创建新的AbortController
        const controller = new AbortController();
        controllerMap.value.set(messageId, controller);

        try {
            await fetchEventSource(replyUrl, {
                method: 'post',
                headers: {
                    'Ark-Auth': `bearer ${getToken()}`,
                    Accept: 'text/event-stream;charset=UTF-8',
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify(option),
                openWhenHidden: true,
                withCredentials: true,
                signal: controller.signal,
                onopen: async response => {
                    if (!response.ok || !response.headers.get('content-type')?.includes('text/event-stream')) {
                        console.log('SSE错误:', response.status, response.statusText);
                    }
                },
                onmessage: event => {
                    // 只处理当前控制器对应的消息
                    if (controllerMap.value.get(messageId) !== controller) return;

                    // 保持思考状态为0（思考中）
                    processState.value = { ...processState.value, [messageId]: 0 };

                    // 累积思考过程数据
                    sseData.value = {
                        ...sseData.value,
                        [messageId]: (sseData.value[messageId] || '') + event.data,
                    };
                },
                onclose: () => {
                    if (controllerMap.value.get(messageId) !== controller) return;

                    // 更新状态为1（思考完成）
                    processState.value = { ...processState.value, [messageId]: 1 };

                    // 清理控制器
                    controllerMap.value.delete(messageId);

                    // 添加结果组件
                    DialogueService.addSystemResponse({
                        container: messageId,
                        components: [
                            {
                                name: 'catalogStructuredData',
                                props: {
                                    title: '基于您的需求生成的目录',
                                },
                            },
                        ],
                    });

                    // 检查是否所有连接都已关闭
                    checkConnections();
                },
                onerror: err => {
                    console.error('SSE 错误:', err);

                    // 清理控制器
                    if (controllerMap.value.get(messageId) === controller) {
                        controllerMap.value.delete(messageId);
                    }
                    controller.abort();

                    // 检查是否所有连接都已关闭
                    checkConnections();
                },
            });
        } catch (error) {
            console.error('SSE连接异常:', error);
            if (controllerMap.value.get(messageId) === controller) {
                controllerMap.value.delete(messageId);
            }
            controller.abort();

            // 检查是否所有连接都已关闭
            checkConnections();
        }
    };

    /**
     * 检查是否还有活跃连接
     */
    const checkConnections = () => {
        // 检查是否有活跃的SSE连接
        const hasActiveSSE = controllerMap.value.size > 0;
        // 检查是否有活跃的WebSocket连接
        const ws = getWsInstance();
        const hasActiveWS = ws.getConnectionStatus();

        // 更新状态
        hasActiveConnections.value = hasActiveSSE || hasActiveWS;
    };

    /**
     * 断开所有连接
     */
    const disconnectAllConnections = () => {
        // 断开WebSocket连接
        const ws = getWsInstance();
        ws.dispose().catch(error => {
            console.warn('⚠️ 断开WebSocket连接时出现错误:', error);
        });

        // inputStore.initInputContent();
        // 将所有正在进行的消息的 processState 设置为错误状态（2）
        const allMessageIds = Array.from(controllerMap.value.keys());
        allMessageIds.forEach(messageId => {
            processState.value = { ...processState.value, [messageId]: 2 };
        });

        // 如果当前 messageId 不在 controllerMap 中，也要设置其状态
        if (sessionStore.messageId && !controllerMap.value.has(sessionStore.messageId)) {
            processState.value = { ...processState.value, [sessionStore.messageId]: 2 };
        }

        // 中止所有SSE请求
        controllerMap.value.forEach(controller => {
            try {
                controller.abort();
            } catch (error) {
                console.error('❌ 中止SSE请求失败:', error);
            }
        });

        // 清空控制器映射和SSE数据
        controllerMap.value.clear();

        hasActiveConnections.value = false;
    };
    /**
     * 处理动作回复
     * @param {string} message 用户消息
     * @param {string} messageId 消息容器ID
     */
    const handleActionReply = option => {
        replySendWs(option);
        generateDialogueMsg(option).then(res => {
            if (res.data.code !== 200) return;

            // 更新消息内容
            option.dialogueId = res.data.data.dialogueId;
            option.messageId = res.data.data.messageId;

            // 添加用户消息到对话列表，showFiles 设置为 false（被动发送时不显示文件头部气泡）
            if (option.msg) {
                DialogueService.addUserQuestion(option.msg, [], false);
            }

            // 处理第一条消息
            if (option.firstMessage) {
                option.msg = option.firstMessage;
            }

            // 添加文件URL（如果有）
            option = appendFileUrlToMessage(option);
            // 发送同步回复
            replySync(option).then(res => {
                if (res.data.code === 200) {
                    if (option.callBack) {
                        option.callBack(res.data);
                    }
                }
            });

            // 清空文件列表和文件URL
            filesStore.clear();
        });
    };

    /**
     * @description 重新发送消息并重建WebSocket连接
     * @param {Object} options 发送消息的参数
     * @param {string} mes 用户消息内容
     */
    const resendWs = async (options = {}) => {
        const {
            message,
            msg,
            files = [],
            actionCode = 'serviceCreateAction',
            onSuccess,
            onError,
            deepThinking = false,
            entity = {},
            params = {},
            ...otherOptions
        } = options; //默认参数示例
        try {
            // 添加用户消息到对话列表，showFiles 设置为 false（被动发送时不显示文件头部气泡）
            filesStore.clear();

            DialogueService.addUserQuestion(message, files, false);
            // 更新会话ID和消息ID
            await sessionStore.setDialogIdMessageId(message, params);

            // 构建WebSocket连接参数
            const wsOptions = {
                ...otherOptions,
                dialogueId: sessionStore.dialogueId,
                messageId: sessionStore.messageId,
                userId: userInfo.value.user_id,
                actionCode,
                msg: message || msg,
                isDeepThinking: deepThinking ? 1 : 0,
                entity,
                params,
            };
            // 如果包含思考过程，处理SSE思考流程
            if (deepThinking) {
                await handleSSEThinking(deepThinking);
            }

            // 断开现有连接并重建WebSocket连接
            await replySendWs(wsOptions);
            console.log('🔵 [resendWs] 步骤6完成: replySendWs 执行成功');

            const { data: res } = await reply(wsOptions);
            console.log('🔵 [resendWs] 步骤7完成: reply 接口调用成功', res);

            onSuccess?.(res);
        } catch (error) {
            console.error('resendWs 执行失败:', error);
            hasActiveConnections.value = false;
            onError?.(error);
        }
    };
    /**
     * 处理动作回复-有返回
     * @param {string} message 用户消息
     * @param {string} messageId 消息容器ID
     */
    const handleActionReplyAsync = async option => {
        // 添加文件URL（如果有）
        option = appendFileUrlToMessage(option);

        const { data: res } = await reply(option);
        return res;
    };

    /**
     * 发送回复并建立WebSocket连接
     * @returns {Promise} 请求响应
     * @param option
     */
    async function replySendWs(option) {
        try {
            // 建立WebSocket连接
            await handleWebSocket(option);
        } catch (error) {
            console.error('❌ [replySendWs] WebSocket连接建立失败:', error);
            throw error;
        }
    }

    return {
        sendMessage,
        replySendWs,
        handleActionReply,
        handleActionReplyAsync,
        handleWebSocket,
        disconnectAllConnections,
        checkConnections,
        resendWs,
    };
});
