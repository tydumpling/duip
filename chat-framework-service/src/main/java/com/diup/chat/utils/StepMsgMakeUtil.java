package com.diup.chat.utils;

import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.diup.chat.pojo.entity.AgentDialogueTaskNode;
import com.diup.chat.pojo.entity.NodeMsg;
import com.diup.chat.pojo.vo.IntentRecVo;
import com.diup.chat.service.impl.AgentDialogueTaskNodeServiceImpl;
import com.diup.component.depend.utils.NodeOrdeUtil;

/**
 * @author liuxu
 * @date 2025/5/21
 * @description
 */
public class StepMsgMakeUtil {

    private static final String  STEP_NAME = "stepName";
    private static final String  INTENT = "intent";
    private static final String  TARGET = "target";
    private static final String  MESSAGE_ID = "messageId";
    private static final String  DIALOGUE_ID = "dialogueId";
    private static final String  RESULT = "result";
    private static final String  STATUS = "status";

    private StepMsgMakeUtil() {
        //构造函数
    }

    /**
     * 返回意图识别消息
     *
     * @param intentRecVo 意图识别Vo
     * @return
     *
     * 示例用法:
     * IntentRecVo intentRecVo = new IntentRecVo();
     * JSONObject result = StepMsgMakeUtil.makeIntentSend(intentRecVo);
     */
    public static JSONObject makeIntentSend(IntentRecVo intentRecVo) {
        JSONObject msg = new JSONObject();
        // 如果intentRecVo不为空
        if (intentRecVo != null) {
            // 设置步骤名称
            msg.set(STEP_NAME, intentRecVo.getStepName());
            // 设置意图位置
            msg.set(INTENT, intentRecVo.getIntentPosition());
            // 设置目标位置
            msg.set(TARGET, intentRecVo.getTargetPosition());
            // 设置工作流程
            msg.set("flow", intentRecVo.getToolWorkFlow());
            // 设置消息ID
            msg.set(MESSAGE_ID, String.valueOf(intentRecVo.getMessageId()));
            // 设置对话ID
            msg.set(DIALOGUE_ID, String.valueOf(intentRecVo.getDialogueId()));

            // 创建NodeMsg对象
            var nodeMsg = new NodeMsg<>();
            // 设置节点成功状态为true
            nodeMsg.setNodeSuccess(true);
            // 设置节点组件为步骤名称
            nodeMsg.setNodeComponent(intentRecVo.getStepName());
            // 设置对话ID
            nodeMsg.setDialogueId(intentRecVo.getDialogueId());
            // 设置消息ID
            nodeMsg.setMessageId(intentRecVo.getMessageId());
            // 设置节点名称为"意图识别"
            nodeMsg.setNodeName("意图识别");
            // 设置节点消息为msg
            nodeMsg.setNodeMsg(msg);
            // 保存节点消息
            nodeSave(nodeMsg);
        }
        // 返回消息对象
        return msg;
    }


    /**
     * 返回其他消息如：普通步骤、错误步骤、结束标识等
     *
     * @param stepName   步骤名称《组件名称》
     * @param messageId  消息id
     * @param dialogueId 对话id
     * @return
     *
     * 示例用法:
     * JSONObject result = StepMsgMakeUtil.makeCommonStepSend("thinkingResult", "处理完成", 1L, 1L);
     */
    public static JSONObject makeCommonStepSend(String stepName, String message, Long messageId, Long dialogueId) {
        JSONObject msg = new JSONObject();
        JSONObject result = new JSONObject();
        result.set("message", message);
        msg.set(STEP_NAME, stepName);
        msg.set(RESULT, result);
        msg.set(MESSAGE_ID, String.valueOf(messageId));
        msg.set(DIALOGUE_ID, String.valueOf(dialogueId));
        var nodeMsg = new NodeMsg<>();
        String nodeName = switch (stepName) {
            case "thinkingResult" -> {
                nodeMsg.setNodeSuccess(true);
                yield "消息结果";
            }
            default -> {
                nodeMsg.setNodeSuccess(false);
                yield "异常步骤";
            }
        };
        nodeMsg.setNodeComponent(stepName);
        nodeMsg.setNodeName(nodeName);
        nodeMsg.setMessageId(messageId);
        nodeMsg.setDialogueId(dialogueId);
        nodeMsg.setNodeMsg(result);
        nodeSave(nodeMsg);
        return msg;
    }

