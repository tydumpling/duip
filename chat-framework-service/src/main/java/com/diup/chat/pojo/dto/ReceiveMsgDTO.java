package com.diup.chat.pojo.dto;

import lombok.Data;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * @author lhj
 * @date 2025年03月20日 14:30:53
 * @describe 对话消息接收DTO
 */
@Data
@Component
public class ReceiveMsgDTO {
    /**
     * 所属会话ID
     */
    private Long dialogueId;
    /**
     * 接收消息
     */
    private String msg;
    /**
     * 对应回复消息ID
     */
    private Long messageId;
    /**
     * 用户ID
     */
    private Long userId;
    /**
     * 智能体编码
     */
    String agentCode;
    /**
     * 场景编码
     */
    String sceneCode;
    /**
     * 动作编码
     */
    String actionCode;
    /**
     * 是否深度思考
     */
    String isDeepThinking;

    /**
     * 业务实体
     */
    Map<String, Object> entity;

    /**
     * 当前参数
     */
    Map<String, Object> params;
}
