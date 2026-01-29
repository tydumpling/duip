package com.diup.chat.service;

import com.diup.chat.pojo.entity.AgentDialogueTaskNode;
import org.springblade.core.mp.base.BaseService;

/**
 * @author lhj
 * @date 2025年03月21日 08:55:11
 * @describe 对话任务节点信息服务接口
 */
public interface IAgentDialogueTaskNodeService extends BaseService<AgentDialogueTaskNode> {

    /**
     * 获取任务节点下一个排序值
     * @param messageId 消息ID
     * @return 返回下一个排序值
     */
    Integer getTaskNodeNextOrder(Long messageId);

    /**
     * 保存节点消息
     * @param agentDialogueTaskNode 对话任务节点实体
     * @return 返回保存的节点ID
     */
    Long saveNodeMsg(AgentDialogueTaskNode agentDialogueTaskNode);
}
