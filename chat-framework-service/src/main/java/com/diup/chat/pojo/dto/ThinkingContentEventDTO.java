package com.diup.chat.pojo.dto;

import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * @author lhj
 * @date 2025年04月16日 11:31:56
 * @describe 思考内容事件数据实体
 */
@Data
@Component
public class ThinkingContentEventDTO {
    /**
     * 对话id
     */
    private Long dialogueId;
    /**
     * 消息id
     */
    private Long messageId;
    /**
     * 思考信息内容
     */
    private String thinkingContent;
}
