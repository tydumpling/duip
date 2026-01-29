package com.diup.chat.factory;


import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.service.IReplyService;

/**
 * @author lhj
 * @date 2025年03月05日 17:39:23
 * @describe 抽象回复工厂
 */
public abstract class AbstractReplyFactory {
    // 定义抽象方法，用于获取回复服务实例
    public abstract IReplyService getReplyService(ReceiveMsgDTO receiveMsgDTO);
}
