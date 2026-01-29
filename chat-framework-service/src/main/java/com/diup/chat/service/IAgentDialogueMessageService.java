package com.diup.chat.service;

import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.pojo.entity.AgentDialogueMessage;
import com.diup.chat.pojo.vo.ReplyMessageCarrier;
import org.springblade.core.mp.base.BaseService;

import java.util.List;

/**
 * @author lhj
 * @date 2025年03月21日 08:55:11
 * @describe 对话信息服务接口
 */
public interface IAgentDialogueMessageService extends BaseService<AgentDialogueMessage> {
    /**
     * 异步保存回复消息
     * @param replyMessageCarrier 回复消息载体
     */
    void saveReplyMessageAsync(ReplyMessageCarrier replyMessageCarrier);

    /**
     * 创建空消息
     * @param receiveMsgDTO 接收消息数据传输对象
     * @return 返回创建的消息ID
     */
    Long creatEmptyMessage(ReceiveMsgDTO receiveMsgDTO);

    /**
     * 异步保存接收消息
     * @param receiveMsgDTO 接收消息数据传输对象
     */
    void saveReceiveMessageAsync(ReceiveMsgDTO receiveMsgDTO);

    /**
     * 更新消息状态
     * @param messageId 消息ID
     * @param status 消息状态
     */
    void updateMessageStatus(String messageId, String status);

    /**
     * 根据消息ID获取消息列表
     * @param messageId 消息ID
     * @return 返回消息列表
     */
    List<AgentDialogueMessage> listByMessageId(Long messageId);

    /**
     * 根据前一条消息ID查询消息
     * @param preMessageId 前一条消息ID
     * @return 返回查询到的消息对象
     */
    AgentDialogueMessage selectByPreMessage(Long preMessageId);
}
