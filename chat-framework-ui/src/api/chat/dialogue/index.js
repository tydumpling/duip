import request from '@/axios';
import { useUserStore } from '@/components/chat/dialogue/store/modules/user';
export const reply = async res => {
    /**
     * @description
     * dialogueId: Long — 所属会话ID
     * msg: String — 接收的消息文本（用户输入内容）
     * messageId: Long — 回复消息ID（关联正在创建或更新的消息）
     * userId: Long — 用户ID（注意：控制器会优先用当前登录用户覆盖）
     * agentCode: String — 智能体编码
     * sceneCode: String — 场景编码
     * actionCode: String — 动作编码
     * isDeepThinking: String — 是否深度思考（标识）
     * entity: Map<String, Object> — 业务实体（键值对形式）
     * params: Map<String, Object> — 当前参数（键值对形式）
     */
    const { dialogueId, msg, messageId, userId, agentCode, sceneCode, actionCode, isDeepThinking, entity, params } =
        res;
    const userStore = useUserStore();
    const { data, code } = await request({
        url: '/com-diup-chat/noauth/dialogue/reply',
        method: 'post',
        //添加userId

        data: {
            ...res,
            userId: userStore.userInfo?.user_id || '',
        },
    });
    return data;
};
export const createTable = async res => {
    return request({
        url: '/data-component-aggregation/collectTask/createTable',
        method: 'post',
        data: res,
    });
};

export const replySync = res => {
    return request({
        url: '/com-diup-chat/noauth/dialogue/reply',
        method: 'post',
        data: res,
    });
};

export const generateDialogueMsg = res => {
    return request({
        url: '/com-diup-chat/noauth/dialogue/generateDialogueMsg',
        method: 'post',
        data: res,
    });
};
export const uploadFile = async res => {
    const { data, code } = await request({
        url: '/com-diup-chat/noauth/data/file/upload',
        method: 'post',
        headers: {
            'Content-Type': 'multipart/form-data',
        },
        meta: {
            isSerialize: false,
        },
        data: res,
    });
    return data;
};
// 会话详情
export const getSessionList = async res => {
    const {
        data: { data },
        code,
    } = await request({
        url: '/com-diup-chat/history/dialogue',
        method: 'get',
        params: res,
    });
    return data;
};
// 历史记录列表
export const getHistoryList = async res => {
    const {
        data: { data },
        code,
    } = await request({
        url: '/com-diup-chat/history/list',
        method: 'get',
        params: res,
    });
    return { data, code };
};

// 修改历史记录
export const updateHistory = async res => {
    const {
        data: { data },
        code,
    } = await request({
        url: '/com-diup-chat/history/update',
        method: 'post',
        data: res,
    });
    return { data, code };
};

// 删除历史记录
export const deleteHistory = async res => {
    const {
        data: { data },
        code,
    } = await request({
        url: '/com-diup-chat/history/delete',
        method: 'get',
        params: res,
    });
    return { data, code };
};
// 对话-标签查询
export const getLabels = async res => {
    const {
        data: { data },
        code,
    } = await request({
        url: '/com-diup-chat/intent/getLabels',
        method: 'post',
        data: res,
    });
    return data;
};
export const updateMessage = async res => {
    const {
        data: { data },
        code,
    } = await request({
        url: '/com-diup-chat/history/updateMessage',
        method: 'post',
        data: res,
    });
    return { data, code };
};
