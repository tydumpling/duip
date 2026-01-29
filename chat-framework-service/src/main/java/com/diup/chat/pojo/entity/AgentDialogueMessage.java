package com.diup.chat.pojo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springblade.core.mp.base.BaseEntity;

/**
 * @author lhj
 * @date 2025年03月20日 16:12:04
 * @describe 智能体对话信息实体类
 */
@Data
@TableName("agent_dialogue_message")
@Schema( description = "智能体对话信息表")
@EqualsAndHashCode(callSuper = true)
public class AgentDialogueMessage extends BaseEntity {
    private static final long serialVersionUID = 1L;
    /**
     * 对话id
     */
    @Schema( description = "对话id")
    private Long dialogueId;

    /**
     * 消息来源(agent:智能体回复 user:用户发送 error:错误提示)
     */
    @Schema( description = "消息来源")
    private String messageSource;

    /**
     * 消息内容
     */
    @Schema( description = "消息内容")
    private String messageContent;

    /**
     * 消息顺序
     */
    @Schema( description = "消息顺序")
    private Integer messageOrder;

    /**
     * 扩展字段
     */
    @Schema( description = "消息结束时的状态")
    private String endStatus;

    /**
     * 扩展字段
     */
    @Schema( description = "消息状态")
    private String messageStatus;

    /**
     * 扩展字段
     */
    @Schema( description = "前置消息id")
    private Long preMessageId;
    /**
     * 扩展字段
     */
    @Schema( description = "扩展字段")
    private String extend5;
    /**
     * 扩展字段
     */
    @Schema( description = "扩展字段")
    private String extend6;
}
