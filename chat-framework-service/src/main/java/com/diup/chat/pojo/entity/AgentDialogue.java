package com.diup.chat.pojo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springblade.core.mp.base.BaseEntity;

/**
 * @author lhj
 * @date 2025年03月20日 16:08:30
 * @describe 智能体对话记录实体类
 */
@Data
@TableName("agent_dialogue")
@Schema( description = "智能体对话记录表")
@EqualsAndHashCode(callSuper = true)
public class AgentDialogue extends BaseEntity {
    /**
     * 对话名称
     */
    @Schema( description = "对话名称")
    private String dialogueName;
    /**
     * 扩展字段
     */
    @Schema( description = "关联的dify会话id")
    private String conversationId;
    /**
     * 扩展字段
     */
    @Schema( description = "扩展字段")
    private String extend2;
    /**
     * 扩展字段
     */
    @Schema( description = "扩展字段")
    private String extend3;
    /**
     * 扩展字段
     */
    @Schema( description = "扩展字段")
    private String extend4;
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
