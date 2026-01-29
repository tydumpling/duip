package com.diup.chat.controller;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.pojo.entity.AgentDialogue;
import com.diup.chat.service.impl.HistoryMakeSelectServiceImpl;
import jakarta.annotation.Resource;
import org.springblade.core.tool.api.R;
import org.springframework.web.bind.annotation.*;

import java.util.List;


/**
 * @author liuxu
 * @date 2025/7/3
 * @description
 */
@RestController
@RequestMapping("/history")
// 提供历史记录相关接口服务
public class HistoryController {

    /**
     * 历史记录选择服务实现类，提供历史记录相关操作功能
     */
    @Resource
    private HistoryMakeSelectServiceImpl historyMakeSelectService;


    /**
     * 获取历史记录列表。
     *
     * @param days 查询的天数，可以是"1"、"7"或"30"，分别表示最近1天、7天和30天的数据；默认为null，表示查询所有数据。
     * @return 返回包含历史记录列表的响应对象。
     */
    @GetMapping("/list")
    public R<List<AgentDialogue>> list(String days) {
        // 调用历史记录服务获取历史列表并返回结果
        return R.data(historyMakeSelectService.getHistoryList(days));
    }

    /**
     * 获取对话详情。
     *
     * 根据对话ID获取对话的详细信息。
     *
     * @param dialogueId 对话ID
     * @return 返回包含对话详情的响应对象
     */
    @GetMapping("/dialogue")
    public R<JSONObject> dialogue(@RequestParam Long dialogueId) {
        // 调用历史记录服务获取对话详情并返回结果
        return R.data(historyMakeSelectService.dialogueDetail(dialogueId));
    }

    /**
     * 更新对话信息。
     *
     * 通过POST请求接收一个AgentDialogue对象作为请求体，然后调用historyMakeSelectService的update方法更新对话信息。
     *
     * @param agentDialogue 包含更新信息的AgentDialogue对象
     * @return 返回更新结果的响应对象
     */
    @PostMapping("/update")
    public R<Object> update(@RequestBody AgentDialogue agentDialogue) {
        // 调用历史记录服务更新对话信息并返回结果
        return historyMakeSelectService.update(agentDialogue);
    }

    /**
     * 删除对话。
     *
     * 根据对话ID删除指定的对话。
     *
     * @param dialogueId 对话ID
     * @return 返回删除结果的响应对象
     */
    @GetMapping("/delete")
    public R<Boolean> delete(@RequestParam Long dialogueId) {
        // 调用历史记录服务删除对话并返回结果
        return historyMakeSelectService.delete(dialogueId);
    }

    /**
     * 更新消息
     *
     * 根据消息id与组件名称更新消息
     *
     * @return 根据消息id更新消息
     */
    @PostMapping("/updateMessage")
    public R<Boolean> updateMessage(@RequestBody ReceiveMsgDTO msgDTO) {
        // 从参数中提取服务VO对象
        Object o = msgDTO.getParams().get("data");
        // 调用历史记录服务删除对话并返回结果
        return historyMakeSelectService.updateMessage(msgDTO.getMessageId(), msgDTO.getActionCode(), JSONUtil.toJsonStr(o));
    }

}
