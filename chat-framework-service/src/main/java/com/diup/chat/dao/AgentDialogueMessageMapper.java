package com.diup.chat.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.diup.chat.pojo.entity.AgentDialogueMessage;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 会话消息表 Mapper 接口
 *
 * @author lhj
 * @since 2025-03-21
 */
public interface AgentDialogueMessageMapper extends BaseMapper<AgentDialogueMessage> {

    /**
     * 获取指定对话ID的下一个消息顺序值
     *
     * 该方法用于获取某个对话ID下消息的下一个顺序编号，
     * 通常用于确保消息按正确的顺序排列。
     *
     * @param dialogueId 对话ID
     * @return 下一个消息的顺序值，如果不存在则可能返回null
     *
     * 使用示例:
     *
     * 示例1: 获取下一个消息顺序值
     * {@code
     * AgentDialogueMessageMapper mapper = // 获取mapper实例
     * Long dialogueId = 12345L;
     * Integer nextOrder = mapper.getMessageNextOrder(dialogueId);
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
     *     private AgentDialogueMessageMapper agentDialogueMessageMapper;
     *
     *     public void processMessageOrder(Long dialogueId) {
     *         Integer nextOrder = agentDialogueMessageMapper.getMessageNextOrder(dialogueId);
     *         // 根据nextOrder执行相应逻辑
     *     }
     * }
     * }
     */
    Integer getMessageNextOrder(@Param("dialogueId") Long dialogueId);

    /**
     * 根据对话ID按顺序列出所有消息
     *
     * 该方法用于查询指定对话ID下的所有消息，并按顺序排列，
     * 通常用于获取完整的对话历史记录。
     *
     * @param dialogueId 对话ID
     * @return 指定对话ID下的所有消息列表
     *
     * 使用示例:
     *
     * 示例1: 获取对话的所有消息
     * {@code
     * AgentDialogueMessageMapper mapper = // 获取mapper实例
     * Long dialogueId = 12345L;
     * List<AgentDialogueMessage> messages = mapper.listByOrder(dialogueId);
     * for (AgentDialogueMessage message : messages) {
     *     // 处理每条消息
     * }
     * }
     *
     * 示例2: 在业务逻辑中使用
     * {@code
     * @Service
     * public class SomeService {
     *
     *     @Autowired
     *     private AgentDialogueMessageMapper agentDialogueMessageMapper;
     *
     *     public List<AgentDialogueMessage> getDialogueHistory(Long dialogueId) {
     *         return agentDialogueMessageMapper.listByOrder(dialogueId);
     *     }
     * }
     * }
     */
    List<AgentDialogueMessage> listByOrder(@Param("dialogueId")  Long dialogueId);

    /**
     * 根据消息ID列出所有相关消息
     *
     * 该方法用于查询与指定消息ID相关的所有消息，
     * 通常用于获取与特定消息关联的完整消息链。
     *
     * @param messageId 消息ID
     * @return 与指定消息ID相关的所有消息列表
     *
     * 使用示例:
     *
     * 示例1: 获取相关消息
     * {@code
     * AgentDialogueMessageMapper mapper = // 获取mapper实例
     * Long messageId = 12345L;
     * List<AgentDialogueMessage> relatedMessages = mapper.listByMessageId(messageId);
     * for (AgentDialogueMessage message : relatedMessages) {
     *     // 处理每条相关消息
     * }
     * }
     *
     * 示例2: 在业务逻辑中使用
     * {@code
     * @Service
     * public class SomeService {
     *
     *     @Autowired
     *     private AgentDialogueMessageMapper agentDialogueMessageMapper;
     *
     *     public List<AgentDialogueMessage> getRelatedMessages(Long messageId) {
     *         return agentDialogueMessageMapper.listByMessageId(messageId);
     *     }
     * }
     * }
     */
    List<AgentDialogueMessage> listByMessageId(@Param("messageId")  Long messageId);

    /**
     * 更新消息状态
     *
     * 该方法用于更新指定消息的状态，
     * 通常用于标记消息为已读、处理中、已完成等状态。
     *
     * @param messageId 消息ID
     * @param status 新的状态值
     *
     * 使用示例:
     *
     * 示例1: 更新消息状态
     * {@code
     * AgentDialogueMessageMapper mapper = // 获取mapper实例
     * String messageId = "12345";
     * String status = "processed";
     * mapper.updateMessageStatus(messageId, status);
     * }
     *
     * 示例2: 在业务逻辑中使用
     * {@code
     * @Service
     * public class SomeService {
     *
     *     @Autowired
     *     private AgentDialogueMessageMapper agentDialogueMessageMapper;
     *
     *     public void markMessageAsProcessed(String messageId) {
     *         agentDialogueMessageMapper.updateMessageStatus(messageId, "processed");
     *     }
     * }
     * }
     */
    void updateMessageStatus(@Param("messageId") String messageId,@Param("status") String status);

    /**
     * 根据前置消息ID查询消息
     *
     * 该方法用于根据前置消息ID查询对应的消息记录，
     * 通常用于构建消息链或查找回复关系。
     *
     * @param preMessageId 前置消息ID
     * @return 与前置消息ID匹配的消息对象，如果不存在则返回null
     *
     * 使用示例:
     *
     * 示例1: 查询前置消息
     * {@code
     * AgentDialogueMessageMapper mapper = // 获取mapper实例
     * Long preMessageId = 12345L;
     * AgentDialogueMessage message = mapper.selectByPreMessage(preMessageId);
     * if (message != null) {
     *     // 处理找到的消息
     * }
     * }
     *
     * 示例2: 在业务逻辑中使用
     * {@code
     * @Service
     * public class SomeService {
     *
     *     @Autowired
     *     private AgentDialogueMessageMapper agentDialogueMessageMapper;
     *
     *     public AgentDialogueMessage findReplyMessage(Long preMessageId) {
     *         return agentDialogueMessageMapper.selectByPreMessage(preMessageId);
     *     }
     * }
     * }
     */
    AgentDialogueMessage selectByPreMessage(@Param("preMessageId") Long preMessageId);
}
