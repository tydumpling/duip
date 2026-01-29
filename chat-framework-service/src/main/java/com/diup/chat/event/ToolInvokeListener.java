package com.diup.chat.event;

import cn.hutool.json.JSONObject;
import com.diup.chat.pojo.dto.ToolInvokeEventDTO;
import com.diup.chat.service.impl.DefaultToolReplyServiceImpl;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Async;

/**
 * @author lhj
 * @date 2025年04月16日 10:22:36
 * @describe 工具调用事件监听器
 */
@Slf4j
@AllArgsConstructor
public class ToolInvokeListener {

    /**
     * 默认工具回复服务实现类，用于执行工具调用相关操作
     */
    private final DefaultToolReplyServiceImpl defaultToolReplyService;
    /**
     * 工具调用事件监听器。
     *
     * 异步处理工具调用事件，并根据事件中的信息执行相应的工具。
     *
     * @param event 工具调用事件对象
     */
    @Async
    @Order
    @EventListener(ToolInvokeEvent.class)
    public void toolInvoke(ToolInvokeEvent event) {
        // 记录日志，表示开始处理工具调用事件
        log.info("工具调用事件监听器执行...");
        // 从事件中获取工具调用事件数据传输对象
        ToolInvokeEventDTO toolInvokeEventDTO = (ToolInvokeEventDTO) event.getSource();
        // 获取对话ID
        Long dialogueId = toolInvokeEventDTO.getDialogueId();
        // 获取消息ID
        Long messageId = toolInvokeEventDTO.getMessageId();
        // 获取用户ID
        Long userId = toolInvokeEventDTO.getUserId();
        // 获取会话ID
        String conversationId = toolInvokeEventDTO.getConversationId();
        // 获取工具选项配置
        JSONObject toolOptions = toolInvokeEventDTO.getToolOptions();
        // 执行工具调用
        defaultToolReplyService.executeTools(dialogueId,messageId,userId,conversationId,toolOptions);
    }
}
