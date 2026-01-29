package com.diup.chat.pojo.dto;

import cn.hutool.json.JSONObject;
import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * @author lhj
 * @date 2025年04月16日 11:31:56
 * @describe 工具调用事件数据实体
 */
@Data
@Component
public class ToolInvokeEventDTO {
    /**
     * 对话id
     */
    private Long dialogueId;
    /**
     * 消息id
     */
    private Long messageId;
    /**
     * 用户id
     */
    private Long userId;
    /**
     * 消息id
     */
    private String conversationId;
    /**
     * 参数
     */
    private JSONObject toolOptions;
}
