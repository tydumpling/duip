package com.diup.chat.service.impl;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.diup.chat.common.enums.IntentMessageEnum;
import com.diup.chat.event.ThinkingContentEvent;
import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.pojo.dto.ThinkingContentEventDTO;
import com.diup.chat.pojo.dto.ToolInvokeEventDTO;
import com.diup.chat.pojo.entity.AgentDialogue;
import com.diup.chat.pojo.entity.DialogueToolConversation;
import com.diup.chat.pojo.vo.*;
import com.diup.chat.service.IAgentDialogueService;
import com.diup.chat.service.IDialogueToolConversationService;
import com.diup.chat.service.IReplyService;
import com.diup.chat.utils.StepMsgMakeUtil;
import com.diup.component.chat.dto.DialogueParamDTO;
import com.diup.component.common.props.DifyChatMessagesProperties;
import com.diup.component.common.props.DifyWorkflowProperties;
import com.diup.component.depend.dify.DifyChatMessagesRequest;
import com.diup.component.depend.dify.DifyWorkFlowRequest;
import com.diup.component.depend.pojo.response.stream.RunWorkflow;
import com.diup.component.depend.pojo.response.stream.event.ChunkChatCpltErrorEventData;
import com.diup.component.depend.pojo.response.stream.event.ChunkChatCpltMessageEventData;
import com.diup.component.depend.pojo.response.stream.event.ChunkCpltWorkflowFinishedEventData;
import com.diup.component.depend.pojo.response.stream.event.EventDataType;
import com.diup.component.depend.websocket.WebSocketUtil;
import com.diup.component.util.exception.RunTimeException;
import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springblade.core.redis.cache.BladeRedis;
import org.springblade.core.tool.utils.SpringUtil;
import org.springblade.core.tool.utils.StringUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.ReflectionUtils;
import reactor.core.publisher.Flux;
import reactor.core.publisher.SynchronousSink;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 默认回复
 *
 * @Description 默认回复
 * @ClassName CreateProjectReplyImpl
 * @Author pc
 * @Data 2024/1/12 18:08
 */
@Slf4j
@Service
// 实现IReplyService接口，提供默认工具回复功能
public class DefaultToolReplyServiceImpl implements IReplyService {

    /**
     * WebSocket工具类，用于向用户发送实时消息
     */
    @Resource
    private WebSocketUtil webSocketUtil;

    /**
     * 智能体对话服务接口，用于处理对话相关信息
     */
    @Resource
    private IAgentDialogueService agentDialogueService;

    /**
     * 对话工具会话服务接口，用于处理对话中的工具会话信息
     */
    @Resource
    private IDialogueToolConversationService conversationService;

    /**
     * Blade框架Redis缓存工具类，用于缓存数据
     */
    @Resource
    private BladeRedis bladeRedis;

    /**
     * 组件数组配置，从配置文件中读取
     */
    @Value("${tool.cpnArr}")
    private String cpnArr;

    // 思考过程输出
    private static final ThreadLocal<StringBuilder> threadLocalThinkOutput =
            ThreadLocal.withInitial(StringBuilder::new);
    // dify会话id
    private static final ThreadLocal<String> conversationIdOutput =
            ThreadLocal.withInitial(String::new);
    // 工具输出内容
    private static final ThreadLocal<String> threadLocalToolOutput =
            ThreadLocal.withInitial(() -> null);
    // 思考过程状态
    private static final ThreadLocal<String> threadLocalThinkState =
            ThreadLocal.withInitial(String::new);
    // 工具输出状态
    private static final ThreadLocal<String> threadLocalToolOutputState =
            ThreadLocal.withInitial(String::new);

    private static final String STEP_ERROR = "stepError";
    private static final String THINK_START = "<think>";
    private static final String THINK_END = "</think>";
    private static final String STARTED = "started";
    private static final String LABELS = "labels";


