package com.diup.chat.service;

import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.pojo.vo.ReplyMessageCarrier;

/**
 * @author lhj
 * @date 2025年03月05日 09:41:12
 * @describe 回复分发服务
 */
public interface IReplyService {
    /**
     * 回复分发
     * @param receiveMsgDTO 接收消息数据传输对象
     * @return 返回回复消息载体
     */
    ReplyMessageCarrier reply(ReceiveMsgDTO receiveMsgDTO);    /**
     * 回复分发（阻塞模式）
     * @param receiveMsgDTO 接收消息数据传输对象
     * @return 返回回复消息载体
     */
    ReplyMessageCarrier replyBlocking(ReceiveMsgDTO receiveMsgDTO) ;    /**
     * 回复分发（流式模式）
     * @param receiveMsgDTO 接收消息数据传输对象
     * @return 返回回复消息载体
     */
    ReplyMessageCarrier replyStreaming(ReceiveMsgDTO receiveMsgDTO);

}
