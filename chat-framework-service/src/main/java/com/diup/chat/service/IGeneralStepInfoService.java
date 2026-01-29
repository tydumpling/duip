package com.diup.chat.service;

import com.diup.chat.pojo.entity.GeneralStepInfo;
import org.springblade.core.mp.base.BaseService;

public interface IGeneralStepInfoService extends BaseService<GeneralStepInfo> {

	/**
	 * 步骤执行
	 */
	String stepExecute(String steps);

	/**
	 * 生成具体步骤
	 */
	String getGenerateStep(String prompt);

}
