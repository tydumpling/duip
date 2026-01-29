package com.diup.chat.tools;

import cn.hutool.json.JSONObject;
import com.diup.chat.pojo.dto.QuestionParamDto;
import com.diup.chat.pojo.entity.NodeMsg;
import com.diup.chat.service.impl.HistoryMakeSelectServiceImpl;
import com.diup.chat.utils.StepMsgMakeUtil;
import com.diup.component.chat.dto.DialogueParamDTO;
import com.diup.component.common.props.DifyChatMessagesProperties;
import com.diup.component.depend.annotation.ToolType;
import com.diup.component.depend.dify.DifyChatMessagesRequest;
import com.diup.component.depend.enums.ToolTypeEnum;
import com.diup.component.depend.pojo.response.block.CmCompletionResponse;
import com.diup.component.depend.websocket.WebSocketUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springblade.core.tool.utils.SpringUtil;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * @author lhj
 * @date 2025年04月07日 15:56:48
 * @describe wu
 */
@Slf4j
@Service
public class AgentDialogueToolService {
    @Resource
    private WebSocketUtil webSocketUtil;

    @Resource
    private HistoryMakeSelectServiceImpl historyMakeSelectService;

    /**
     * 处理普通问询回答。
     *
     * 根据接收到的参数实体（QuestionParamDto），调用DifyChatMessagesRequest的chatMessagesBlocking方法进行问询回答，
     * 并将回答结果封装成NodeMsg对象返回。
     * 如果回答中包含"</think>"标签，则去除该标签及其之前的内容。
     * 在回答结果中，如果检索资源不为空，则提取datasetId和documentId；否则，这两个字段为null。
     * 最后，将回答结果通过WebSocket发送给用户，并保存NodeMsg对象到数据库，同时发送通用结束流程的JSON对象给用户。
     *
     * @param questionParamDto 参数实体，包含所需的所有参数信息
     * @return 包含回答结果的NodeMsg对象
     * @throws InterruptedException 如果在处理过程中发生中断异常，则抛出该异常
     */
    @ToolType(type = ToolTypeEnum.NORMAL, keyword = "tools-dialogue-normal-question")
    @Tool(name="普通问询回答",description = "普通问询回答，回答一些基本的问题")
    public NodeMsg<Object> normalQuestion(@RequestBody @ToolParam(description = "参数实体,包含所需的所有参数信息") QuestionParamDto questionParamDto){
        DialogueParamDTO dialogueParamDTO = questionParamDto.getDialogueParamDTO();
        Long userId = dialogueParamDTO.getUserId();
        Long dialogueId = dialogueParamDTO.getDialogueId();
        Long messageId = dialogueParamDTO.getMessageId();
        DifyChatMessagesProperties chatMessagesProperties = SpringUtil.getBean(DifyChatMessagesProperties.class);
        DifyChatMessagesRequest difyChatMessagesRequest = new DifyChatMessagesRequest(chatMessagesProperties.getNormalKey(), chatMessagesProperties.getUrl(), questionParamDto.getMessage());
        JSONObject params = new JSONObject();
        params.set("toolKey", "agent:tools::data-component-dialogue:tool-0");
        params.set("messageId", String.valueOf(messageId));
        CmCompletionResponse cmCompletionResponse = difyChatMessagesRequest.chatMessagesBlocking(params);
        String answer = cmCompletionResponse.getAnswer();


        NodeMsg<Object> nodeMsg = new NodeMsg<>();
        nodeMsg.setMessageId(messageId);
        nodeMsg.setDialogueId(dialogueId);
        String datasetId = null;
        String documentId = null;
        String THINK_END = "</think>";
        if (answer != null && answer.contains(THINK_END)) {
            int i = answer.indexOf(THINK_END);
            answer = answer.substring(i + THINK_END.length());
        }

        JSONObject jsonObject=new JSONObject();
        jsonObject.set("message",answer);
        jsonObject.set("datasetId",datasetId);
        jsonObject.set("documentId",documentId);
        nodeMsg.setNodeMsg(jsonObject);
        JSONObject resultObj = nodeMsg.getNodeMsg();
        resultObj.set("stepTitle", "基础问询结果");
        resultObj.set("extraText", nodeMsg.getNodeMsg().get("message"));
        nodeMsg.setNodeComponent("thinkingContentStep");
        log.info("基础问询结果:{}", resultObj);
        webSocketUtil.sendToUser(userId.toString(),dialogueId.toString(),StepMsgMakeUtil.makeReturn(nodeMsg));
        StepMsgMakeUtil.nodeSave(nodeMsg);
        JSONObject commonEnd = StepMsgMakeUtil.commonEnd(questionParamDto.getDialogueParamDTO().getDialogueId(), questionParamDto.getDialogueParamDTO().getMessageId());
        webSocketUtil.sendToUser(userId.toString(),dialogueId.toString(),commonEnd);
        return nodeMsg;
    }

}
