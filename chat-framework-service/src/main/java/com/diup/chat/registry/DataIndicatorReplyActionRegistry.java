package com.diup.chat.registry;

import com.diup.chat.pojo.dto.ActionDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author lhj
 * @date 2025年03月05日 17:16:13
 * @describe 数据指标-动作注册表
 */
@AllArgsConstructor
@Getter
public enum DataIndicatorReplyActionRegistry {
    // 数据指标基本信息查询动作注册
    DATA_INDICATOR_DATA_QUERY("indicatorDataQuery", "数据指标基本信息确认动作",ActionReplyImplConstant.DATA_INDICATOR_ACTION_REPLY_SERVICE_IMPL ,"indicatorDataQuery"),
    // 数据指标过程信息查询动作注册
    DATA_INDICATOR_PROCESS_QUERY("indicatorProcessQuery", "数据指标过程信息查询动作",ActionReplyImplConstant.DATA_INDICATOR_ACTION_REPLY_SERVICE_IMPL ,"indicatorProcessQuery"),
    // 数据指标过程信息列表查询动作注册
    DATA_INDICATOR_PROCESS_LIST("indicatorProcessList", "数据指标过程信息列表查询动作",ActionReplyImplConstant.DATA_INDICATOR_ACTION_REPLY_SERVICE_IMPL ,"indicatorProcessList"),
    // 制作模板数据动作注册
    DATA_MAKE_TEMPLATE_DATA("makeTemplateData", "数据指标过程信息查询动作",ActionReplyImplConstant.DATA_INDICATOR_ACTION_REPLY_SERVICE_IMPL ,"makeTemplateData"),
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
        for (DataIndicatorReplyActionRegistry replyAction : DataIndicatorReplyActionRegistry.values()) {
            // 判断传入的动作编码是否与当前枚举项的动作编码相等
            if (actionCode.equals(replyAction.getActionCode())) {
                // 如果匹配成功，将枚举项转换为ActionDTO对象并返回
                return replyAction.toActionDTO();
            }
        }
        // 如果没有找到匹配的动作编码，返回null
        return null;
    }

}
