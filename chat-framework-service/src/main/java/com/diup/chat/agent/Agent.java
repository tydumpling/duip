package com.diup.chat.agent;


import com.diup.component.common.entity.ToolResult;
import com.diup.component.common.enums.ToolStatus;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Data
public abstract class Agent {

	//步骤记忆
	public abstract ChatMemory getChatMemory();

	//步骤分析记忆
	public abstract ChatMemory getChatMemoryStep();

	public abstract ChatLanguageModel getChatLanguageModel();

	public abstract String getPrompt();

	public abstract ToolResult step(String prompt);

	public abstract String[] preStep();

	public abstract void setStepFlag(int number);

	public abstract void setErrorInfo(String errorInfo);

	public abstract String getSpeechless();
	/**
	 * 当前执行步骤计数器
	 * 记录智能体当前执行到第几步
	 */
	private int currentStep = 1;

	public ToolResult run(){
		currentStep = 1;
		ToolResult toolResult = new ToolResult();
		String[] stepPrompt = preStep();
		if (stepPrompt.length == 0){
			toolResult.setStatus(ToolStatus.ERROR);
			toolResult.setResult("步骤解析错误");
			return toolResult;
		}
		for (String string : stepPrompt) {
			log.info("开始执行：{}/{}", currentStep, stepPrompt.length);
			toolResult = step(string);
			while (toolResult.getStatus() == ToolStatus.ERROR){
				if ("1".equals(getSpeechless())){
					toolResult.setResult("大模型无法理解");
					toolResult.setStatus(ToolStatus.ERROR);
					return toolResult;
				}
				log.info("步骤{}执行错误,重新执行", currentStep);
				setStepFlag(1);
				setErrorInfo(toolResult.getResult());
				toolResult = step(string);
			}
			currentStep++;
		}
		return toolResult;
	}

}
