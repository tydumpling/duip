package com.diup.chat.event;

import com.diup.chat.pojo.dto.ThinkingContentEventDTO;
import com.diup.chat.pojo.entity.AgentDialogueTaskNode;
import com.diup.chat.service.IAgentDialogueTaskNodeService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Async;
import com.diup.component.depend.utils.NodeOrdeUtil;

/**
 * @author lhj
 * @date 2025年04月16日 10:22:36
 * @describe 工具调用事件监听器
 */
@Slf4j
@AllArgsConstructor
public class ThinkingContentListener {

    /**
     * 对话任务节点服务接口，用于保存和管理对话任务节点
     */
    private final IAgentDialogueTaskNodeService agentDialogueTaskNodeService;

    /**
     * 思考内容处理事件监听器。
     *
     * <p>异步处理思考内容事件，将思考内容保存为任务节点，并更新节点顺序。</p>
     *
     * @param event 思考内容事件对象
     */
    /**
     * 思考内容处理事件监听器。
     *
     * 异步处理思考内容事件，将思考内容保存为任务节点，并更新节点顺序。
     *
     * @param event 思考内容事件对象
     */
    @Async
    @Order
    @EventListener(ThinkingContentEvent.class)
    public void thinkingContent(ThinkingContentEvent event) {
        // 记录日志，表示开始处理思考内容事件
        log.info("思考内容处理事件监听器执行...");
        // 从事件中获取思考内容事件数据传输对象
        ThinkingContentEventDTO thinkingContentEventDTO = (ThinkingContentEventDTO) event.getSource();
        // 获取对话ID
        Long dialogueId = thinkingContentEventDTO.getDialogueId();
        // 获取消息ID
        Long messageId = thinkingContentEventDTO.getMessageId();
        // 获取思考内容
        String thinkingContent = thinkingContentEventDTO.getThinkingContent();
        // 创建对话任务节点对象
        AgentDialogueTaskNode agentDialogueTaskNode = new AgentDialogueTaskNode();
        // 设置消息ID
        agentDialogueTaskNode.setMessageId(messageId);
        // 设置节点组件为"thinking"
        agentDialogueTaskNode.setNodeComponent("thinking");
        // 设置节点输出为思考内容
        agentDialogueTaskNode.setNodeOutput(thinkingContent);
        // 设置节点名称为"思考节点"
        agentDialogueTaskNode.setNodeName("思考节点");
        //指定键新增1并返回最新值
        // 获取节点顺序
        Integer nodeOrder = NodeOrdeUtil.getNodeOrde(dialogueId, messageId);
        // 设置节点顺序
        agentDialogueTaskNode.setNodeOrder(nodeOrder);
        // 保存节点消息
        agentDialogueTaskNodeService.saveNodeMsg(agentDialogueTaskNode);
    }
}