    /**
     * 根据NodeMsg对象生成返回结果的JSONObject。
     *
     * @param nodeMsg NodeMsg对象，包含节点消息信息
     * @return 包含返回结果的JSONObject对象
     *
     * 示例用法:
     * NodeMsg<Object> nodeMsg = new NodeMsg<>();
     * JSONObject result = StepMsgMakeUtil.makeReturn(nodeMsg);
     */
    public static JSONObject makeReturn(NodeMsg<Object> nodeMsg) {
        JSONObject jsonObject = new JSONObject();
        if (nodeMsg.getNodeComponent().equals("createWorkFlow")) {
            JSONObject nodeMsg1 = nodeMsg.getNodeMsg();
            jsonObject.set("flow", nodeMsg1.get("flow"));
            jsonObject.set(INTENT, nodeMsg1.get(INTENT));
            jsonObject.set(TARGET, nodeMsg1.get(TARGET));
        } else {
            jsonObject.set(RESULT, nodeMsg.getNodeMsg());
        }
        jsonObject.set(STATUS, nodeMsg.isNodeSuccess());
        jsonObject.set(STEP_NAME, nodeMsg.getNodeComponent());
        jsonObject.set(DIALOGUE_ID, nodeMsg.getDialogueId());
        jsonObject.set(MESSAGE_ID, nodeMsg.getMessageId());
        return jsonObject;
    }

    /**
     * 处理异常结束流程，并生成相应的JSON对象。
     *
     * @param messageId 消息ID
     * @param dialogueId 对话ID
     * @return 包含处理结果的JSON对象
     *
     * 示例用法:
     * JSONObject result = StepMsgMakeUtil.errorEnd(1L, 1L);
     */
    public static JSONObject errorEnd(Long messageId, Long dialogueId) {

        JSONObject jsonObject = new JSONObject();
        JSONObject result = new JSONObject();
        result.set("end", "call");
        jsonObject.set(RESULT, result);
        jsonObject.set(STATUS, "失败");
        jsonObject.set(STEP_NAME, "end");
        jsonObject.set(DIALOGUE_ID, dialogueId);
        jsonObject.set(MESSAGE_ID, messageId);

        var nodeMsg = new NodeMsg<>();
        nodeMsg.setNodeComponent("end");
        nodeMsg.setNodeSuccess(false);
        nodeMsg.setDialogueId(dialogueId);
        nodeMsg.setMessageId(messageId);
        nodeMsg.setNodeName("异常结束");
        nodeMsg.setNodeMsg(result);
        nodeSave(nodeMsg);
        return jsonObject;
    }

