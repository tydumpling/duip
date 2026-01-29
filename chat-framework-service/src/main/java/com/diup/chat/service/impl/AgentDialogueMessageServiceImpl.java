package com.diup.chat.service.impl;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONObject;
import com.diup.chat.dao.AgentDialogueMessageMapper;
import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.pojo.entity.AgentDialogueMessage;
import com.diup.chat.service.IAgentDialogueMessageService;
import com.diup.chat.pojo.vo.ReplyMessageCarrier;
import jakarta.annotation.Resource;
import org.springblade.core.mp.base.BaseServiceImpl;
import org.springblade.core.tool.utils.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;

import static cn.hutool.core.date.DateTime.now;

/**
 * @author lhj
 * @date 2025年03月21日 09:13:21
 * @describe 智能体对话消息服务实现类，用于处理与智能体对话消息相关的各种操作
 */
@Service
public class AgentDialogueMessageServiceImpl extends BaseServiceImpl<AgentDialogueMessageMapper, AgentDialogueMessage> implements IAgentDialogueMessageService {
    /**
     * 对话消息线程池执行器，用于异步执行对话消息相关任务
     */
    @Resource
    @Qualifier("dialogueMessageExecutor")
    private ThreadPoolExecutor executor;

    /**
     * 智能体对话消息Mapper，用于访问数据库中的对话消息信息
     */
    @Autowired
    private AgentDialogueMessageMapper messageMapper;

    /**
     * 异步保存智能体对话消息
     *
     * @param replyMessageCarrier 智能体对话消息对象
     */
    public void saveReplyMessageAsync(ReplyMessageCarrier replyMessageCarrier){
        // 获取回复消息对象
        JSONObject replyMessageObj = replyMessageCarrier.getReplyMessageObj();
        // 将回复消息对象转换为字符串
        String messageContent = replyMessageObj.toString();
        // 创建一个新的智能体对话消息对象
        AgentDialogueMessage agentDialogueMessage = new AgentDialogueMessage();
        // 设置智能体对话消息的内容
        agentDialogueMessage.setMessageContent(messageContent);
        // 异步执行保存操作
        executor.execute(() -> this.save(agentDialogueMessage));
    }

    /**
     * 创建一个空消息。
     *
     * 如果接收到的消息DTO中的对话ID不为空，则获取该对话ID的下一个消息顺序编号，
     * 创建一个新的AgentDialogueMessage对象，设置其对话ID、消息来源和消息顺序编号，
     * 调用save方法保存该对象，并返回新创建的消息ID。
     *
     * 如果接收到的消息DTO中的对话ID为空，则返回null。
     *
     * @param receiveMsgDTO 接收到的消息DTO对象
     * @return 返回新创建的消息ID（如果对话ID不为空）或null（如果对话ID为空）
     */
    @Override
    public Long creatEmptyMessage(ReceiveMsgDTO receiveMsgDTO) {
        if(ObjectUtil.isNotNull(receiveMsgDTO.getDialogueId())){
            Integer messageNextOrder = messageMapper.getMessageNextOrder(receiveMsgDTO.getDialogueId());
            AgentDialogueMessage agentDialogueMessage = new AgentDialogueMessage();
            agentDialogueMessage.setDialogueId(receiveMsgDTO.getDialogueId());
            agentDialogueMessage.setMessageSource("agent");
            agentDialogueMessage.setMessageOrder(messageNextOrder);
            Map<String, Object> params = receiveMsgDTO.getParams();
//           如果有前置消息，则带上id
            if (ObjectUtil.isNotNull(params) && params.get("preMessageId") != null) {
                agentDialogueMessage.setPreMessageId(Long.parseLong(params.get("preMessageId").toString()));
            }
            this.save(agentDialogueMessage);
            return agentDialogueMessage.getId();
        }
        return null;
    }

    /**
     * 异步保存接收到的消息。
     *
     * @param receiveMsgDTO 接收到的消息DTO对象
     */
    @Override
    @Async
    public void saveReceiveMessageAsync(ReceiveMsgDTO receiveMsgDTO) {
        if (ObjectUtil.isNotNull(receiveMsgDTO.getDialogueId())) {
            Map<String, Object> params = receiveMsgDTO.getParams();
            Integer messageNetxOrder = messageMapper.getMessageNextOrder(receiveMsgDTO.getDialogueId());
            AgentDialogueMessage agentDialogueMessage = new AgentDialogueMessage();
            agentDialogueMessage.setDialogueId(receiveMsgDTO.getDialogueId());
            if (ObjectUtil.isNotNull(params) && StringUtil.isNotBlank((String) params.get("fileUrl"))) {
                String messageContent = receiveMsgDTO.getMsg() + "，附件地址：" + params.get("fileUrl") + "，文件名：" + params.get("fileName");
                agentDialogueMessage.setMessageContent(messageContent);
            } else {
                agentDialogueMessage.setMessageContent(receiveMsgDTO.getMsg());
            }
            agentDialogueMessage.setMessageSource("user");
            agentDialogueMessage.setMessageOrder(messageNetxOrder);

            agentDialogueMessage.setCreateUser(receiveMsgDTO.getUserId());
            agentDialogueMessage.setUpdateUser(receiveMsgDTO.getUserId());
            agentDialogueMessage.setCreateTime(now());
            agentDialogueMessage.setUpdateTime(now());
            this.save(agentDialogueMessage);
        }
    }

    /**
     * 更新消息状态
     *
     * @param messageId 消息的唯一标识符
     * @param status    消息的新状态
     */
    @Override
    public void updateMessageStatus(String messageId, String status) {
        baseMapper.updateMessageStatus(messageId, status);
    }

    /**
     * 根据消息ID查询对话消息列表。
     *
     * @param messageId 消息ID
     * @return 返回对应的对话消息列表
     */
    @Override
    public List<AgentDialogueMessage> listByMessageId(Long messageId) {
        return messageMapper.listByMessageId(messageId);
    }

    /**
     * 根据前置消息ID查询对话消息
     *
     * 通过前置消息ID在数据库中查找对应的对话消息记录
     *
     * @param preMessageId 前置消息ID
     * @return 返回查找到的对话消息对象，如果未找到则返回null
     */
    @Override
    public AgentDialogueMessage selectByPreMessage(Long preMessageId) {
        return baseMapper.selectByPreMessage(preMessageId);
    }


    /**
     * 根据对话ID获取对话消息列表。
     *
     * @param dialogueId 对话ID
     * @return 包含对话消息的列表
     */
    public List<AgentDialogueMessage> listByOrder(Long dialogueId) {
        return messageMapper.listByOrder(dialogueId);
    }
}
