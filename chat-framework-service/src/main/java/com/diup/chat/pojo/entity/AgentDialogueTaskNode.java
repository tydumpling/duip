package com.diup.chat.pojo.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springblade.core.mp.base.BaseEntity;

/**
 * @author lhj
 * @date 2025年03月20日 16:12:04
 * @describe 智能体对话任务节点表实体类
 */
@Data
@TableName("agent_dialogue_task_node")
@Schema( description = "智能体对话任务节点表")
@EqualsAndHashCode(callSuper = true)
public class AgentDialogueTaskNode extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /**
     * 消息id
     */
    @Schema( description = "消息id")
    private Long messageId;
    /**
     * 节点名称
     */
    @Schema( description = "节点名称")
    private String nodeName;

    /**
     * 节点组件
     */
    @Schema( description = "节点组件")
    private String nodeComponent;

    /**
     * 节点顺序
     */
    @Schema( description = "节点顺序")
    private Integer nodeOrder;
    /**
     * 节点内容
     */
    @Schema( description = "节点输出内容")
    private String nodeOutput;

    @Schema( description = "业务实体")
    @TableField(exist = false)
    private String busEntity;


    /**
     * 节点内容
     */
    @Schema( description = "节点输入内容")
    private String nodeInput;


    /**
     * 节点状态
     */
    @Schema( description = "节点状态")
    private String nodeState;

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
