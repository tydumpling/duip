package com.diup.chat.pojo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import org.springblade.core.mp.base.BaseEntity;

/**
 * 对话工具会话表
 * @author liuxu
 * @date 2025/9/1
 * @description
 */
@Data
@TableName("data_dialogue_tool_conversation")
public class DialogueToolConversation extends BaseEntity {

    /**
     * 对话ID
     * 关联到具体对话记录的唯一标识符
     */
    private Long dialogueId;

    /**
     * 会话ID
     * 在对话工具中使用的会话唯一标识符
     */
    private String conversationId;

    /**
     * 工具类型
     * 标识使用的是哪种类型的对话工具
     */
    private Integer toolType;

}
