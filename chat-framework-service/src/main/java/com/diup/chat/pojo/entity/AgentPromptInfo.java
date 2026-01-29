package com.diup.chat.pojo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springblade.core.mp.base.BaseEntity;

/**
 * 桌宠-提示词主表
 *
 * @author ht
 * @since 2026-01-13 14:36
 */
@Data
@TableName("agent_prompt_info")
@Schema( description = "桌宠-提示词主表")
@EqualsAndHashCode(callSuper = true)
public class AgentPromptInfo extends BaseEntity {

	@Schema( description = "提示词内容")
	private String content;
	@Schema( description = "提示词描述")
	private String description;

}
