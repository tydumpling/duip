package com.diup.chat.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.diup.chat.pojo.entity.AgentDialogueTaskNode;
import org.apache.ibatis.annotations.Param;

/**
 * 会话消息表 Mapper 接口
 *
 * @author lhj
 * @since 2025-03-21
 */
public interface AgentDialogueTaskNodeMapper extends BaseMapper<AgentDialogueTaskNode> {

    /**
     * 获取指定消息ID的下一个任务节点顺序值
     *
     * 该方法用于获取某个消息ID下任务节点的下一个顺序编号，
     * 通常用于确保任务节点按正确的顺序排列。
     *
     * @param messageId 消息ID
     * @return 下一个任务节点的顺序值，如果不存在则可能返回null
     *
     * 使用示例:
     *
     * 示例1: 获取下一个任务节点顺序值
     * {@code
     * AgentDialogueTaskNodeMapper mapper = // 获取mapper实例
     * Long messageId = 12345L;
     * Integer nextOrder = mapper.getTaskNodeNextOrder(messageId);
     * if (nextOrder != null) {
     *     // 使用nextOrder进行后续操作
     * }
     * }
     *
     * 示例2: 在业务逻辑中使用
     * {@code
     * @Service
     * public class SomeService {
     *
     *     @Autowired
     *     private AgentDialogueTaskNodeMapper agentDialogueTaskNodeMapper;
     *
     *     public void processTaskNode(Long messageId) {
     *         Integer nextOrder = agentDialogueTaskNodeMapper.getTaskNodeNextOrder(messageId);
     *         // 根据nextOrder执行相应逻辑
     *     }
     * }
     * }
     */
    Integer getTaskNodeNextOrder(@Param("messageId") Long messageId);
}
