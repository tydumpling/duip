package com.diup.chat.service.impl;

import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.service.IReplyService;
import com.diup.chat.pojo.vo.ReplyMessageCarrier;
import com.diup.chat.pojo.vo.TextReplyMessageVO;
import org.springframework.stereotype.Service;

/**
 * 默认回复
 * @Description 默认回复
 * @ClassName CreateProjectReplyImpl
 * @Author pc
 * @Data 2024/1/12 18:08
 */
@Service
// 实现IReplyService接口，提供默认的回复处理功能
public class DefaultReplyServiceImpl implements IReplyService {


    /**
     * 根据发送的消息对象返回回复内容
     *
     * @param receiveMsgDTO 发送的消息对象
     * @return 包含回复内容的JSONArray对象
     */
    @Override
    public ReplyMessageCarrier reply(ReceiveMsgDTO receiveMsgDTO) {
        // 获取发送的消息内容
        String msg = receiveMsgDTO.getMsg();
        // 创建文本回复消息对象，使用建造者模式设置文本内容
        TextReplyMessageVO textReplyMessageVO = TextReplyMessageVO.builder().text(msg).build();
        // 使用ReplyMessageCarrier封装回复消息并返回
        return ReplyMessageCarrier.replyMessage(textReplyMessageVO);
    }

    /**
     * 阻塞式回复消息生成方法
     *
     * @param receiveMsgDTO 接收到的消息DTO对象
     * @return 回复消息载体，当前实现返回null
     */
    @Override
    public ReplyMessageCarrier replyBlocking(ReceiveMsgDTO receiveMsgDTO) {
        // 当前实现直接返回null，表示不支持阻塞式回复
        return null;
    }

    /**
     * 流式回复消息生成方法
     *
     * @param receiveMsgDTO 接收到的消息DTO对象
     * @return 回复消息载体，当前实现返回null
     */
    @Override
    public ReplyMessageCarrier replyStreaming(ReceiveMsgDTO receiveMsgDTO) {
        // 当前实现直接返回null，表示不支持流式回复
        return null;
    }


}