    /**
     * 处理通用结束流程，并生成相应的JSON对象。
     *
     * @param messageId 消息ID
     * @param dialogueId 对话ID
     * @return 包含处理结果的JSON对象
     *
     * 示例用法:
     * JSONObject result = StepMsgMakeUtil.commonEnd(1L, 1L);
     */
    public  static JSONObject commonEnd(Long messageId, Long dialogueId) {

        // 创建JSONObject对象
        JSONObject jsonObject = new JSONObject();
        JSONObject result = new JSONObject();
        // 设置result对象中的"end"键对应的值为"call"
        result.set("end", "call");
        // 将result对象放入jsonObject的"result"键对应的值中
        jsonObject.set(RESULT, result);
        // 设置jsonObject对象中的"status"键对应的值为"成功"
        jsonObject.set(STATUS, "成功");
        // 设置jsonObject对象中的"step_name"键对应的值为"end"
        jsonObject.set(STEP_NAME, "end");
        // 设置jsonObject对象中的"dialogue_id"键对应的值为dialogueId
        jsonObject.set(DIALOGUE_ID, dialogueId);
        // 设置jsonObject对象中的"message_id"键对应的值为messageId
        jsonObject.set(MESSAGE_ID, messageId);

        // 创建NodeMsg对象
        var nodeMsg = new NodeMsg<>();
        // 设置nodeMsg对象中的"node_component"键对应的值为"end"
        nodeMsg.setNodeComponent("end");
        // 设置nodeMsg对象中的"node_success"键对应的值为false
        nodeMsg.setNodeSuccess(false);
        // 设置nodeMsg对象中的"dialogue_id"键对应的值为dialogueId
        nodeMsg.setDialogueId(dialogueId);
        // 设置nodeMsg对象中的"message_id"键对应的值为messageId
        nodeMsg.setMessageId(messageId);
        // 设置nodeMsg对象中的"node_name"键对应的值为"结束"
        nodeMsg.setNodeName("结束");
        // 设置nodeMsg对象中的"node_msg"键对应的值为result
        nodeMsg.setNodeMsg(result);
        // 调用nodeSave方法，传入nodeMsg对象
        nodeSave(nodeMsg);
        // 节点结束后固化当前消息（被注释的代码）
//      节点结束后固化当前消息
        // 返回jsonObject对象
        return jsonObject;
    }


    /**
     * 将字符串数据转换为NodeMsg对象，并调用makeReturn方法生成返回结果的JSONObject。
     *
     * @param data 包含节点消息的JSON字符串
     * @return 包含返回结果的JSONObject对象
     *
     * 示例用法:
     * String jsonData = "{\"nodeComponent\":\"test\",\"nodeSuccess\":true}";
     * JSONObject result = StepMsgMakeUtil.selectReturn(jsonData);
     */
    public static JSONObject selectReturn(String data) {
        var nodeMsg = JSONUtil.toBean(data, NodeMsg.class);
        return makeReturn(nodeMsg);
    }

    /**
     * 保存节点信息。
     *
     * 从Spring上下文中获取AgentDialogueTaskNodeServiceImpl对象，并创建AgentDialogueTaskNode实例。
     *
     * @param nodeMsg 包含节点信息的NodeMsg对象
     *
     * 示例用法:
     * NodeMsg<Object> nodeMsg = new NodeMsg<>();
     * StepMsgMakeUtil.nodeSave(nodeMsg);
     */
    public static void nodeSave(NodeMsg<Object> nodeMsg) {
        // 从Spring上下文中获取AgentDialogueTaskNodeServiceImpl对象
        AgentDialogueTaskNodeServiceImpl agentDialogueTaskNodeService = SpringUtil.getBean(AgentDialogueTaskNodeServiceImpl.class);
        // 创建AgentDialogueTaskNode实例
        AgentDialogueTaskNode agentDialogueTaskNode = new AgentDialogueTaskNode();
        // 设置AgentDialogueTaskNode实例的属性，包括消息ID
        agentDialogueTaskNode.setMessageId(nodeMsg.getMessageId());
        // 设置节点名称
        agentDialogueTaskNode.setNodeName(nodeMsg.getNodeName());
        // 设置节点组件
        agentDialogueTaskNode.setNodeComponent(nodeMsg.getNodeComponent());
        // 设置节点输出（将NodeMsg对象转换为JSON字符串）
        agentDialogueTaskNode.setNodeOutput(JSONUtil.toJsonStr(nodeMsg));
        // 设置节点状态
        agentDialogueTaskNode.setNodeState(nodeMsg.getNodeState());
        // 设置节点顺序
        Integer nodeOrder = NodeOrdeUtil.getNodeOrde(nodeMsg.getDialogueId(), nodeMsg.getMessageId());
        agentDialogueTaskNode.setNodeOrder(nodeOrder);
        // 调用AgentDialogueTaskNodeServiceImpl的saveNodeMsg方法保存节点信息
        agentDialogueTaskNodeService.saveNodeMsg(agentDialogueTaskNode);
    }


}
