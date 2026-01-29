package com.diup.chat.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.diup.chat.dao.AgentDialogueMapper;
import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.pojo.entity.AgentDialogue;
import com.diup.chat.service.IAgentDialogueService;
import org.springblade.core.mp.base.BaseServiceImpl;
import org.springframework.stereotype.Service;

/**
 * @author lhj
 * @date 2025年03月21日 09:13:21
 * @describe 智能体对话服务实现类，用于处理与智能体对话相关的各种操作
 */
@Service
// 继承BaseServiceImpl基类，实现IAgentDialogueService接口
public class AgentDialogueServiceImpl extends BaseServiceImpl<AgentDialogueMapper, AgentDialogue> implements IAgentDialogueService {


    /**
     * 保存对话信息。
     *
     * 如果接收到的消息DTO中的对话ID为空，则创建一个新的AgentDialogue对象，并设置对话名称为接收到的消息内容。
     * 调用save方法保存该对象到数据库，如果保存成功，则返回新创建的对话ID；否则返回null。
     * 如果接收到的消息DTO中的对话ID不为空，则直接返回null。
     *
     * @param receiveMsgDTO 接收到的消息DTO对象
     * @return 返回新创建的对话ID（如果成功保存）或null（如果对话ID已存在或保存失败）
     */
    @Override
    public Long saveAgentDialogue(ReceiveMsgDTO receiveMsgDTO) {
        // 判断对话ID是否为空
        if(ObjectUtil.isNull(receiveMsgDTO.getDialogueId())){
            // 创建新的对话对象
            AgentDialogue agentDialogue = new AgentDialogue();
            // 设置对话名称为消息内容
            agentDialogue.setDialogueName(receiveMsgDTO.getMsg());
            // 设置会话ID为空字符串
            agentDialogue.setConversationId("");
            // 调用父类的save方法保存对话对象到数据库
            boolean save = this.save(agentDialogue);
            // 如果保存成功
            if(save){
                // 返回新创建的对话ID
                return agentDialogue.getId();
            }
        }
        // 如果对话ID不为空或者保存失败，返回null
        return null;
    }
}
