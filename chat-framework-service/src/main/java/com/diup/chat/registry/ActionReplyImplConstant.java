package com.diup.chat.registry;

/**
 * @author lhj
 * @date 2025年08月08日 17:05:00
 * @describe 动作回复实现类常量
 */
public class ActionReplyImplConstant {

    private ActionReplyImplConstant() {
        //私有构造方法，防止实例化
    }

    // 数据聚合动作回复服务实现类名
    static String DATA_AGGREGATION_ACTION_REPLY_SERVICE_IMPL = "dataAggregationActionReplyServiceImpl";
    // 数据目录动作回复服务实现类名
    static String DATA_CATALOG_ACTION_REPLY_SERVICE_IMPL = "dataCatalogActionReplyServiceImpl";
    // 数据服务动作回复服务实现类名
    static String DATA_SERVICE_ACTION_REPLY_SERVICE_IMPL = "dataServiceActionReplyServiceImpl";
    // 数据指标动作回复服务实现类名
    static String DATA_INDICATOR_ACTION_REPLY_SERVICE_IMPL = "dataIndicatorActionReplyServiceImpl";
}
