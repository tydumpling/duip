package com.diup.chat.factory;

import cn.hutool.extra.spring.SpringUtil;
import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.service.IReplyService;
import com.diup.chat.service.impl.DefaultReplyServiceImpl;
import com.diup.component.common.props.DifyWorkflowProperties;
import jakarta.annotation.Resource;
import lombok.Getter;
import org.springframework.stereotype.Component;



/**
 * @author lhj
 * @date 2025年03月01日 10:42:12
 * @describe 消息回复工厂
 */
@Component
public class MsgReplyFactory extends AbstractReplyFactory {
    @Resource
    private DifyWorkflowProperties difyWorkflowProperties;
    @Getter
    private ReceiveMsgDTO receiveMsgDTO;


    /**
     * 设置接收到的消息DTO。
     *
     * @param receiveMsgDTO 接收到的消息DTO对象
     * @return 返回MsgReplyFactory对象本身，以便于链式调用
     */
    // 提供链式调用方式设置接收消息对象
    public MsgReplyFactory setReceiveMsgDTO(ReceiveMsgDTO receiveMsgDTO) {
        // 将传入的消息对象赋值给当前实例变量
        this.receiveMsgDTO = receiveMsgDTO;
        // 返回当前实例以支持链式调用
        return this;
    }

    /**
     * 根据接收到的消息DTO获取回复服务实现。
     *
     * @param receiveMsgDTO 接收到的消息DTO对象
     * @return 返回回复服务的实现类实例
     */
    // 实现抽象方法，返回默认的回复服务实现
    @Override
    public IReplyService getReplyService(ReceiveMsgDTO receiveMsgDTO) {
        // 从Spring容器中获取默认回复服务实现类的Bean并返回
        return SpringUtil.getBean(DefaultReplyServiceImpl.class);
    }

}