    /**
     * 回复函数，用于处理接收到的消息并生成回复消息。
     *
     * @param receiveMsgDTO 接收到的消息对象，包含需要处理的信息。
     * @return 生成的回复消息载体（ReplyMessageCarrier），其中包含了回复的具体内容。
     * @throws Exception 如果在处理过程中发生任何异常，将抛出异常。
     */
    @Override
    public ReplyMessageCarrier reply(ReceiveMsgDTO receiveMsgDTO) {
        ReplyMessageCarrier replyMessageCarrier;
        if (StringUtil.isNotBlank(receiveMsgDTO.getIsDeepThinking())) {
            replyMessageCarrier = this.replyStreaming(receiveMsgDTO);
        } else {
            replyMessageCarrier = this.replyBlocking(receiveMsgDTO);
        }
        return replyMessageCarrier;
    }

    /**
     * 阻塞式回复消息
     *
     * @param receiveMsgDTO 接收到的消息对象
     * @return 回复消息载体
     * @throws RuntimeException 异常
     */
    @Override
    public ReplyMessageCarrier replyBlocking(ReceiveMsgDTO receiveMsgDTO) {
        DifyWorkflowProperties difyWorkflowProperties = SpringUtil.getBean(DifyWorkflowProperties.class);
        String selectToolKey = difyWorkflowProperties.getSelectToolKey();
        String url = difyWorkflowProperties.getUrl();
        String msg = receiveMsgDTO.getMsg();
        DifyWorkFlowRequest difyWorkFlowRequest = new DifyWorkFlowRequest(selectToolKey, url, msg);
        JSONObject resultObj = difyWorkFlowRequest.workflowBlocking();
        List<ToolInfoVO> toolList = resultObj.getBeanList("result", ToolInfoVO.class);
        toolList.forEach(tool -> {
            String toolClass = tool.getToolClass();
            String toolMethod = tool.getToolMethod();
            List<ToolParamVO> toolParamList = tool.getToolParams();
            try {
                Class[] paramTypeArr = toolParamList.stream()
                        .sorted(Comparator.comparingInt(ToolParamVO::getParamOrder))
                        .map(ToolParamVO::getParamType)
                        .map(s -> {
                            try {
                                return Class.forName(s);
                            } catch (ClassNotFoundException e) {
                                throw new RunTimeException(e);
                            }
                        })
                        .toArray(Class[]::new);


                String[] paramValueArr = toolParamList.stream()
                        .sorted(Comparator.comparingInt(ToolParamVO::getParamOrder))
                        .map(ToolParamVO::getParamValue)
                        .toArray(String[]::new);


                Class<?> clazz = Class.forName(toolClass);
                Object instance = SpringUtil.getBean(clazz);
                Method method = clazz.getMethod(toolMethod, paramTypeArr);
                Object invoke = method.invoke(instance, (Object) paramValueArr);
                log.info(invoke.toString());
            } catch (Exception e) {
                throw new RunTimeException(e);
            }
        });
        return ReplyMessageCarrier.replyMessage(null);
    }

    /**
     * 回复流式消息
     *
     * @param receiveMsgDTO 接收到的消息对象
     * @return ReplyMessageCarrier 回复消息载体
     */
    @Override
    public ReplyMessageCarrier replyStreaming(ReceiveMsgDTO receiveMsgDTO) {
        DifyChatMessagesProperties difyChatMessagesProperties = SpringUtil.getBean(DifyChatMessagesProperties.class);
        Flux<String> thinkingMessage = getDifyChatMessageStreaming(difyChatMessagesProperties.getSelectToolKey(), difyChatMessagesProperties.getUrl(), receiveMsgDTO);
        return ReplyMessageCarrier.thinkingMessage(thinkingMessage);
    }


