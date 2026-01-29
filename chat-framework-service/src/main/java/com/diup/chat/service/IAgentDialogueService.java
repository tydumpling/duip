package com.diup.chat.service;

import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.pojo.entity.AgentDialogue;
import org.springblade.core.mp.base.BaseService;

/**
 * @author lhj
 * @date 2025年03月21日 08:55:11
 * @describe 对话信息服务接口
 */
public interface IAgentDialogueService extends BaseService<AgentDialogue> {
    /**
     * 保存代理对话记录
     * @param receiveMsgDTO 接收消息数据传输对象
     * @return 返回保存的对话ID
     */
    Long saveAgentDialogue(ReceiveMsgDTO receiveMsgDTO);
}
