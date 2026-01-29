package com.diup.chat.controller;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.diup.chat.pojo.entity.AgentDialogueMessage;
import com.diup.chat.service.IAgentDialogueMessageService;
import com.diup.chat.service.impl.DataAggregationActionReplyServiceImpl;
import com.diup.chat.service.impl.DataCatalogActionReplyServiceImpl;
import com.diup.chat.service.impl.DataServiceActionReplyServiceImpl;
import com.diup.chat.pojo.vo.ToolInfoVO;
import com.diup.chat.pojo.vo.ToolParamFieldVO;
import com.diup.chat.pojo.vo.ToolParamVO;
import com.diup.chat.pojo.vo.ToolTypeVo;
import jakarta.annotation.Resource;
import org.springblade.core.redis.cache.BladeRedis;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @author lhj
 * @date 2025年03月20日 14:32:22
 * @describe Dify数据接口类
 */
@RestController
@RequestMapping("/noauth/dify/data")
// 提供Dify相关的数据接口服务
public class DifyDataController {
    /**
     * Redis缓存服务，用于存储和获取工具相关信息
     */
    @Resource
    private BladeRedis bladeRedis;

    /**
     * 工具组件数组配置项，定义了可用的工具组件列表
     */
    @Value("${tool.cpnArr}")
    private String cpnArr;

    /**
     * 对话消息服务接口，提供对话消息相关操作功能
     */
    @Resource
    private IAgentDialogueMessageService agentDialogueMessageService;

    /**
     * 数据聚合动作回复服务实现类，处理数据聚合相关操作
     */
    @Resource
    private DataAggregationActionReplyServiceImpl dataAggregationActionReplyService;

    /**
     * 数据目录动作回复服务实现类，处理数据目录相关操作
     */
    @Resource
    private DataCatalogActionReplyServiceImpl dataCatalogActionReplyService;

    /**
     * 数据服务动作回复服务实现类，处理数据服务相关操作
     */
    @Resource
    private DataServiceActionReplyServiceImpl dataServiceActionReplyService;

    /**
     * 工具标识常量，用于构造Redis键的一部分
     */
    private static final String TOOL = ":tool-";

    /**
     * Agent工具标识常量前缀，用于构造Redis键的基础部分
     */
    private static final String AGENT_TOOLS = "agent:tools::";

    /**
     * 工具描述字段名常量
     */
    private static final String TOOL_DESC = "toolDesc";

    /**
     * 工具类型字段名常量
     */
    private static final String TOOL_TYPE = "toolType";

    /**
     * 获取所有工具信息。
     *
     * 从Redis中获取存储的工具信息，并封装成ToolInfoVO对象列表返回。
     * 工具信息按照"agent:tools::{toolCpn}:tool-{index}"的格式存储在Redis中，
     * 其中{toolCpn}为工具组件名称，{index}为工具在组件中的索引。
     *
     * @return 包含所有工具信息的ToolInfoVO对象列表
     */
    @GetMapping("/getTools")
    public List<ToolInfoVO> getTools() {
        // 创建工具信息列表
        List<ToolInfoVO> toolInfoVOList = new ArrayList<>();
        // 拆分工具组件数组
        String[] toolCpnArr = cpnArr.split(",");

        // 遍历所有工具组件
        for (String toolCpn : toolCpnArr) {
            // 获取单个组件下的所有工具
            List<ToolInfoVO> componentTools = getToolsForComponent(toolCpn);
            // 将组件工具添加到总列表中
            toolInfoVOList.addAll(componentTools);
        }

        // 返回所有工具信息列表
        return toolInfoVOList;
    }

    /**
     * 获取单个组件下的所有工具
     *
     * @param toolCpn 组件标识
     * @return 包含所有工具信息的List集合
     */
    // 获取单个组件下的所有工具
    private List<ToolInfoVO> getToolsForComponent(String toolCpn) {
        // 创建工具列表
        List<ToolInfoVO> tools = new ArrayList<>();
        // 初始化索引
        int index = 0;

        // 循环获取组件下的所有工具
        while (true) {
            // 构造Redis键
            String redisKey = AGENT_TOOLS + toolCpn + TOOL + index++;
            // 从Redis中获取工具信息
            String toolStr = bladeRedis.get(redisKey);

            // 如果获取不到工具信息，终止循环
            if (toolStr == null) {
                break;  // 遇到空值终止循环
            }

            // 解析工具信息并添加到列表中
            ToolInfoVO toolInfoVO = parseToolInfo(toolStr);
            tools.add(toolInfoVO);
        }

        // 返回工具列表
        return tools;
    }

