import { defineStore } from 'pinia';
import { useUserStore } from './user';
import { generateDialogueMsg } from '@/api/chat/dialogue/index.js';
// 移除这里的导入，避免循环依赖
import { getSessionList, getHistoryList, deleteHistory, updateHistory } from '@/api/chat/dialogue/index.js';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';
import { useDialogueHandler } from '@/components/chat/dialogue/hooks/useDialogueHandler';
import { useFilesStore } from '@/components/chat/dialogue/store/modules/files';
import { senderInfo, currentBusinessType } from '@/components/chat/dialogue/store/input';
export const useSessionStore = defineStore('session', () => {
    const router = useRouter();
    const userStore = useUserStore();
    const inputStore = useDialogInput();
    const rightPanelStore = useRightPanelStore();
    const filesStore = useFilesStore();
    const { disconnectAllConnections } = useDialogueHandler();

    //高亮的历史记录
    const active = ref('');
    // 历史记录列表
    const sessionList = ref([]);
    // 当前选中的会话ID
    const dialogueId = ref(null);
    // 当前选中的会话消息ID
    const messageId = ref(null);
    // 当前选中的会话消息列表
    const messageList = ref([]);
    // 当前选中的会话信息
    const currentSession = ref({});

    const isThinking = ref(true); // 系统是否已经拿到渲染内容

    // 设置当前会话
    const setCurrentSession = session => {
        currentSession.value = session;
    };
    const setIsThinking = session => {
        isThinking.value = session;
    };
    const pendingMessage = ref('');
    const pendingFiles = ref([]); // 保存待发送的文件列表
    const pendingParams = ref(null); // 保存待发送的 params（labels 和 currentBusinessType）
    /**
     * 设置待发送的消息和文件草稿信息 避免被清空
     * @param {string} message 消息内容
     * @param {Array} files 文件列表
     * @param {Object} params 参数
     */
    const setPendingMessage = (message, files = [], params = null) => {
        pendingMessage.value = message;
        pendingFiles.value = files || []; // 保存文件列表
        // 如果没有传递 params，则从当前状态获取
        pendingParams.value = params || {
            labels: senderInfo.headTitle || '',
            currentBusinessType: currentBusinessType.value || '',
        };
    };

    const getPendingMessage = () => {
        const message = pendingMessage.value;
        const files = pendingFiles.value; // 获取文件列表
        const params = pendingParams.value; // 获取 params
        pendingMessage.value = ''; // 获取后清空
        pendingFiles.value = []; // 获取后清空文件列表
        pendingParams.value = null; // 获取后清空 params
        return { message, files, params }; // 返回消息、文件列表和 params
    };
    const setDialogueId = id => {
        dialogueId.value = id;
    };
    const setActive = id => {
        active.value = id;
    };
    const setMessageId = id => {
        messageId.value = id;
    };
    const setCurrentMessageList = list => {
        messageList.value = list;
    };

    // 会议ID对应-本地保存聊天记录 map对象
    // const chatMap = ref({});
    // const setChatMap = (id, data) => {
    //     chatMap.value[id] = data;
    // };
    // 获取当前会话的聊天记录
    const requestChatList = async sessionId => {
        // 如果没有 token 则不查询聊天记录
        if (!userStore.token) return;
        // 切换历史记录时，先断开所有连接
        disconnectAllConnections();

        console.log(sessionId, 'sessionId');
        try {
            const { content: data } = await getSessionList({ dialogueId: sessionId });
            // 请求聊天记录后，赋值回显
            // setCurrentMessageList(chatMap.value[`${sessionId}`]);
            setCurrentMessageList(data);
        } catch (error) {
            console.error('getChatList:', error);
        }
    };
    // 创建新对话（按钮点击）
    const createSessionBtn = async path => {
        // 先断开之前的WebSocket连接
        disconnectAllConnections();
        // 关闭右侧面板
        rightPanelStore.hideRightPanel();
        clearSession();
        inputStore.initInputContent();
        const targetRoute = path ? { name: path } : { name: 'chat' };
        router.replace(targetRoute).catch(error => {
            // 路由跳转错误处理
        });
    };
    function clearSession() {
        messageList.value = [];
        dialogueId.value = null;
        messageId.value = null;
        currentSession.value = null;
    }
    // 获取会话列表
    const requestSessionList = async day => {
        try {
            if (!userStore.token) return;
            // 如果没有 token 则不查询聊天记录
            const { data, code } = await getHistoryList(day);
            sessionList.value = data;
        } catch {}
        1;
    };
    /**
     * @description 设置对话ID和消息ID
     * @param {string} message 消息内容
     */
    /**
     * @description 设置对话ID和消息ID，并根据需要重连WebSocket
     * @param {string} message - 消息内容
     * @param {Object|null} rsdata - 可选，重连WebSocket时需要传递的数据
     */
    const setDialogIdMessageId = async (message, rsdata = null) => {
        try {
            // 获取 labels 和 currentBusinessType，优先使用 rsdata 中的值
            const labels = rsdata?.labels ?? senderInfo.headTitle ?? '';
            const currentBusinessTypeValue = rsdata?.currentBusinessType ?? currentBusinessType.value ?? '';

            const params = {
                dialogueId: dialogueId.value,
                msg: message,
                fileUrl: filesStore.fileListUrl,
                params: {
                    fileUrl: filesStore.fileListUrl,
                    fileName: filesStore.filesList.map(item => item.name).join(','),
                    labels,
                    currentBusinessType: currentBusinessTypeValue,
                    // 如果 rsdata 存在，展开其他属性（但 labels 和 currentBusinessType 已优先设置）
                    ...(rsdata || {}),
                },
            };

            // 确保 labels 和 currentBusinessType 不被覆盖
            params.params.labels = labels;
            params.params.currentBusinessType = currentBusinessTypeValue;

            // 调用生成对话消息接口
            const { data: res } = await generateDialogueMsg(params);
            const { dialogueId: newDialogueId, messageId: newMessageId } = res.data;
            dialogueId.value = newDialogueId;
            messageId.value = newMessageId;
        } catch (error) {
            console.error('setDialogIdMessageId错误:', error);
        }
    };
    // 发送消息后创建新会话
    const createSessionList = async message => {
        try {
            // 只清空消息列表，不清空 dialogueId 和 messageId

            messageList.value = [];
            currentSession.value = null;
            const files = filesStore.filesList;

            // 准备 params 参数，包含 labels 和 currentBusinessType
            const paramsData = {
                labels: senderInfo.headTitle || '',
                currentBusinessType: currentBusinessType.value || '',
            };

            // 确保先获取对话ID和消息ID
            if (!dialogueId.value) {
                await setDialogIdMessageId(message, paramsData);
            }

            // 确保异步操作完成后再跳转
            await router.replace({
                name: 'chatWithId',
                params: { id: dialogueId.value },
            });
        } catch (error) {
            console.error('createSessionList错误:', error);
        }
    };

    // 加载更多会话（供组件调用）
    const loadMoreSessions = async () => {};

    // 更新会话（供组件调用）
    const updateSession = async (id, title) => {
        try {
            await updateHistory({
                id,
                dialogueName: title,
            });

            // 刷新列表数据
            await requestSessionList();
            if (active.value === id) {
                setCurrentSession({
                    ...currentSession.value,
                    title,
                });
            }
        } catch (error) {
            console.error('updateSession错误:', error);
        }
    };

    // 删除会话（供组件调用）
    const deleteSessions = async id => {
        try {
            await deleteHistory({ dialogueId: id });
            // 刷新列表数据

            await requestSessionList();
        } catch (error) {
            console.error('deleteSessions错误:', error);
        }
    };
    return {
        // 会话ID和消息ID
        dialogueId,
        messageId,
        messageList,
        setCurrentMessageList,
        // 当前选中的会话
        currentSession,
        // 设置当前会话
        setCurrentSession,
        createSessionBtn,
        createSessionList,
        requestSessionList,
        loadMoreSessions,
        updateSession,
        deleteSessions,
        requestChatList,
        setDialogueId,
        // 暴露chatMap给组件使用
        sessionList,
        clearSession,
        setDialogIdMessageId,
        setMessageId,
        setActive,
        active,
        setIsThinking,
        isThinking,
        setPendingMessage,
        getPendingMessage,
        pendingParams,
    };
});