    /**
     * 通过dify工作流识别意图
     *
     * @param key           API密钥
     * @param url           dify工作流服务的URL
     * @param receiveMsgDTO 用户输入的消息
     * @return 包含识别结果的JSONObject对象
     */
    public Flux<String> getDifyChatMessageStreaming(String key, String url, ReceiveMsgDTO receiveMsgDTO) {
        try {
            String conversationId = "";
            if (receiveMsgDTO.getDialogueId() != null) {
                AgentDialogue byId = agentDialogueService.getById(receiveMsgDTO.getDialogueId());
                if (CharSequenceUtil.isNotEmpty(byId.getConversationId())) {
                    conversationId = byId.getConversationId();
                }
            }
            DifyChatMessagesRequest difyChatMessagesRequest = new DifyChatMessagesRequest(key, url, receiveMsgDTO.getMsg());
            JSONObject paramObj = new JSONObject();
            if (CharSequenceUtil.isNotEmpty(receiveMsgDTO.getIsDeepThinking()) && "1".equals(receiveMsgDTO.getIsDeepThinking())) {
                paramObj.set("isDeepThinking", receiveMsgDTO.getIsDeepThinking());
            } else {
                paramObj.set("isDeepThinking", "0");
            }
            Map<String, Object> params = receiveMsgDTO.getParams();
            if (ObjectUtil.isNotNull(params) && ObjectUtil.isNotNull(params.get(LABELS))) {
                paramObj.set(LABELS, params.get(LABELS).toString());
            }
            //此处再次订阅，将会导致重复请求
            return difyChatMessagesRequest.chatMessagesStreaming(paramObj, conversationId)
                    .handle(this::handleDataChunk).doOnComplete(() -> {
                        // 当流式响应完成时执行以下操作
                        // 发布思考内容处理事件
                        ThinkingContentEventDTO thinkingContentEventDTO = new ThinkingContentEventDTO();
                        thinkingContentEventDTO.setDialogueId(receiveMsgDTO.getDialogueId());
                        thinkingContentEventDTO.setMessageId(receiveMsgDTO.getMessageId());
                        thinkingContentEventDTO.setThinkingContent(threadLocalThinkOutput.get().toString());
                        SpringUtil.publishEvent(new ThinkingContentEvent(thinkingContentEventDTO));
                        threadLocalThinkOutput.remove();
                        threadLocalThinkState.remove();

                        // 发布工具调用处理事件
//                        JSONObject toolOptions = JSONUtil.parseObj(threadLocalToolOutput.get());
						String toolOutputStr = threadLocalToolOutput.get();
						JSONObject toolOptions = new JSONObject();
						// 三重校验：非空 + 非空白 + 是合法JSON对象格式
						if (CharSequenceUtil.isNotEmpty(toolOutputStr)
							&& JSONUtil.isTypeJSON(toolOutputStr)
							&& toolOutputStr.trim().startsWith("{")) {
							toolOptions = JSONUtil.parseObj(toolOutputStr);
						} else {
							log.warn("工具输出内容非法，不执行解析，内容:{}", toolOutputStr);
						}
                        ToolInvokeEventDTO toolInvokeEventDTO = new ToolInvokeEventDTO();
                        toolInvokeEventDTO.setDialogueId(receiveMsgDTO.getDialogueId());
                        toolInvokeEventDTO.setMessageId(receiveMsgDTO.getMessageId());
                        toolInvokeEventDTO.setUserId(receiveMsgDTO.getUserId());
                        toolInvokeEventDTO.setConversationId(conversationIdOutput.get());
                        toolInvokeEventDTO.setToolOptions(toolOptions);
					// TODO 暂时注释
//                        SpringUtil.publishEvent(new ToolInvokeEvent(toolInvokeEventDTO));
                        threadLocalToolOutput.remove();
                        conversationIdOutput.remove();
                        threadLocalToolOutputState.remove();
                    }).doOnError(throwable -> {
                        JSONObject stepError = StepMsgMakeUtil.makeCommonStepSend(STEP_ERROR, "执行工具选择工作流失败", receiveMsgDTO.getMessageId(), receiveMsgDTO.getDialogueId());
                        webSocketUtil.sendToUser(receiveMsgDTO.getUserId().toString(), receiveMsgDTO.getDialogueId().toString(), stepError);
                        JSONObject errorEnd = StepMsgMakeUtil.errorEnd(receiveMsgDTO.getMessageId(), receiveMsgDTO.getDialogueId());
                        webSocketUtil.sendToUser(receiveMsgDTO.getUserId().toString(), receiveMsgDTO.getDialogueId().toString(), errorEnd);
                    });
        } catch (Exception e) {
            JSONObject errorEnd = StepMsgMakeUtil.errorEnd(receiveMsgDTO.getMessageId(), receiveMsgDTO.getDialogueId());
            webSocketUtil.sendToUser(receiveMsgDTO.getUserId().toString(), receiveMsgDTO.getDialogueId().toString(), errorEnd);
            throw new IllegalArgumentException(e);
        }
    }

