package com.diup.chat.service.impl;

import cn.hutool.json.JSONUtil;
import com.diup.chat.agent.ToolCallAgent;
import com.diup.chat.dao.GeneralStepInfoMapper;
import com.diup.chat.pojo.entity.GeneralStepInfo;
import com.diup.chat.service.IChatService;
import com.diup.chat.service.IGeneralStepInfoService;
import com.diup.component.common.entity.ToolResult;
import com.diup.component.common.utils.CommonUtil;
import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import lombok.RequiredArgsConstructor;
import org.springblade.core.mp.base.BaseServiceImpl;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

/**
 * @author lhj
 * @date 2025年03月21日 09:13:21
 * @describe 智能体对话服务实现类，用于处理与智能体对话相关的各种操作
 */
@Service
@RequiredArgsConstructor
public class GeneralStepInfoServiceImpl extends BaseServiceImpl<GeneralStepInfoMapper, GeneralStepInfo> implements IGeneralStepInfoService {

	final ToolCallAgent toolCallAgent;

	final QwenChatModel qwenChatModel;

	final IChatService chatService;

	@Override
	public String stepExecute(String steps) {
		toolCallAgent.setChatMemoryStep(MessageWindowChatMemory.withMaxMessages(10));
		toolCallAgent.setChatMemory(MessageWindowChatMemory.withMaxMessages(100));
		toolCallAgent.setPrompt(steps);
		toolCallAgent.setChatLanguageModel(qwenChatModel);
		ToolResult toolResult = toolCallAgent.run();
		return toolResult.getResult();
	}

	@Override
	public String getGenerateStep(String prompt) {
		//匹配通用步骤
		//查询所有通用步骤
		List<Map<String, String>> generalStepInfos = baseMapper.getGeneralStepInfos();
		String jsonStr = JSONUtil.toJsonStr(generalStepInfos);

		//匹配通用步骤的提示词
		String generateStep = "请在以下数据中查找出最符合用户意图的一条数据，并返回id\n"+jsonStr
			+ "示例：\n 输入：将25数据源的用户表的数据迁移至23数据源的用户表中 \n 输出：2";

		//用户和系统提示词封装
		SystemMessage systemMessage = SystemMessage.systemMessage(generateStep);
		UserMessage userMessage = UserMessage.userMessage(prompt);
		MessageWindowChatMemory messageWindowChatMemory = MessageWindowChatMemory.withMaxMessages(5);
		messageWindowChatMemory.add(systemMessage);
		messageWindowChatMemory.add(userMessage);

		//请求参数封装
		ChatRequest chatRequest = ChatRequest.builder()
			.messages(messageWindowChatMemory.messages())
			.build();
		//调用大模型获取符合用户情况的通用步骤id
		ChatResponse chatResponse = qwenChatModel.doChat(chatRequest);
		if (chatResponse == null) {
			return "没有符合条件的通用步骤，请输入我能力范围内的工作";
		}


		//获取具体步骤
		GeneralStepInfo generalStepInfo = baseMapper.selectById(CommonUtil.extractAllDigits(chatResponse.aiMessage().text()));

		String detailStepPrompt = generalStepInfo.getDetailStepPrompt();
		MessageWindowChatMemory chatMemory = MessageWindowChatMemory.withMaxMessages(5);
		SystemMessage systemMessageDetail = SystemMessage.systemMessage(detailStepPrompt);
		UserMessage userMessageDetail = UserMessage.userMessage(prompt);
		chatMemory.add(systemMessageDetail);
		chatMemory.add(userMessageDetail);
		ChatRequest chatRequestDetail = ChatRequest.builder()
			.messages(chatMemory.messages())
			.build();
		ChatResponse chatResponseDetail = qwenChatModel.doChat(chatRequestDetail);
		if (chatResponseDetail == null) {
			return "生成具体步骤失败，请重试";
		}
		return chatResponseDetail.aiMessage().text();
	}

}
