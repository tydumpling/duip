package com.diup.chat.pojo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springblade.core.mp.base.BaseEntity;

/**
 * TODO
 *
 * @author ht
 * @since 2026-01-13 14:41
 */
@Data
@TableName("agent_prompt_menu_rel")
@Schema( description = "桌宠-菜单与提示词关联表")
@EqualsAndHashCode(callSuper = true)
public class AgentPromptMenuRel extends BaseEntity {

	@Schema( description = "菜单ID")
	private Long menuId;

	@Schema( description = "提示词ID")
	private Long promptId;

	@Schema( description = "排序号")
	private Integer sort;
}