    /**
     * 解析工具JSON数据并构建VO对象
     *
     * @param toolStr 工具JSON字符串
     * @return 构建好的ToolInfoVO对象
     */
    // 解析工具JSON数据并构建VO对象
    private ToolInfoVO parseToolInfo(String toolStr) {
        // 解析JSON字符串为JSONObject对象
        JSONObject toolObject = JSONUtil.parseObj(toolStr);
        // 创建ToolInfoVO对象
        ToolInfoVO toolInfoVO = new ToolInfoVO();

        // 设置基础属性
        toolInfoVO.setToolClass(toolObject.getStr("toolClass"));
        toolInfoVO.setToolMethod(toolObject.getStr("toolMethod"));
        toolInfoVO.setToolName(toolObject.getStr("toolName"));
        toolInfoVO.setToolDesc(toolObject.getStr(TOOL_DESC));

        // 处理嵌套参数
        List<ToolParamVO> toolParams = toolObject.getBeanList("toolParam", ToolParamVO.class);
        toolInfoVO.setToolParams(toolParams);

        // 清理参数结构
        processToolParameters(toolParams);

        // 返回构建好的ToolInfoVO对象
        return toolInfoVO;
    }

    /**
     * 清理工具参数结构
     *
     * @param toolParams 工具参数列表
     */
    // 清理工具参数结构
    private void processToolParameters(List<ToolParamVO> toolParams) {
        // 遍历所有工具参数
        for (ToolParamVO param : toolParams) {
            // 清空参数类型
            param.setParamType(null);  // 清空参数类型

            // 如果参数值不为空，清理参数值字段
            if (param.getParamValue() != null) {
                cleanParamValueFields(param.getParamValue());
            }
        }
    }

    /**
     * 清理参数字段
     *
     * @param fields 工具参数字段列表
     */
    // 清理参数字段
    private void cleanParamValueFields(List<ToolParamFieldVO> fields) {
        // 创建迭代器
        Iterator<ToolParamFieldVO> iterator = fields.iterator();
        // 遍历所有字段
        while (iterator.hasNext()) {
            // 获取当前字段
            ToolParamFieldVO field = iterator.next();
            // 清空字段类型
            field.setFieldType(null);  // 清空字段类型

            // 移除无效字段
            if (field.getFieldName() == null) {
                iterator.remove();
            }
        }
    }


    /**
     * 获取工具类型列表。
     *
     * 从Redis中获取所有工具信息，并根据工具组件名称进行分组，
     * 将同一工具组件下的工具信息封装成ToolTypeVo对象并添加到列表中。
     *
     * @return 返回包含所有工具类型信息的ToolTypeVo对象列表
     */
    @GetMapping("/getToolType")
    public List<ToolTypeVo> getToolsType(Integer toolType) {
        // 创建工具类型列表
        List<ToolTypeVo> toolTypeVos = new ArrayList<>();
        // 拆分工具组件数组
        String[] toolCpnArr = cpnArr.split(",");
        // 遍历所有工具组件
        for (int i = 0; i < toolCpnArr.length; i++) {
            // 获取当前工具组件
            String toolCpn = toolCpnArr[i];
            // 遍历组件下的工具（最多4个）
            for (int j = 0; j <= 3; j++) {
                // 构造Redis键
                String toolStr = bladeRedis.get(AGENT_TOOLS + toolCpn + TOOL + j);
                // 如果获取不到工具信息，跳过
                if (toolStr == null) {
                    continue;
                }
                // 解析JSON字符串为JSONObject对象
                JSONObject toolObject = JSONUtil.parseObj(toolStr);
                // 创建ToolTypeVo对象
                ToolTypeVo toolInfoVO = new ToolTypeVo();
                // 设置工具类型
                toolInfoVO.setToolType(toolObject.getInt(TOOL_TYPE));
                // 设置工具键
                toolInfoVO.setToolKey(AGENT_TOOLS + toolCpn + TOOL + j);
                // 设置工具名称
                toolInfoVO.setToolName(toolObject.getStr("toolName"));
                // 设置工具描述
                toolInfoVO.setToolDesc(toolObject.getStr(TOOL_DESC));
                // 将工具类型信息添加到列表中
                toolTypeVos.add(toolInfoVO);
            }
        }
        // 返回工具类型列表
        return toolTypeVos;
    }


