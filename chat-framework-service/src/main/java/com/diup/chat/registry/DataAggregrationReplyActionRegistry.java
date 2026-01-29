package com.diup.chat.registry;

import com.diup.chat.pojo.dto.ActionDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;

import static com.diup.chat.common.constant.CommonConstant.REPLY_ACTION_DATA_PREVIEW_QUERY_ACTION;

/**
 * @author lhj
 * @date 2025年03月05日 17:16:13
 * @describe 数据聚合-动作注册表
 */
@AllArgsConstructor
@Getter
public enum DataAggregrationReplyActionRegistry {
    // 数据预览动作注册
    TABLE_PREVIEW("tablePreview", REPLY_ACTION_DATA_PREVIEW_QUERY_ACTION,ActionReplyImplConstant.DATA_AGGREGATION_ACTION_REPLY_SERVICE_IMPL ,"tablePreview"),
    // 查询任务分页信息动作注册
    QUERY_TASK_PAGE("queryTaskPage", REPLY_ACTION_DATA_PREVIEW_QUERY_ACTION,ActionReplyImplConstant.DATA_AGGREGATION_ACTION_REPLY_SERVICE_IMPL ,"queryTaskPage"),
    // 查询任务实例日志动作注册
    TASK_INSTANCE_LOG("taskInstanceLog", REPLY_ACTION_DATA_PREVIEW_QUERY_ACTION,ActionReplyImplConstant.DATA_AGGREGATION_ACTION_REPLY_SERVICE_IMPL ,"taskInstanceLog"),
    // 根据ID删除任务动作注册
    DELETE_BY_ID("deleteTaskById", REPLY_ACTION_DATA_PREVIEW_QUERY_ACTION,ActionReplyImplConstant.DATA_AGGREGATION_ACTION_REPLY_SERVICE_IMPL ,"deleteById"),
    // 提交任务信息动作注册
    SUBMIT_TASK_VO("submitTaskVo", REPLY_ACTION_DATA_PREVIEW_QUERY_ACTION,ActionReplyImplConstant.DATA_AGGREGATION_ACTION_REPLY_SERVICE_IMPL ,"submitTaskVo"),
    // 创建数据表动作注册
    CREATE_TABLE("createTable", "数据表创建动作",ActionReplyImplConstant.DATA_AGGREGATION_ACTION_REPLY_SERVICE_IMPL ,"createTable"),
    // 生成采集任务动作注册
    GENERATE_COLLECTION_TASK("generateCollectionTask", "采集任务生成动作",ActionReplyImplConstant.DATA_AGGREGATION_ACTION_REPLY_SERVICE_IMPL ,"generateCollectionTask"),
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
        for (DataAggregrationReplyActionRegistry replyAction : DataAggregrationReplyActionRegistry.values()) {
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
