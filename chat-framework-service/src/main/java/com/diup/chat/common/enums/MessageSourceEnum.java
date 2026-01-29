package com.diup.chat.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author lhj
 * @date 2025年03月20日 16:14:39
 * @describe 枚举类，消息来源
 */
@AllArgsConstructor
@Getter
public enum MessageSourceEnum {
    MESSAGE_SOURCE_AGENT("agent","智能体回复"),
    MESSAGE_SOURCE_USER("user","用户发送"),
    MESSAGE_SOURCE_ERROR("error","错误提示");
    /**
     * 消息来源编码
     */
    private String sourceCode;
    /**
     * 消息来源名称
     */
    private String sourceName;
}
