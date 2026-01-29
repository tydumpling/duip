package com.diup.chat.pojo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springblade.core.mp.base.BaseEntity;

/**
 * @author zyg
 *
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("general_step_info")
@Schema( description = "通用步骤信息表")
public class GeneralStepInfo extends BaseEntity {

	/**
	 * 生成具体步骤的提示词
	 */
	@Schema( description = "生成具体步骤的提示词")
	private String detailStepPrompt;

	/**
	 * 通用步骤
	 */
	@Schema( description = "通用步骤")
	private String generalStep;

	/**
	 * 通用步骤描述
	 */
	@Schema( description = "通用步骤描述")
	private String generalStepDesc;

}