    /**
     * 处理流式输出数据块事件。
     *
     * @param data 数据块内容
     * @param sink 数据流的接收器，用于发送处理后的数据或错误
     */
    private void handleDataChunk(String data, SynchronousSink<String> sink) {
        try {
            // 处理流结束标志
            if ("[DONE]".equals(data)) {
                sink.complete();
                return;
            }
//            // 解析JSON数据
            JSONObject entries = JSONUtil.parseObj(data);
            String event = entries.getStr("event");
            if (event.equals(EventDataType.MESSAGE.getEventType())) {
                handleMessage(data, sink);
            } else if (event.equals(EventDataType.ERROR.getEventType())) {
                ChunkChatCpltErrorEventData instance = (ChunkChatCpltErrorEventData) EventDataType.ERROR.instance(data);
                log.error("工具选择工作流执行失败: {}", instance);
                sink.error(new RuntimeException(instance.getMessage()));
            } else if (event.equals(EventDataType.WORKFLOW_FINISHED.getEventType())) {
                handleParams(data);
            } else if (event.equals(EventDataType.MESSAGE_END.getEventType())) {
                handleConversation(entries);
            }
            // 可根据需要处理其他事件类型
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    private void handleConversation(JSONObject entries) {
        String conversationId = entries.getStr("conversation_id");
        if (conversationId != null) {
            conversationIdOutput.set(conversationId);
        }
    }

    /**
     * 处理消息
     *
     * @param data 消息数据
     * @param sink 数据流
     * @throws JsonProcessingException 如果处理JSON时出现异常
     */
    private static void handleMessage(String data, SynchronousSink<String> sink) throws JsonProcessingException {
        ChunkChatCpltMessageEventData instance = (ChunkChatCpltMessageEventData) EventDataType.MESSAGE.instance(data);
        String answer = instance.getAnswer();
        if (THINK_START.equals(answer) || answer.contains(THINK_START)) {
            //表示思考过程开始
            threadLocalThinkState.set(STARTED);
        }
        if (THINK_END.equals(answer) || answer.contains(THINK_END)) {
            //表示思考过程结束
            answer = answer.replace(THINK_START, "").replace(THINK_END, "");
            threadLocalThinkState.set("stopped");
        }
        if (threadLocalThinkState.get().equals(STARTED)) {
            answer = answer.replace(THINK_START, "").replace(THINK_END, "");
            //发送数据回数据流
            sink.next(answer);
            threadLocalThinkOutput.get().append(answer);
        }
    }

    /**
     * 处理消息
     *
     * @param data 消息数据
     * @throws JsonProcessingException 如果处理JSON时出现异常
     */
    private static void handleParams(String data) throws JsonProcessingException {
        ChunkCpltWorkflowFinishedEventData instance = (ChunkCpltWorkflowFinishedEventData) EventDataType.WORKFLOW_FINISHED.instance(data);
        RunWorkflow data1 = instance.getData();
        JSONObject outputs = data1.getOutputs();
        String answer = outputs.getStr("answer");
		if (CharSequenceUtil.isEmpty(answer)) {
			log.warn("答案为空，跳过处理参数");
			return;
		}
		String outStr = "";
		if (answer.contains("```json")) {
			threadLocalToolOutputState.set(STARTED);
			int startIndex = answer.lastIndexOf("```json");
			int lastIndex = answer.lastIndexOf("```");
			if (lastIndex > startIndex) {
				// 截取标记之间的内容，并去除首尾空白
				outStr = answer.substring(startIndex + 7, lastIndex).trim();
			}
		}

		// 关键优化：二次校验+兜底处理
		if (CharSequenceUtil.isEmpty(outStr) || !JSONUtil.isTypeJSON(outStr)) {
			// 降级处理：从原文本中找最后一对{}包裹的内容
			int start = answer.lastIndexOf("{");
			int end = answer.lastIndexOf("}");
			if (start != -1 && end != -1 && end > start) {
				outStr = answer.substring(start, end + 1).trim();
				// 再次校验，还是不合法就置空
				if(!JSONUtil.isTypeJSON(outStr)){
					outStr = "";
				}
			} else {
				outStr = "";
			}
		}
		threadLocalToolOutput.set(outStr);
		if (CharSequenceUtil.isNotEmpty(outStr)) {
			log.info("threadLocalToolOutput: {}", threadLocalToolOutput.get());
		}
    }

    /**
     * 异步执行工具类的方法，并将执行结果发送到指定的消息主题。
     *
     * @param toolOptions 工具参数信息。
     * @return 返回null，因为执行结果通过消息模板发送。
     * @throws RuntimeException 如果在执行过程中发生异常，则抛出运行时异常。
     */
    public void executeTools(Long dialogueId, Long messageId, Long userId, String conversationId, JSONObject toolOptions) {
        //更新dify工作流参数
        AgentDialogue byId = agentDialogueService.getById(dialogueId);
        if (CharSequenceUtil.isEmpty(byId.getConversationId())) {
            byId.setConversationId(conversationId);
            agentDialogueService.updateById(byId);
        }
        // 获取消息模板对象
        //优化了一个更精准的工具返回格式，适配一下
        log.debug("工具参数信息：{}", toolOptions);
        ToolInfoVO tool = getToolInfoVOList(toolOptions, messageId, dialogueId, userId);
        String toolConversationId = "";
        if (ObjectUtils.isNotNull(tool.getType()) && tool.getType() != 1) {
            QueryWrapper<DialogueToolConversation> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("dialogue_id", dialogueId);
            queryWrapper.eq("tool_type", tool.getType());
            queryWrapper.eq("is_deleted", 0);
            queryWrapper.last("limit 1");
            DialogueToolConversation one = conversationService.getOne(queryWrapper, false);
            if (ObjectUtils.isNotNull(one)) {
                toolConversationId = one.getConversationId();
            }
        }
        // 获取工具的名称
        String toolName = tool.getToolName();
        // 获取工具的方法名
        String toolMethod = tool.getToolMethod();
        log.info("工具名称：" + toolName);
        try {
            //意图识别消息返回
            IntentMessageEnum intentMessageEnum = IntentMessageEnum.of(toolMethod);
            if (intentMessageEnum != null) {
                IntentRecVo intentRecVo = makeIntent(intentMessageEnum, "createWorkFlow", messageId, dialogueId);
                JSONObject jsonObject = StepMsgMakeUtil.makeIntentSend(intentRecVo);
                webSocketUtil.sendToUser(userId.toString(), dialogueId.toString(), jsonObject);
            }
             //执行工具
            executeToolMethod(tool, toolConversationId, dialogueId, messageId, userId);
        } catch (Exception e) {
            JSONObject stepError = StepMsgMakeUtil.makeCommonStepSend(STEP_ERROR, "执行" + toolName + "失败", messageId, dialogueId);
            webSocketUtil.sendToUser(userId.toString(), dialogueId.toString(), stepError);
            JSONObject errorEnd = StepMsgMakeUtil.errorEnd(messageId, dialogueId);
            webSocketUtil.sendToUser(userId.toString(), dialogueId.toString(), errorEnd);
            throw new IllegalArgumentException(e);
        }
    }

    /**
     * 执行工具
     *
     * @param tool 意图识别枚举对象
     * @param toolConversationId          步骤名称
     * @param messageId         消息ID
     * @param dialogueId        对话ID
     * @return 返回一个IntentRecVo对象，包含意图识别信息。
     */
    private void executeToolMethod(ToolInfoVO tool, String toolConversationId, Long dialogueId, Long messageId, Long userId) throws ClassNotFoundException, NoSuchFieldException, InvocationTargetException, InstantiationException, IllegalAccessException, NoSuchMethodException {
        // 获取工具的名称
        String toolName = tool.getToolName();
        // 获取工具的类名(获取的是全路径类名，例如"com.example.MyToolClass",需要进行转换)
        String toolClass = tool.getToolClass();
        // 获取工具的方法名
        String toolMethod = tool.getToolMethod();
        // 获取工具的参数列表
        List<ToolParamVO> toolParamList = tool.getToolParams().stream().filter(toolParamVO -> toolParamVO.getParamType() != null && !"".equals(toolParamVO.getParamType())).toList();
        // 将参数列表转换为Class数组，按参数顺序排序
        Class[] paramTypeArr = toolParamList.stream()
                .sorted(Comparator.comparingInt(ToolParamVO::getParamOrder))
                .map(ToolParamVO::getParamType)
                .map(s -> {
                    try {
                        return Class.forName(s);
                    } catch (ClassNotFoundException e) {
                        throw new IllegalArgumentException(e);
                    }
                })
                .toArray(Class[]::new);

        //根据工具参数列表的大小出啊关键参数值数组
        Object[] paramValueArr = new Object[toolParamList.size()];
        for (int i = 0; i < toolParamList.size(); i++) {
            ToolParamVO toolParamVO = toolParamList.get(i);
            String paramType = toolParamVO.getParamType();
            Class<?> parameterClass = Class.forName(paramType);
            //当参数不是基本类型，则需要创建实例并赋值字段
            if (!parameterClass.isPrimitive()) {
                Object parameterVaule = handleToolParams(toolConversationId, dialogueId, messageId, userId, toolParamVO, parameterClass);
                paramValueArr[i] = parameterVaule;
            }
        }
        // 获取工具的Class对象
        Class<?> clazz = Class.forName(toolClass);
        // 通过Spring获取工具类的实例
        Object instance = SpringUtil.getBean(clazz);
        // 获取工具类的方法对象
        Method method = clazz.getMethod(toolMethod, paramTypeArr);
        // 获取方法的参数类型数组
        Class<?>[] parameterTypes = method.getParameterTypes();
        if (paramValueArr.length != parameterTypes.length) {
            JSONObject jsonObject = StepMsgMakeUtil.makeCommonStepSend(STEP_ERROR, "执行" + toolName + "失败", messageId, dialogueId);
            webSocketUtil.sendToUser(userId.toString(), dialogueId.toString(), jsonObject);
            throw new RunTimeException("参数不匹配");
        }
        log.info("paramType: " + paramTypeArr[0]);
        log.info("paramValue: " + JSONUtil.toJsonStr(paramValueArr[0]));
        method.invoke(instance, paramValueArr);
    }

    /**
     * 处理工具参数
     *
     * @param dialogueId     对话ID
     * @param messageId      消息ID
     * @param userId         用户ID
     * @param toolParamVO    工具参数对象
     * @param parameterClass 参数类型          参数索引
     * @return 创建的实例对象
     * @throws InstantiationException    如果实例化对象失败
     * @throws IllegalAccessException    如果无法访问类成员
     * @throws InvocationTargetException 如果方法抛出异常
     * @throws NoSuchMethodException     如果找不到方法
     * @throws NoSuchFieldException      如果找不到字段
     */
    private Object handleToolParams(String toolConversationId, Long dialogueId, Long messageId, Long userId, ToolParamVO toolParamVO, Class<?> parameterClass) throws InstantiationException, IllegalAccessException, InvocationTargetException, NoSuchMethodException, NoSuchFieldException {
        List<ToolParamFieldVO> toolParamFieldList = toolParamVO.getParamFields();
        //如果对象参数列表为空，则退出循环
        if (toolParamFieldList == null) {
            String error = "参数提取异常";
            JSONObject jsonObject = StepMsgMakeUtil.makeCommonStepSend(STEP_ERROR, error, messageId, dialogueId);
            webSocketUtil.sendToUser(userId.toString(), dialogueId.toString(), jsonObject);
            throw new InstantiationException(error);
        }
        // 创建实例（无参构造）
        Object object = parameterClass.getDeclaredConstructor().newInstance();
        //设置对象属性值
        for (ToolParamFieldVO toolParamFieldVO : toolParamFieldList) {
            log.info("工具方法参数名称：" + toolParamFieldVO.getFieldName());
            // 动态赋值属性
            Field nameField;
            try {
                nameField = parameterClass.getDeclaredField(toolParamFieldVO.getFieldName());
            } catch (Exception e) {
                try {
                    nameField = parameterClass.getSuperclass().getDeclaredField(toolParamFieldVO.getFieldName());
                } catch (Exception e1) {
                    continue;
                }
            }
            ReflectionUtils.makeAccessible(nameField);
            ReflectionUtils.setField(nameField, object, toolParamFieldVO.getFieldValue());

        }
        //创建对话参数对象，并设置对话参数对象
        DialogueParamDTO dialogueParamDTO = new DialogueParamDTO();
        dialogueParamDTO.setUserId(userId);
        dialogueParamDTO.setDialogueId(dialogueId);
        dialogueParamDTO.setMessageId(messageId);
        dialogueParamDTO.setConversationId(toolConversationId);
        Field dialogueParamDTOField = parameterClass.getDeclaredField("dialogueParamDTO");
        ReflectionUtils.makeAccessible(dialogueParamDTOField);
        ReflectionUtils.setField(dialogueParamDTOField, object, dialogueParamDTO);
        return object;
    }

    /**
     * 从Redis中获取工具信息并封装成ToolInfoVO对象。
     *
     * @param toolOptions 包含工具选项的JSONObject对象
     * @param messageId   消息ID
     * @param dialogueId  对话ID
     * @param userId      用户ID
     * @return 封装好的ToolInfoVO对象
     * @throws RuntimeException 如果toolKey为空，则抛出运行时异常
     */
    private ToolInfoVO getToolInfoVOList(JSONObject toolOptions, Long messageId, Long dialogueId, Long userId) {
//      获取redis中存储的工具信息
        String toolKey = toolOptions.getStr("toolKey");
        if (toolKey == null || toolKey.isEmpty()) {
            JSONObject jsonObject = StepMsgMakeUtil.makeCommonStepSend(STEP_ERROR, "工具调用流程异常，请重试。", messageId, dialogueId);
            webSocketUtil.sendToUser(userId.toString(), dialogueId.toString(), jsonObject);
            throw new IllegalArgumentException("toolKey is null");
        }
        String toolStr = bladeRedis.get(toolKey);
        JSONObject toolObject = JSONUtil.parseObj(toolStr);
        ToolInfoVO toolInfoVO = new ToolInfoVO();
        toolInfoVO.setToolClass(toolObject.getStr("toolClass"));
        toolInfoVO.setToolMethod(toolObject.getStr("toolMethod"));
        toolInfoVO.setToolName(toolObject.getStr("toolName"));
        toolInfoVO.setToolDesc(toolObject.getStr("toolDesc"));
        toolInfoVO.setType(toolObject.getInt("toolType"));
        toolInfoVO.setToolParams(toolObject.getBeanList("toolParam", ToolParamVO.class));

        toolInfoVO.getToolParams().forEach(toolParamVO -> {
//          添加消息
            ToolParamFieldVO message = new ToolParamFieldVO();
            message.setFieldName("message");
            message.setFieldValue(toolOptions.getStr("message"));
            message.setFieldType("java.lang.String");
//          添加工具key
            ToolParamFieldVO toolKeyField = new ToolParamFieldVO();
            toolKeyField.setFieldName("toolKey");
            toolKeyField.setFieldValue(toolKey);
            toolKeyField.setFieldType("java.lang.String");
            toolParamVO.getParamValue().forEach(paramValue -> paramValue.setFieldValue(toolOptions.getStr(paramValue.getFieldName())));
            toolParamVO.setParamFields(toolParamVO.getParamValue());
            toolParamVO.getParamFields().add(message);
            toolParamVO.getParamFields().add(toolKeyField);
        });
        return toolInfoVO;
    }


    /**
     * 根据给定的意图消息枚举、步骤名称、消息ID和对话ID创建一个意图记录对象。
     *
     * @param intentMessageEnum 意图消息枚举，包含意图位置、目标位置和工具工作流信息
     * @param stepName          步骤名称
     * @param messageId         消息ID
     * @param dialogueId        对话ID
     * @return 返回一个包含意图位置、目标位置、工具工作流、步骤名称、对话ID和消息ID的意图记录对象
     */
    public static IntentRecVo makeIntent(IntentMessageEnum intentMessageEnum, String stepName, Long messageId, Long dialogueId) {
        IntentRecVo intentRecVo = new IntentRecVo();
        intentRecVo.setIntentPosition(intentMessageEnum.getIntentPosition());
        intentRecVo.setTargetPosition(intentMessageEnum.getTargetPosition());
        intentRecVo.setToolWorkFlow(intentMessageEnum.getToolWorkFlow());
        intentRecVo.setStepName(stepName);
        intentRecVo.setDialogueId(dialogueId);
        intentRecVo.setMessageId(messageId);
        return intentRecVo;
    }
}
