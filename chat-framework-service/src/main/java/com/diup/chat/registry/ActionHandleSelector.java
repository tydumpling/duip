package com.diup.chat.registry;


import com.diup.chat.pojo.dto.ActionDTO;

/**
 * @author lhj
 * @date 2025年03月07日 14:22:53
 * @describe 动作选择器，根据动作代码选择对应的回复动作对象
 */
public class ActionHandleSelector {

    private ActionHandleSelector(){
        //构造方法
    }

    /**
     * 根据动作代码选择对应的回复动作对象
     * 该方法会按顺序在各个动作注册表中查找匹配的动作处理器
     * 查找顺序：数据目录 -> 数据指标 -> 数据聚合 -> 数据服务
     *
     * @param actionCode 动作代码
     * @return 如果找到对应的回复动作对象，则返回ActionDTO对象；否则返回null
     */
    public static ActionDTO select(String actionCode) {
        // 在数据目录动作注册表中查找对应的动作处理器
        ActionDTO dataCatalogReplyAction = DataCatalogReplyActionRegistry.getReplyAction(actionCode);
        // 如果在数据目录中找到了对应的动作处理器，则直接返回
        if(dataCatalogReplyAction!=null){
            return dataCatalogReplyAction;
        }
        // 在数据指标动作注册表中查找对应的动作处理器
        ActionDTO dataIndicatorReplyAction = DataIndicatorReplyActionRegistry.getReplyAction(actionCode);
        // 如果在数据指标中找到了对应的动作处理器，则直接返回
        if(dataIndicatorReplyAction!=null){
            return dataIndicatorReplyAction;
        }
        // 在数据聚合动作注册表中查找对应的动作处理器
        ActionDTO dataAggregrationReplyAction = DataAggregrationReplyActionRegistry.getReplyAction(actionCode);
        // 如果在数据聚合中找到了对应的动作处理器，则直接返回
        if(dataAggregrationReplyAction!=null){
            return dataAggregrationReplyAction;
        }
        // 在数据服务动作注册表中查找对应的动作处理器
        return DataServiceReplyActionRegistry.getReplyAction(actionCode);
    }
}