    /**
     * 根据工具键获取工具参数字段信息。
     *
     * @param toolKey 工具键，多个工具键之间用逗号分隔
     * @return 返回包含工具参数字段信息的列表
     */
    @GetMapping("/getToolsByKey")
    public ToolInfoVO getToolByKey(@RequestParam String toolKey) {
        // 创建结果对象
        ToolInfoVO result = new ToolInfoVO();
        // 拆分工具体键
        List<String> keys = Arrays.asList(toolKey.split(","));
        // 创建工具信息列表
        List<ToolParamFieldVO> toolInfoVOList = new ArrayList<>();
        // 获取第一个工具体键
        String key = keys.get(0);
//      一般情况下只会匹配到一个
        // 从Redis中获取工具体信息
        String toolStr = bladeRedis.get(key);
        // 解析JSON字符串为JSONObject对象
        JSONObject toolObject = JSONUtil.parseObj(toolStr);
        // 获取工具参数列表
        List<ToolParamVO> toolParam = toolObject.getBeanList("toolParam", ToolParamVO.class);
//              一般只有一个，所以取第一个
        // 获取第一个工具参数
        ToolParamVO toolParamVO = toolParam.get(0);
        // 获取参数值列表
        List<ToolParamFieldVO> paramValue = toolParamVO.getParamValue();
        // 过滤掉字段名称为空的参数，并添加到工具信息列表中
        paramValue.stream().filter(paramField -> paramField.getFieldName() != null).forEach(paramField -> {
            // 创建工具参数字段VO对象
            ToolParamFieldVO toolParamFieldVO = new ToolParamFieldVO();
            // 设置字段描述
            toolParamFieldVO.setFieldDesc(paramField.getFieldDesc());
            // 设置字段名称
            toolParamFieldVO.setFieldName(paramField.getFieldName());
            // 如果字段名称不为空，添加到工具信息列表中
            if (paramField.getFieldName() != null)
                toolInfoVOList.add(toolParamFieldVO);
        });
        // 设置参数字段列表
        result.setParamFields(toolInfoVOList);
        // 设置工具描述
        result.setToolDesc(toolObject.getStr(TOOL_DESC));
        // 返回结果对象
        return result;
    }


    /**
     * 根据工具键和消息ID获取历史数据。
     *
     * @param toolKey 工具键，用于标识工具类型
     * @param messageId 消息ID，用于标识特定的消息
     * @return 返回对应的历史数据字符串，如果参数无效或工具键不匹配则返回空字符串
     */
    @GetMapping("/getHistoryDataByKey")
    public String getHistoryDataByKey(@RequestParam String toolKey, @RequestParam String messageId) {
        // 检查参数有效性
        if (toolKey == null || toolKey.isEmpty() ||  messageId == null || messageId.isEmpty()) {
            // 参数无效，返回空字符串
            return "";
        }
        // 根据工具体键返回对应的历史数据
        return switch (toolKey) {
            // 如果是对话历史工具体键，生成对话历史
            case "agent:tools::data-component-dialogue:tool-0" ->  makeDialogueHistory(Long.parseLong(messageId));
            // 默认情况返回空字符串
            default -> "";
        };
    }

    /**
     * 根据工具键和消息ID获取历史数据。
     *
     * @return 返回对应的历史数据字符串，如果参数无效或工具键不匹配则返回空字符串
     */
    @GetMapping("/getSelectList")
    public Map<String,String> getSelectList(@RequestParam String object, @RequestParam String propType) {
        // 根据对象类型返回对应的查询结果
        switch (object) {
            // 如果是采集对象
            case "aggregation" -> {
                // 调用数据采集服务查询对象
                return dataAggregationActionReplyService.aggregationQueryObjects(propType);
            }
            // 如果是目录对象
            case "catalog" -> {
                // 调用数据目录服务查询对象
                return dataCatalogActionReplyService.catalogQueryObjects(propType);
            }
            // 如果是服务对象
            case "service" -> {
                // 调用数据服务服务查询对象
                return dataServiceActionReplyService.serviceQueryObjects(propType);
            }
            // 默认情况抛出非法参数异常
            default -> throw new IllegalArgumentException("Invalid tool: " + object);
        }
    }

    /**
     * 根据消息ID生成对话历史记录。
     *
     * @param messageId 消息ID，用于查询与该消息相关的对话历史记录
     * @return 返回包含对话历史记录的字符串
     */
    private String makeDialogueHistory(Long messageId){
        //查询出与当前消息id的对话id相同的所有消息
        // 根据消息ID获取相关对话消息列表
        List<AgentDialogueMessage> messages = agentDialogueMessageService.listByMessageId(messageId);
        // 创建历史提示StringBuilder
        StringBuilder historyPrompt = new StringBuilder();
        // 如果消息列表不为空
        if (!messages.isEmpty()) {
            // 添加历史记录头部信息
            historyPrompt.append("结合用户之前输入的问题：\n").append("{");
            // 遍历所有消息
            messages.forEach(message -> {
                // 获取消息创建时间
                Date createTime = message.getCreateTime();
                // 格式化创建时间为字符串
                String createTimeStr = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(createTime);
                // 添加消息内容和时间到历史提示中
                historyPrompt.append(message.getMessageContent()).append("  ").append(createTimeStr).append("。").append("\n");
            });
            // 添加历史记录尾部信息
            historyPrompt.append("}").append("\n");
            // 添加回答提示
            historyPrompt.append("做出回答");
        }
        // 返回历史提示字符串
        return historyPrompt.toString();
    }
}
