package com.diup.chat.registry;

/**
 *
 *
 * @author zj
 * @date 2025/9/4
 * @description 智能服务-动作注册表
 */

import com.diup.chat.pojo.dto.ActionDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@AllArgsConstructor
@Getter
public enum DataServiceReplyActionRegistry {
    // 数据服务基本信息确认动作注册
    DATA_ACQUISITION_ACTION_DEMO("serviceInfoCheckAction", "数据服务基本信息确认动作",ActionReplyImplConstant.DATA_SERVICE_ACTION_REPLY_SERVICE_IMPL ,"serviceInfoCheckAction"),
    // 数据服务信息解析动作注册
    DATA_SERVICE_GEN_ACTION("serviceGenAction", "数据服务信息解析动作",ActionReplyImplConstant.DATA_SERVICE_ACTION_REPLY_SERVICE_IMPL ,"serviceGenAction"),
    // 数据服务创建动作注册
    DATA_SERVICE_CREATE_ACTION("serviceCreateAction", "数据服务创建动作",ActionReplyImplConstant.DATA_SERVICE_ACTION_REPLY_SERVICE_IMPL ,"serviceCreateAction"),
    // 服务接口更新动作注册
    DATA_SERVICE_SUBMIT("submitService", "服务接口更新",ActionReplyImplConstant.DATA_SERVICE_ACTION_REPLY_SERVICE_IMPL ,"submitService"),
    // 数据服务测试动作注册
    DATA_SERVICE_TEST_ACTION("serviceTestAction", "数据服务测试动作",ActionReplyImplConstant.DATA_SERVICE_ACTION_REPLY_SERVICE_IMPL ,"serviceTestAction"),
    ;
    // 动作编码(用于触发动作后的回调处理)
    private String actionCode;
    // 动作名称
    private String actionName;
    // 动作处理器(Spring Bean名称)
    private String actionHandler;
    // 动作处理方法(Bean中的具体方法名)
    private String actionHandlerMethod;


    /**
     * 将当前对象转换为ActionDTO对象
     *
     * @return 转换后的ActionDTO对象
     */
    public ActionDTO toActionDTO() {
        ActionDTO actionVO = new ActionDTO();
        actionVO.setActionCode(this.getActionCode());
        actionVO.setActionName(this.getActionName());
        actionVO.setActionHandler(this.getActionHandler());
        actionVO.setActionHandlerMethod(this.getActionHandlerMethod());
        return actionVO;
    }
    /**
     * 根据动作代码获取回复动作对象
     *
     * @param actionCode 动作代码
     * @return 如果找到对应的回复动作对象，则返回ActionDTO对象；否则返回null
     */
    public static ActionDTO getReplyAction(String actionCode) {
        // 遍历所有已注册的动作枚举值
        for (DataServiceReplyActionRegistry replyAction : DataServiceReplyActionRegistry.values()) {
            // 判断传入的动作编码是否与当前枚举项的动作编码相等
            if (actionCode.equals(replyAction.getActionCode())) {
                // 记录找到匹配动作的日志信息
                log.info("找到对应的回复动作对象，actionCode: {}",actionCode);
                // 如果匹配成功，将枚举项转换为ActionDTO对象并返回
                return replyAction.toActionDTO();
            }
        }
        // 如果没有找到匹配的动作编码，返回null
        return null;
    }
}
