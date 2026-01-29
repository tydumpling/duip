package com.diup.chat.factory;

import cn.hutool.extra.spring.SpringUtil;
import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import org.springblade.core.tool.utils.StringUtil;

/**
 * @author lhj
 * @date 2025年03月05日 17:41:27
 * @describe 回复工厂
 */
public class ReplyFactory {

    private ReplyFactory() {
        //构造方法
    }

    /**
     * 根据发送的消息对象获取对应的回复工厂
     *
     * @param receiveMsgDTO 发送的消息对象
     * @return 对应的回复工厂实例
     */
    // 静态工厂方法，根据消息内容类型返回不同的工厂实例
    public static AbstractReplyFactory getFactory(ReceiveMsgDTO receiveMsgDTO) {
        // 获取消息中的动作码
        String actionCode = receiveMsgDTO.getActionCode();
        // 获取消息中的深度思考标识
        String isDeepThinking = receiveMsgDTO.getIsDeepThinking();
        // 如果动作码不为空，则返回动作回复工厂
        if (StringUtil.isNotBlank(actionCode)) {
            // 从Spring容器中获取动作回复工厂Bean
            ActionReplyFactory actionReplyFactory = SpringUtil.getBean("actionReplyFactory");
            // 设置消息对象并返回动作回复工厂实例
            return actionReplyFactory.setReceiveMsgDTO(receiveMsgDTO);
        // 如果深度思考标识不为空，则返回工具回复工厂
        } else if (StringUtil.isNotBlank(isDeepThinking)) {
            // 从Spring容器中获取工具回复工厂Bean
            ToolReplyFactory toolReplyFactory = SpringUtil.getBean("toolReplyFactory");
            // 设置消息对象并返回工具回复工厂实例
            return toolReplyFactory.setReceiveMsgDTO(receiveMsgDTO);
        // 否则返回消息回复工厂
        } else {
            // 从Spring容器中获取消息回复工厂Bean
            MsgReplyFactory msgReplyFactory = SpringUtil.getBean("msgReplyFactory");
            // 设置消息对象并返回消息回复工厂实例
            return msgReplyFactory.setReceiveMsgDTO(receiveMsgDTO);
        }
    }
}
