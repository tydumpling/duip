package com.diup.chat.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.diup.chat.common.constant.CommonConstant.INTENT_MESSAGE_FOLLOW_UP_TASK_RECOMMEND;

/**
 * 工具调用完成、意图识别 回调消息枚举 格式： “解析” + xxxxx + “完成”
 *
 * @author liuxu
 * @date 2025/5/6
 * @description
 */
@AllArgsConstructor
@Getter
public enum IntentMessageEnum {

    //系统信息资源生成目录
    CATALOG_STRUCTURED_DATA("catalogStructuredData","资源目录", "生成资源目录", new String[]{"目录基本信息配置工具", "目录资源信息配置工具", "目录生成工具", INTENT_MESSAGE_FOLLOW_UP_TASK_RECOMMEND}),
    SERVICE_STRUCTURED_DATA("serviceStructuredData","服务接口", "生成服务接口", new String[]{"服务基本信息配置工具", "服务资源信息配置工具", "服务生成工具", INTENT_MESSAGE_FOLLOW_UP_TASK_RECOMMEND}),
    MESSAGE_QUERY_INDICATORS_BY_TEMPLATE("indicatorsQueryByTemplate", "数据查询", "模板问数工具", new String[]{"指标信息匹配", "查询信息生成", "数据查询结果", "问题推荐"}),
    //采集数据到数据表
    AGGREGATION_TABLE("aggregationTable", "数据采集", "采集数据到数据表", new String[]{"采集信息查询工具", "采集任务确认", "采集结果展示", INTENT_MESSAGE_FOLLOW_UP_TASK_RECOMMEND}),
    //指标检索
    INDICATOR_TOOL("indicatorTool", "指标检索", "指标检索工具", new String[]{"指标检索查询", "指标检索查询结果", "问题推荐"});

    //匹配具体业务的实现流程
    private String flowName;

    //用户需求意图定位（一级意图）
    private String intentPosition;

    //意图定位下的具体目标（二级意图）
    private String targetPosition;

    //工具工作流程(顺序)
    private String[] toolWorkFlow;


    private static final Map<String, IntentMessageEnum> CACHE;

    static {
        CACHE = Arrays.stream(IntentMessageEnum.values()).collect(Collectors.toMap(IntentMessageEnum::getFlowName, Function.identity()));
    }

    /**
     * 根据给定的键获取对应的枚举实例。
     *
     * @param key 用于查找枚举实例的键。
     * @return 对应于给定键的枚举实例，如果找不到则返回null。
     */
    public static IntentMessageEnum of(String key) {
        return CACHE.get(key);
    }

}
