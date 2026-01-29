package com.diup.chat.pojo.dto;

import lombok.Data;

/**
 * @author lhj
 * @date 2025年03月07日 11:13:51
 * @describe 动作DTO
 */
@Data
public class ActionDTO {
    // 动作编码(用于触发动作后的回调处理)
    private String actionCode;
    // 动作名称
    private String actionName;
    // 动作处理器
    private String actionHandler;
    // 动作处理方法
    private String actionHandlerMethod;
}
