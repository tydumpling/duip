package com.diup.chat.service.impl;

import com.diup.chat.dao.AgentTaskGenOrderMapper;
import com.diup.chat.pojo.entity.AgentTaskGenOrder;
import com.diup.chat.service.IAgentTaskGenOrderService;
import org.springblade.core.mp.base.BaseServiceImpl;
import org.springframework.stereotype.Service;

/**
 * @author liuxu
 * @date 2025/7/30
 * @description 智能体任务生成顺序服务实现类，用于处理与任务生成顺序相关的操作
 */
@Service
// 继承BaseServiceImpl基类，实现IAgentTaskGenOrderService接口
public class AgentTaskGenOrderServiceImpl extends BaseServiceImpl<AgentTaskGenOrderMapper, AgentTaskGenOrder> implements IAgentTaskGenOrderService {
    // 当前类继承自BaseServiceImpl，已经具备基本的增删改查功能，无需额外实现
}
