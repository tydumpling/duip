package com.diup.chat.agent;

import com.diup.component.common.config.ToolRegistry;
import com.diup.component.common.entity.ToolResult;
import org.codehaus.jackson.type.TypeReference;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.request.ChatRequestParameters;
import dev.langchain4j.model.chat.response.ChatResponse;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import org.codehaus.jackson.map.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@EqualsAndHashCode(callSuper = true)
@Data
@Component
@RequiredArgsConstructor
public class ToolCallAgent extends ReActAgent{

	private static final Logger log = LoggerFactory.getLogger(ToolCallAgent.class);

	private ChatMemory chatMemory;

	private ChatLanguageModel chatLanguageModel;

	private ChatMemory chatMemoryStep;

	private String prompt;

	private String errorInfo;

	private int stepFlag = 0;

	//0:大模型能理解 1:大模型无法理解
	private String speechless = "0";

	private final static String SYSTEM_PROMPT = """
		你是一个步骤分析器，将用户的给出的操作步骤拆分为一个字符串数组输出，并且不得为用户扩展需求只能拆分
		示例如下：
		输入：
		查询实体信息说明的表
		1、从知识库《实体信息说明》中，确定要查询的实体，并得到对应的数据源、数据库、数据表，以及数据格式
		2、根据知识库《库表信息说明》，找到上述步骤得到的数据库连接信息
		3、根据上述步骤确定的表和返回格式，生成SQL语句
		4、验证SQL语句的正确性
		5、连接数据库，执行语句，获取数据，并按数据格式封装
		6、验证数据格式，无误则返回
		输出：
		[
		"从知识库《实体信息说明》中，确定要查询的实体，并得到对应的数据源、数据库、数据表，以及数据格式",
		"根据知识库《库表信息说明》，找到上述步骤得到的数据库连接信息",
		"根据上述步骤确定的表和返回格式，生成SQL语句",
		"验证SQL语句的正确性",
		"连接数据库，执行语句，获取数据，并按数据格式封装",
		"验证数据格式，无误则返回"
		]
		""";

	/**
	 * 智能体可用的工具列表
	 * 默认包含表字段工具、表名工具、终止工具和SQL执行工具
	 */
	public final ToolRegistry toolRegistry;

	List<ToolExecutionRequest> toolExecutionRequests;

	private final static String THINK_SYSTEM_PROMPT = """
		你是一个工具调用助手，要求如下：
		1、每个步骤只调用一个工具
		2、每个步骤都要至少调用一个工具
		3、不允许自己编造数据，数据都要从工具中来
		""";

	private final static String errorPrompt = "步骤拆解错误，格式有问题";

	private final static String errorPromptThink = "步骤执行错误，重新执行以下步骤:";

	private final static String errorUserPrompt = "步骤错误，必须调用工具";

