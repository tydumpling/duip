package com.diup.chat.registry;

import com.diup.chat.pojo.dto.ActionDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author lhj
 * @date 2025年03月05日 17:16:13
 * @describe 数据目录-动作注册表
 */
@AllArgsConstructor
@Getter
public enum DataCatalogReplyActionRegistry {
    // 资源目录基本信息确认动作注册
    DATA_ACQUISITION_ACTION_DEMO("catalogInfoCheckAction", "资源目录基本信息确认动作",ActionReplyImplConstant.DATA_CATALOG_ACTION_REPLY_SERVICE_IMPL ,"catalogInfoCheckAction"),
    // 资源目录资源信息解析动作注册
    DATA_CATALOG_GEN_ACTION("catalogSourceGenAction", "资源目录资源信息解析动作",ActionReplyImplConstant.DATA_CATALOG_ACTION_REPLY_SERVICE_IMPL ,"catalogSourceGenAction"),
    // 资源目录生成动作注册
    DATA_CATALOG_CREATE_ACTION("catalogCreateAction", "资源目录生成动作",ActionReplyImplConstant.DATA_CATALOG_ACTION_REPLY_SERVICE_IMPL ,"catalogCreateAction"),
    // 资源目录审核动作注册
    DATA_CATALOG_OVERVIEW_ACTION("catalogOverviewAction", "资源目录审核动作",ActionReplyImplConstant.DATA_CATALOG_ACTION_REPLY_SERVICE_IMPL ,"catalogOverviewAction"),
    // 资源目录更新动作注册
    DATA_CATALOG_UPDATE_ACTION("catalogUpdateAction", "资源目录审核动作",ActionReplyImplConstant.DATA_CATALOG_ACTION_REPLY_SERVICE_IMPL ,"catalogUpdateAction"),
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
        for (DataCatalogReplyActionRegistry replyAction : DataCatalogReplyActionRegistry.values()) {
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
