package com.diup.chat.controller;

import com.diup.chat.service.IGeneralStepInfoService;
import com.github.xiaoymin.knife4j.annotations.ApiOperationSupport;
import io.swagger.v3.oas.annotations.Operation;
import org.springblade.core.tool.api.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author ht
 * @since 2025-12-23 16:26
 */
@RestController
@RequestMapping("/chat")
public class ChatController {

	final IGeneralStepInfoService generalStepInfoService;

	public ChatController(IGeneralStepInfoService generalStepInfoService) {
		this.generalStepInfoService = generalStepInfoService;
	}

	@GetMapping("/stepExecute")
	@ApiOperationSupport(order = 1)
	@Operation(summary = "执行", description = "步骤执行接口")
	public R<String> stepExecute(String steps) {
		return R.data(generalStepInfoService.stepExecute(steps));
	}


	@GetMapping("/preThink")
	@ApiOperationSupport(order = 1)
	@Operation(summary = "步骤", description = "具体步骤获取")
	public R<String> preThink(String userPrompt) {
		return R.data(generalStepInfoService.getGenerateStep(userPrompt));
	}
}