	@Override
	void think(String prompt) {
		log.info("提问：{}", prompt);
		if (getCurrentStep()==1){
			//第一次加入系统提示词
			getChatMemory().add(SystemMessage.systemMessage(THINK_SYSTEM_PROMPT));
			getChatMemory().add(UserMessage.userMessage(prompt));
		}else {
			//后续只需步骤提示词
			if (getStepFlag()==1){
				getChatMemory().add(UserMessage.userMessage(errorPromptThink+prompt+"\n"+getErrorInfo()));
			}else {
				getChatMemory().add(UserMessage.userMessage(prompt));
			}
		}
		//工具参数
		ChatRequestParameters toolParam = ChatRequestParameters.builder()
			.toolSpecifications(toolRegistry.getToolSpecifications())
			.build();
		//建立请求
		List<ChatMessage> messages = getChatMemory().messages();
		ChatRequest chatReq = ChatRequest.builder()
			.messages(messages)
			.parameters(toolParam)
			.build();
		ChatResponse chatResponse = getChatLanguageModel().doChat(chatReq);
		//获取工具参数
		boolean hasTools = chatResponse.aiMessage().hasToolExecutionRequests();
		int countHasTools = 0;
		//未调用工具时进入循环
		while (!hasTools&&countHasTools<3) {
			getChatMemory().add(UserMessage.userMessage(errorUserPrompt));
			log.info("再次提问:{}",errorUserPrompt);
			//重新构筑消息
			chatReq = ChatRequest.builder()
				.messages(getChatMemory().messages())
				.parameters(toolParam)
				.build();
			chatResponse = getChatLanguageModel().doChat(chatReq);
			if (chatResponse == null) {
				speechless = "1";
				return;
			}
			hasTools = chatResponse.aiMessage().hasToolExecutionRequests();
			countHasTools++;
		}
		if (countHasTools>=3) {
			ToolExecutionRequest toolExecutionRequest = ToolExecutionRequest.builder()
				.name("com.diup.component.common.service.Impl.DefaultTool|execute")
				.arguments("{}")
				.build();
			toolExecutionRequests = List.of(toolExecutionRequest);
			return;
		}
		toolExecutionRequests = chatResponse.aiMessage().toolExecutionRequests();
	}

	@Override
	ToolResult action() {
		ToolResult toolResult = null;
		//遍历工具
		for (ToolExecutionRequest toolExecutionRequest: toolExecutionRequests) {
			ObjectMapper objectMapper = new ObjectMapper();
			try {
				Map<String, Object> map = objectMapper.readValue(toolExecutionRequest.arguments(), new TypeReference<Map<String, Object>>() {});
				toolResult=toolRegistry.invoke(toolExecutionRequest.name(),map);
			} catch (Exception e) {
				log.info(e.getMessage());
				throw new RuntimeException(e);
			}
			// 构造工具执行结果的描述信息
			String result = "Observed output of cmd '%s' ,executed : %s".formatted(toolExecutionRequest.name(),
				toolResult.getResult());
			// 将执行结果添加到聊天记忆中
			log.info("回答：{}",result);
			getChatMemory().add(AiMessage.aiMessage(result));
		}
		return toolResult;
	}

	@Override
	public String[] preStep() {
		String[] steps = new String[0];
		boolean flag = true;
		int count = 0;
		while (flag){
			log.info("开始步骤分析,第{}次",count+1);
			if(count>=3){
				log.info("解析超过三次，判断无法解析步骤");
				return new String[0];
			}

			//加入初始提示词
			if (count==0){
				getChatMemoryStep().add(SystemMessage.systemMessage(SYSTEM_PROMPT));
				getChatMemoryStep().add(UserMessage.userMessage(getPrompt()));
			}

			//建立请求
			List<ChatMessage> messages = getChatMemoryStep().messages();
			ChatRequest build = ChatRequest.builder()
				.messages(messages)
				.build();

			//开始分析步骤
			ChatResponse chatResponse = getChatLanguageModel().doChat(build);
			String text = chatResponse.aiMessage().text();
			text = getExtract(text);
			log.info("解析完成，步骤如下：{}",text);
			//解析数据
			ObjectMapper objectMapper = new ObjectMapper();
			try {
				steps = objectMapper.readValue(text,String[].class);
				flag = false;
			} catch (IOException e) {
				log.info("数据转换错误，具体信息如下：{},重新解析步骤",e.getMessage());
				getChatMemoryStep().add(AiMessage.aiMessage(text));
				getChatMemoryStep().add(UserMessage.userMessage(errorPrompt));
				count++;
			}
		}

		return steps;
	}


	public String getExtract(String text){
		Pattern pattern = Pattern.compile("\\[\\s*[\\s\\S]*?\\s*]", Pattern.DOTALL);
		Matcher matcher = pattern.matcher(text);
		String fullMatch= "";
		if (matcher.find()) {
			// 如果你需要包含 [] 的完整部分，用 group(0)
			fullMatch = matcher.group(0);
		}
		return fullMatch;
	}
}
