package com.diup.chat.controller;

import cn.hutool.json.JSONObject;
import com.diup.chat.utils.AgentUtil;
import org.springblade.core.tool.api.R;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * @author liuxu
 * @date 2025/10/31
 * @description
 */
@RestController
@RequestMapping("/intent")
// 提供意图标签相关接口服务
public class IntentLabelController {


    /**
     * 获取消息的标签信息
     *
     * 根据输入的消息内容，分析并提取相关的场景标签和动作标签，
     * 并确定用户已经表达的标签以及还可以选择的标签。
     *
     * @param message 用户输入的消息内容
     * @return 返回包含已有标签和可选标签信息的响应对象
     */
    @PostMapping("/getLabels")
    public R<JSONObject> getLabels(@RequestBody String message) {
        // 创建已有的标签列表
        List<String> hasLabels = new ArrayList<>();
        // 创建可选择的标签列表
        List<String> canLabels = new ArrayList<>();

        // 定义所有场景和动作列表
        List<String> allScenes = List.of("目录", "服务", "采集","指标");
        List<String> allActions = List.of("生成", "查询");

        // 调用AgentUtil工具类进行场景和动作匹配
        String sceneMatch = AgentUtil.queryBlocking("localhost:8081/langChain/sceneMatch", message);
        String actionMatch = AgentUtil.queryBlocking("localhost:8081/langChain/actionMatch", message);

//       配置已有的标签
        // 过滤出匹配的场景标签
        allScenes.stream().filter(sceneMatch::contains).forEach(hasLabels::add);
        // 过滤出匹配的动作标签
        allActions.stream().filter(actionMatch::contains).forEach(hasLabels::add);

//       配置可选择的标签
//       1.如果已有标签中没有场景中的任意一种
        // 检查是否包含任何场景标签
        boolean hasScene = allScenes.stream().anyMatch(hasLabels::contains);
        // 如果不包含任何场景标签，则添加所有场景标签到可选列表
        if (!hasScene) {
            canLabels.addAll(allScenes);
        }

//       2.如果已有标签中没有动作中的任意一种
        // 检查是否包含任何动作标签
        boolean hasAction = allActions.stream().anyMatch(hasLabels::contains);
        // 如果不包含任何动作标签，则添加所有动作标签到可选列表
        if (!hasAction) {
            canLabels.addAll(allActions);
        }

//       如果两个都没有，那只展示场景的
        // 如果既没有场景标签也没有动作标签，则清空可选列表并只添加场景标签
        if (!hasScene && !hasAction) {
            canLabels.clear();
            canLabels.addAll(allScenes);
        }
        // 创建结果对象
        JSONObject result = new JSONObject();
        // 设置已有的标签
        result.set("hasLabels", hasLabels);
        // 设置可选择的标签
        result.set("canLabels", canLabels);

        // 返回包含结果的响应对象
        return R.data(result);
    }
}
