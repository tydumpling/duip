package com.diup.chat.service.impl;

import com.diup.chat.service.IChatService;
import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements IChatService {

	private final static String PRE_THINK_SYSTEM_PROMPT= """
		你是步骤解析器，将通用步骤解析为为用户提问的具体步骤
		示例如下：
		输入：
		用户提问：查询所有商品及其所属的品牌名称
		通用步骤如下：
		1、查询表名
		2、查询表结构
		3、生成sql语句
		输出：
		具体步骤如下：
		1、查询商品表表名
		2、查询商品表的表字段
		3、查询品牌表名
		4、查询品牌表的表字段
		5、生成查询所有商品及其所属的品牌名称的最终sql语句
		""";

	private final QwenChatModel qwenChatModel;


	@Override
	public String preThink(String message) {
		ChatMemory chatMemoryPreThink = MessageWindowChatMemory.withMaxMessages(10);
		chatMemoryPreThink.add(SystemMessage.systemMessage(PRE_THINK_SYSTEM_PROMPT));
		chatMemoryPreThink.add(UserMessage.userMessage(message));
		ChatRequest chatRequest = ChatRequest.builder()
			.messages(chatMemoryPreThink.messages())
			.build();
		ChatResponse chatResponse = qwenChatModel.doChat(chatRequest);
		return chatResponse.aiMessage().text();
	}
}
