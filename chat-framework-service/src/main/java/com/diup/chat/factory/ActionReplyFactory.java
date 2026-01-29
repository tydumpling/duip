package com.diup.chat.factory;

import cn.hutool.extra.spring.SpringUtil;
import com.diup.chat.pojo.dto.ActionDTO;
import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.registry.ActionHandleSelector;
import com.diup.chat.service.IReplyService;
import lombok.Getter;
import org.springframework.stereotype.Component;



/**
 * @author lhj
 * @date 2025年03月01日 10:42:12
 * @describe 动作回复工厂
 */
@Getter
@Component
public class ActionReplyFactory extends AbstractReplyFactory{

    private ReceiveMsgDTO receiveMsgDTO;

    /**
     * 设置发送的消息对象
     *
     * @param receiveMsgDTO 发送的消息对象
     * @return 返回ActionReplyFactory实例，支持链式调用
     */
    // 提供链式调用方式设置消息对象
    public ActionReplyFactory setReceiveMsgDTO(ReceiveMsgDTO receiveMsgDTO) {
        // 将传入的消息对象赋值给当前实例变量
        this.receiveMsgDTO = receiveMsgDTO;
        // 返回当前实例以支持链式调用
        return this;
    }

    /**
     * 根据发送的消息对象获取对应的回复服务实现类
     *
     * @param receiveMsgDTO 发送的消息对象，包含场景代码、动作代码等信息
     * @return 对应的回复服务实现类实例
     */
    // 实现抽象方法，根据消息对象获取相应的回复服务
    @Override
    public IReplyService getReplyService(ReceiveMsgDTO receiveMsgDTO) {
        // 通过动作码选择对应的动作处理器
        ActionDTO selectAction = ActionHandleSelector.select(receiveMsgDTO.getActionCode());
        // 从Spring容器中获取对应的动作处理器Bean并返回
        return SpringUtil.getBean(selectAction.getActionHandler());
    }


}
