package com.diup.chat.service.impl;

import com.diup.chat.annotation.UpdateMessage;
import com.diup.chat.dao.AgentDialogueTaskNodeMapper;
import com.diup.chat.pojo.entity.AgentDialogueTaskNode;
import com.diup.chat.service.IAgentDialogueTaskNodeService;
import org.springblade.core.mp.base.BaseServiceImpl;
import org.springblade.core.secure.BladeUser;
import org.springblade.core.secure.utils.AuthUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import static cn.hutool.core.date.DateTime.now;

/**
 * @author lhj
 * @date 2025年03月21日 09:13:21
 * @describe 智能体对话任务节点服务实现类，用于处理与对话任务节点相关的各种操作
 */
@Service
// 继承BaseServiceImpl基类，实现IAgentDialogueTaskNodeService接口
public class AgentDialogueTaskNodeServiceImpl extends BaseServiceImpl<AgentDialogueTaskNodeMapper, AgentDialogueTaskNode> implements IAgentDialogueTaskNodeService {

    /**
     * 智能体对话任务节点Mapper，用于访问数据库中的任务节点信息
     */
    @Autowired
    private AgentDialogueTaskNodeMapper agentDialogueTaskNodeMapper;

    /**
     * 获取任务节点的下一个顺序编号。
     *
     * @param messageId 消息ID
     * @return 返回任务节点的下一个顺序编号
     */
    @Override
    public Integer getTaskNodeNextOrder(Long messageId) {
        // 调用Mapper方法获取任务节点的下一个顺序编号
        return agentDialogueTaskNodeMapper.getTaskNodeNextOrder(messageId);
    }

    /**
     * 保存节点消息。
     *
     * 如果当前用户已登录，则设置节点消息的创建者和更新者为当前用户ID，并设置创建时间和更新时间为当前时间。
     * 将节点消息的状态设置为已启用，删除标志设置为未删除。
     * 调用数据库映射器的insert方法将节点消息插入数据库。
     * 如果插入成功，则返回节点消息的消息ID；否则返回null。
     *
     * @param agentDialogueTaskNode 要保存的节点消息对象
     * @return 返回节点消息的消息ID或null
     */
    @Override
    @UpdateMessage
    public Long saveNodeMsg(AgentDialogueTaskNode agentDialogueTaskNode) {
        // 获取当前登录用户信息
        BladeUser bladeUser = AuthUtil.getUser();
        // 如果用户已登录
        if (bladeUser != null) {
            // 设置节点消息的创建者为当前用户ID
            agentDialogueTaskNode.setCreateUser(bladeUser.getUserId());
            // 设置节点消息的更新者为当前用户ID
            agentDialogueTaskNode.setUpdateUser(bladeUser.getUserId());
        }
        // 设置节点消息的创建时间为当前时间
        agentDialogueTaskNode.setCreateTime(now());
        // 设置节点消息的更新时间为当前时间
        agentDialogueTaskNode.setUpdateTime(now());
        // 设置节点消息状态为已启用(1表示启用)
        agentDialogueTaskNode.setStatus(1);
        // 设置节点消息删除标志为未删除(0表示未删除)
        agentDialogueTaskNode.setIsDeleted(0);
        // 调用Mapper的insert方法将节点消息插入数据库
        int insert = agentDialogueTaskNodeMapper.insert(agentDialogueTaskNode);
        // 如果插入成功
        if (insert > 0) {
            // 返回节点消息的消息ID
            return agentDialogueTaskNode.getMessageId();
        } else {
            // 插入失败，返回null
            return null;
        }
    }
}
