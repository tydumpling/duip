package com.diup.chat.service.impl;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.pojo.entity.AgentDialogue;
import com.diup.chat.pojo.entity.AgentDialogueMessage;
import com.diup.chat.pojo.entity.AgentDialogueTaskNode;
import com.diup.chat.utils.StepMsgMakeUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springblade.core.oss.MinioTemplate;
import org.springblade.core.secure.BladeUser;
import org.springblade.core.secure.utils.AuthUtil;
import org.springblade.core.tool.api.R;
import org.springframework.stereotype.Service;

import javax.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;

/**
 * @author liuxu
 * @date 2025/7/3
 * @description 历史记录选择服务实现类，用于处理对话历史记录相关的各种操作
 */
@Slf4j
@Service
// 提供对话历史记录相关的各种操作功能
public class HistoryMakeSelectServiceImpl {

    /**
     * 智能体对话服务实现类，用于处理对话相关信息
     */
    @Resource
    private AgentDialogueServiceImpl agentDialogueService;

    /**
     * 智能体对话消息服务实现类，用于处理对话消息相关信息
     */
    @Resource
    private AgentDialogueMessageServiceImpl agentDialogueMessageService;

    /**
     * 智能体对话任务节点服务实现类，用于处理对话任务节点相关信息
     */
    @Resource
    private AgentDialogueTaskNodeServiceImpl agentDialogueTaskNodeService;

    /**
     * MinIO模板类，用于与MinIO对象存储服务进行交互
     */
    @Resource
    private MinioTemplate minioTemplate;

    private static final String MINIO_ARKC_BUCKET = "data-agent";
    private static final String ADDRESS = "，附件地址：";
    private static final String PROPS = "props";
    private static final String RESULT = "result";

    /**
     * 获取历史对话列表。
     * <p>
     * 根据用户ID和天数获取历史对话列表。如果用户未登录，则返回所有历史对话；如果用户已登录，则返回该用户的历史对话。
     *
     * @param days 查询的天数，可以是"1"、"7"或"30"，分别表示最近1天、7天和30天的数据，默认为查询所有数据。
     * @return 返回包含历史对话的列表。
     */
    public List<AgentDialogue> getHistoryList(String days) {
//       判断下有没有登陆，如果没有登陆，就直接返回所有，如果有登陆，就返回登陆用户的
        // 获取当前登录用户信息
        BladeUser user = AuthUtil.getUser();
        // 声明用户ID变量
        Long userId = null;
        // 如果用户已登录，获取用户ID
        if (ObjectUtil.isNotNull(user)) {
            userId = user.getUserId();
        }
        // 创建查询条件包装器
        QueryWrapper<AgentDialogue> queryWrapper = new QueryWrapper<>();
        // 如果用户未登录，返回空列表
        if (ObjectUtil.isNull(userId)) {
            return new ArrayList<>();
        }
        // 如果天数参数不为空，根据不同的天数设置查询条件
        if (ObjectUtil.isNotNull(days)) {
            switch (days) {
                case "1":
                    queryWrapper.apply("create_time >= DATE_SUB(NOW(), INTERVAL 1 DAY)");
                    break;
                case "7":
                    queryWrapper.apply("create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)");
                    break;
                case "30":
                    queryWrapper.apply("create_time >= DATE_SUB(NOW(), INTERVAL 30 DAY)");
                    break;
                default:
                    // 默认查询所有数据
                    break;
            }
        }
        // 设置查询条件：创建用户、对话名称不为空、未删除、按创建时间倒序排列、限制50条记录
        queryWrapper.eq("create_user", userId);
        queryWrapper.isNotNull("dialogue_name");
        queryWrapper.eq("is_deleted", 0);
        queryWrapper.orderByDesc("create_time");
        queryWrapper.last("limit 50");
        // 执行查询并返回结果
        return agentDialogueService.list(queryWrapper);
    }


    /**
     * 根据消息ID生成消息内容。
     * <p>
     * 从数据库中获取指定消息ID对应的所有任务节点，按照节点顺序遍历每个节点。
     * 如果节点组件为"thinking"，则生成包含思考内容的输出实体，并将其添加到JSON数组中。
     * 如果节点组件为"end"，则不执行任何操作。
     * 对于其他节点组件，解析节点输出，并根据解析结果生成输出实体，然后将其添加到JSON数组中。
     * 最后，将JSON数组转换为字符串，更新消息内容，并根据最后一个节点的状态更新消息结束状态。
     *
     * @param messageId 消息ID
     */
    public void makeMessageContent(@NotNull Long messageId) {
//       获取到当前对话消息下的所有节点
        // 创建查询条件包装器
        QueryWrapper<AgentDialogueTaskNode> queryWrapper = new QueryWrapper<>();
        // 设置查询条件：消息ID相等，按节点顺序升序排列
        queryWrapper.eq("message_id", messageId);
        queryWrapper.orderByAsc("node_order");
//      根据排序字段从低到高获取列表
        // 执行查询获取任务节点列表
        List<AgentDialogueTaskNode> taskNodeList = agentDialogueTaskNodeService.list(queryWrapper);

//      取最新一条消息的关键步骤状态作为当前消息的关键步骤状态
        // 获取最后一个任务节点
        AgentDialogueTaskNode lastNode = taskNodeList.get(taskNodeList.size() - 1);

        // 创建JSON数组用于存储节点输出
        JSONArray jsonArray = new JSONArray();
        // 遍历所有任务节点
        for (AgentDialogueTaskNode taskNode : taskNodeList) {
            // 获取节点组件名称
            String name = taskNode.getNodeComponent();
            // 如果是思考节点
            if ("thinking".equals(name)) {
                // 获取节点输出内容
                String thinkingContent = taskNode.getNodeOutput();
                // 创建输出实体对象
                JSONObject outputEntity = new JSONObject();
                // 创建结果对象
                JSONObject result = new JSONObject();
                // 设置思考内容和处理状态
                result.set("thinkingContent", thinkingContent);
                result.set("processState", 1);
                // 设置输出实体的名称和属性
                outputEntity.set("name", "thinkingProcess");
                outputEntity.set(PROPS, result);
                // 将输出实体添加到JSON数组中
                jsonArray.add(outputEntity);
            } else if (!"end".equals(name)) {
                // 如果不是结束节点，处理其他类型的节点
                // 获取节点输出内容
                String json = taskNode.getNodeOutput();
                // 创建输出实体对象
                JSONObject outputEntity = new JSONObject();
                // 创建属性数据对象
                JSONObject propData = new JSONObject();
                // 解析节点输出内容
                JSONObject entries = StepMsgMakeUtil.selectReturn(json);
                // 设置数据内容
                propData.set("data", entries);
                // 设置输出实体的名称和属性
                outputEntity.set("name", name);
                outputEntity.set(PROPS, propData);
                // 将输出实体添加到JSON数组中
                jsonArray.add(outputEntity);
            }
        }
        // 将JSON数组转换为字符串
        String messageContent = jsonArray.toString();
        // 创建对话消息对象
        AgentDialogueMessage agentDialogueMessage = new AgentDialogueMessage();
        // 设置消息内容
        agentDialogueMessage.setMessageContent(messageContent);
        // 设置消息ID
        agentDialogueMessage.setId(messageId);
        // 设置结束状态为最后一个节点的状态
        agentDialogueMessage.setEndStatus(lastNode.getNodeState());
        // 记录日志
        log.info("构建消息历史：{}", messageContent);
        // 更新消息内容
        agentDialogueMessageService.updateById(agentDialogueMessage);
    }


    /**
     * 获取对话详情。
     * <p>
     * 根据对话ID，获取对话的详细信息，包括对话名称、创建时间和对话内容。
     * 对话内容按照消息顺序排列，每条消息包含消息ID、发送方（用户或系统）、消息内容（问题或组件）和时间戳。
     * 如果消息包含订单ID，则将其添加到消息中。
     *
     * @param dialogueId 对话ID
     * @return 包含对话详情的JSON对象
     */
    public JSONObject dialogueDetail(Long dialogueId) {
        // 创建结果对象
        JSONObject result = new JSONObject();
        // 创建JSON数组用于存储消息内容
        JSONArray jsonArray = new JSONArray();
        // 根据对话ID获取对话信息
        AgentDialogue byId = agentDialogueService.getById(dialogueId);
        // 根据对话ID获取消息列表
        List<AgentDialogueMessage> list = agentDialogueMessageService.listByOrder(dialogueId);
        // 遍历所有消息
        list.forEach(agentDialogueMessage -> {
            // 创建消息对象
            JSONObject jsonObject = new JSONObject();
            // 设置消息ID
            jsonObject.set("id", agentDialogueMessage.getId());
            // 如果是用户发送的消息
            if ("user".equals(agentDialogueMessage.getMessageSource())) {
                // 获取消息内容
                String messageContent = agentDialogueMessage.getMessageContent();
                // 设置为用户消息标识
                jsonObject.set("isUser", true);
                // 如果消息内容不为空且包含附件地址
                if (CharSequenceUtil.isNotEmpty(messageContent) && messageContent.contains(ADDRESS) && messageContent.split(ADDRESS).length > 1) {
                    // 分离问题和附件地址
                    String ques = messageContent.split(ADDRESS)[0];
                    String url = messageContent.split(ADDRESS)[1];
                    // 设置问题内容
                    jsonObject.set("question", ques);
                    // 处理文件消息
                    makeFileMsg(jsonObject, url);
                } else {
                    // 设置问题内容
                    jsonObject.set("question", messageContent);
                }
            } else {
                // 如果是系统发送的消息
                // 设置为非用户消息标识
                jsonObject.set("isUser", false);
                // 解析消息内容为JSON数组
                JSONArray array = JSONUtil.parseArray(agentDialogueMessage.getMessageContent());
//               处理消息状态字段，使其与传回前端对话的消息状态保持一致
                // 处理消息状态
                messageStatus(agentDialogueMessage, array);
//               处理目录基本消息的参数回填
                // 处理目录参数任务
                catalogParamTask(agentDialogueMessage, array);
                // 设置组件内容
                jsonObject.set("components", array);
            }
            // 设置时间戳
            jsonObject.set("timestamp", agentDialogueMessage.getCreateTime().getTime());
            // 将消息对象添加到JSON数组中
            jsonArray.add(jsonObject);
        });
        // 设置对话内容
        result.set("content", jsonArray);
        // 设置创建时间
        result.set("datetime", byId.getCreateTime().getTime());
        // 设置对话名称
        result.set("name", byId.getDialogueName());
        // 返回结果
        return result;
    }

    /**
     * 目录参数任务处理
     * <p>
     * 检查消息内容是否包含"CreateTask"，如果包含则进行参数回填处理
     *
     * @param agentDialogueMessage 对话消息对象
     * @param array                消息组件数组
     */
    private void catalogParamTask(AgentDialogueMessage agentDialogueMessage, JSONArray array) {
        // 如果数组不为空且消息内容不为空且包含"CreateTask"
        if (!array.isEmpty() &&
                ObjectUtil.isNotNull(agentDialogueMessage.getMessageContent()) &&
                agentDialogueMessage.getMessageContent().contains("CreateTask")) {
//                  找到前置消息进行参数回填
            // 获取当前消息ID
            Long preMessageId = agentDialogueMessage.getId();
            // 根据前置消息ID查找后续消息
            AgentDialogueMessage nextMessage = agentDialogueMessageService.selectByPreMessage(preMessageId);
            // 如果后续消息不为空
            if (ObjectUtil.isNotNull(nextMessage)) {
                // 解析后续消息内容为JSON数组
                JSONArray nextArray = JSONUtil.parseArray(nextMessage.getMessageContent());
//               从后置消息中拿到需要进行回填的参数
                // 从后续数组中获取参数
                JSONObject json = forNextArray(nextArray);
//                进行参数回填
                // 为当前数组设置参数
                forCurrentArray(array, json);
            }
        }
    }

    /**
     * 为当前数组设置参数
     * <p>
     * 遍历数组中的对象，找到name为"CreateTask"的对象，并为其设置结果参数
     *
     * @param array 组件数组
     * @param json  参数JSON对象
     */
    private static void forCurrentArray(JSONArray array, JSONObject json) {
        // 如果参数JSON对象为空，直接返回
        if (ObjectUtil.isEmpty(json)) return;
        // 遍历数组中的对象
        for (Object o : array) {
            // 转换为JSON对象
            JSONObject content = (JSONObject) o;
            // 如果内容为空或不包含必要的属性，跳过
            if (content == null || !content.containsKey(PROPS) || !content.containsKey("name")) continue;
            // 如果名称不是"CreateTask"，跳过
            if (!CharSequenceUtil.equals(content.getStr("name"), "CreateTask")) continue;
            // 获取属性对象
            JSONObject props = (JSONObject) content.get(PROPS);
            // 如果属性为空或不包含"data"，跳过
            if (props == null || !props.containsKey("data")) continue;
            // 获取数据对象
            JSONObject data = (JSONObject) props.get("data");
            // 如果数据对象不为空
            if (data != null) {
                // 设置结果参数
                data.set(RESULT, json);
                // 更新属性和内容
                props.set("data", data);
                content.set(PROPS, props);
            }
        }
    }

    /**
     * 从下一个数组中获取参数
     * <p>
     * 遍历数组中的对象，找到name为"zymlConfig"的对象，并从中提取结果参数
     *
     * @param nextArray 下一个组件数组
     * @return 提取到的参数JSON对象
     */
    private static JSONObject forNextArray(JSONArray nextArray) {
        // 创建参数JSON对象
        JSONObject json = new JSONObject();
        // 遍历数组中的对象
        for (Object msg : nextArray) {
            // 转换为JSON对象
            JSONObject content = (JSONObject) msg;
            // 如果内容为空或不包含必要的属性，跳过
            if (content == null || !content.containsKey(PROPS) || !content.containsKey("name")) continue;
            // 如果名称不是"zymlConfig"，跳过
            if (!CharSequenceUtil.equals(content.getStr("name"), "zymlConfig")) continue;
            // 获取属性对象
            JSONObject props = (JSONObject) content.get(PROPS);
            // 如果属性为空或不包含"data"，跳过
            if (props == null || !props.containsKey("data")) continue;
            // 获取数据对象
            JSONObject data = (JSONObject) props.get("data");
            // 如果数据对象不为空
            if (data != null) {
                // 从数据中获取结果
                json = (JSONObject) data.get(RESULT);
            }
        }
        // 返回参数JSON对象
        return json;
    }

    /**
     * 消息状态处理
     * <p>
     * 为消息数组中的对象设置消息状态字段
     *
     * @param agentDialogueMessage 对话消息对象
     * @param array                消息组件数组
     */
    private static void messageStatus(AgentDialogueMessage agentDialogueMessage, JSONArray array) {
        // 如果数组不为空且消息状态不为空
        if (!array.isEmpty() && ObjectUtil.isNotNull(agentDialogueMessage.getMessageStatus())) {
            // 遍历数组中的对象
            for (Object msg : array) {
                // 转换为JSON对象
                JSONObject content = (JSONObject) msg;
                // 如果内容为空或不包含PROPS属性，跳过
                if (content == null || !content.containsKey(PROPS)) continue;
                // 获取属性对象
                JSONObject props = (JSONObject) content.get(PROPS);
                // 如果属性为空或不包含"data"，跳过
                if (props == null || !props.containsKey("data")) continue;
                // 获取数据对象
                JSONObject data = (JSONObject) props.get("data");
                // 如果数据对象不为空
                if (data != null) {
                    // 将数据对象转换为JSON对象
                    JSONObject dataJson = JSONUtil.parseObj(data);
                    // 设置消息状态
                    dataJson.set("messageStatus", agentDialogueMessage.getMessageStatus());
                    // 更新属性和内容
                    props.set("data", dataJson);
                    content.set(PROPS, props);
                }
            }
        }
    }

    /**
     * 更新对话信息。
     * <p>
     * 如果传入的AgentDialogue对象或其id、dialogueName属性为空，则返回失败响应；
     * 否则，更新数据库中对应的对话信息，并返回成功响应。
     *
     * @param agentDialogue 要更新的对话信息对象
     * @return 更新结果，成功返回R.success()，失败返回R.fail("参数不完整")
     */
    public R<Object> update(AgentDialogue agentDialogue) {
        // 检查参数完整性
        if (ObjectUtil.isNull(agentDialogue) || ObjectUtil.isNull(agentDialogue.getId()) || ObjectUtil.isNull(agentDialogue.getDialogueName())) {
            // 参数不完整，返回失败响应
            return R.fail("参数不完整");
        }
        // 更新对话信息
        agentDialogueService.updateById(agentDialogue);
        // 返回成功响应
        return R.success();
    }

    /**
     * 删除对话。
     * <p>
     * 根据对话ID删除对应的对话信息，并返回删除结果。
     *
     * @param dialogueId 对话ID
     * @return 删除结果，如果删除成功，则返回R.data(true)；如果删除失败，则返回R.data(false)
     */
    public R<Boolean> delete(Long dialogueId) {
        // 删除对话信息并返回结果
        return R.data(agentDialogueService.removeById(dialogueId));
    }

    /**
     * 构造文件消息
     * <p>
     * 根据文件URL解析文件信息，并设置到结果JSON对象中
     *
     * @param result 结果JSON对象
     * @param url    文件URL
     */
    public void makeFileMsg(JSONObject result, String url) {
        // 解析文件URL和文件名
        String[] urlSplit = url.split("，文件名：");
        // 如果分割后长度为0，直接返回
        if (urlSplit.length == 0) {
            return;
        }
        // 获取文件URL
        String fileUrl = urlSplit[0];
        // 获取文件名
        String fileName = urlSplit.length > 1 ? urlSplit[1] : url.substring(url.lastIndexOf("/") + 1);

        // 设置文件基本信息
        result.set("fileUrl", fileUrl);
        result.set("fileName", fileName);
        result.set("fileType", fileName.substring(fileName.lastIndexOf(".") + 1));

        // 如果文件URL包含MINIO_ARKC_BUCKET
        if (fileUrl.split(MINIO_ARKC_BUCKET).length > 1) {
            // 获取URI
            String uri = fileUrl.split(MINIO_ARKC_BUCKET)[1];
			// TODO 暂时注释
//            try (InputStream inputStream = minioTemplate.statFileStream(CommonConstant.MINIO_ARKC_BUCKET, uri)) {
////            获取文件大小
//                // 创建字节数组输出流
//                ByteArrayOutputStream arrayOutputStream = new ByteArrayOutputStream();
//                // 写入输入流的所有字节
//                arrayOutputStream.write(inputStream.readAllBytes());
//                // 设置文件大小
//                result.set("fileSize", arrayOutputStream.size());
//            } catch (Exception e) {
//                // 打印异常堆栈
//                e.printStackTrace();
//            }
        }
    }

    /**
     * 更新目录历史记录
     * <p>
     * 根据接收的消息DTO中的参数更新目录、采集任务和服务的历史记录
     *
     * @param receiveMsgDTO 接收的消息DTO对象
     */
    public void catalogHistoryUpdate(ReceiveMsgDTO receiveMsgDTO) {
		// TODO 暂时注释
////      目标
//        // 从参数中获取目录DTO对象
//        CatalogDTO catalog = MapUtil.get(receiveMsgDTO.getParams(), "catalog", CatalogDTO.class);
////      采集
//        // 从参数中获取采集任务VO对象
//        CollectTaskVO collectTaskVO = MapUtil.get(receiveMsgDTO.getParams(), "collectTaskVo", CollectTaskVO.class);
////      服务
//        // 从参数中获取服务VO对象
//        GenWebServiceVO serviceVO = MapUtil.get(receiveMsgDTO.getParams(), "service", GenWebServiceVO.class);
////       处理参数问题
//        // 如果采集任务VO不为空且名称不为空
//        if (ObjectUtil.isNotNull(collectTaskVO) && CharSequenceUtil.isNotEmpty(collectTaskVO.getName())) {
//            // 去除名称首尾空格
//            collectTaskVO.setTaskName(collectTaskVO.getName().trim());
//        }
        // 获取消息ID
        Long messageId = receiveMsgDTO.getMessageId();
        // 创建对话消息对象
        AgentDialogueMessage agentDialogueMessage = new AgentDialogueMessage();
        // 设置消息ID
        agentDialogueMessage.setId(messageId);
        // 根据ID获取对话消息
        AgentDialogueMessage byId = agentDialogueMessageService.getById(agentDialogueMessage);
        // 如果对话消息不为空
        if (ObjectUtil.isNotNull(byId)) {
            // 获取消息内容
            String messageContent = byId.getMessageContent();
            // 解析消息内容为JSON数组
            JSONArray content = JSONUtil.parseArray(messageContent);
            // 遍历内容数组
            for (Object o : content) {
                // 转换为JSON对象
                JSONObject jsonObject = (JSONObject) o;
                // 如果名称不是"CheckDetail"，跳过
                if (!CharSequenceUtil.equals(jsonObject.getStr("name"), "CheckDetail")) {
                    continue;
                }
                // 获取属性对象
                JSONObject props = jsonObject.getJSONObject(PROPS);
                // 获取数据对象
                JSONObject data = props.getJSONObject("data");
                // 如果数据为空，跳过
                if (ObjectUtil.isNull(data)) {
                    continue;
                }
                // 获取结果对象
                JSONObject result1 = data.getJSONObject(RESULT);
                // 如果结果为空，跳过
                if (ObjectUtil.isNull(result1)) {
                    continue;
                }
				// TODO 暂时注释
                // 设置数据到结果对象中
//                setData2Result(result1, catalog, collectTaskVO, serviceVO);
            }
            // 更新消息内容
            byId.setMessageContent(JSONUtil.toJsonStr(content));
        }
        // 更新对话消息
        agentDialogueMessageService.updateById(byId);
    }

	// TODO 暂时注释
//    /**
//     * 设置数据到结果对象中
//     * <p>
//     * 根据不同类型（目录、采集任务、服务）将相应的对象设置到结果数组中
//     *
//     * @param result1       结果JSON对象
//     * @param catalog       目录DTO对象
//     * @param collectTaskVO 采集任务VO对象
//     * @param serviceVO     服务VO对象
//     */
//    private void setData2Result(JSONObject result1, CatalogDTO catalog, CollectTaskVO collectTaskVO, GenWebServiceVO serviceVO) {
//        // 创建JSON数组
//        JSONArray array = new JSONArray();
//        // 如果结果为空或不包含RESULT属性，直接返回
//        if (ObjectUtil.isNull(result1) || !result1.containsKey(RESULT)) {
//            return;
//        }
//
//        // 获取结果数组
//        JSONArray result2 = result1.getJSONArray(RESULT);
//        // 如果结果数组为空，直接返回
//        if (ObjectUtil.isEmpty(result2)) {
//            return;
//        }
//
//        // 如果不包含"type"属性，直接返回
//        if (!result1.containsKey("type")) {
//            return;
//        }
//        // 遍历结果数组
//        for (Object o2 : result2) {
//            // 转换对象
//            Object pojo = convertObj2Pojo(o2, result1.getStr("type"), catalog, collectTaskVO, serviceVO);
//            // 如果转换后的对象为空，跳出循环
//            if (ObjectUtil.isNull(pojo)) {
//                break;
//            }
//
//            // 根据对象类型进行处理
//            if (pojo instanceof CatalogDTO) {
//                // 如果是目录DTO类型
//                array.addAll(result2);
//                array.remove(o2);
//                array.add(catalog);
//                break;
//            } else if (pojo instanceof CollectTaskVO) {
//                // 如果是采集任务VO类型
//                array.addAll(result2);
//                array.remove(o2);
//                array.add(collectTaskVO);
////              根据创建时间降序排列
//                array.sort((o3, o4) -> {
//                    CollectTaskVO task3 = JSONUtil.toBean((JSONObject) o3, CollectTaskVO.class);
//                    CollectTaskVO task4 = JSONUtil.toBean((JSONObject) o4, CollectTaskVO.class);
//                    return task4.getCreateTime().compareTo(task3.getCreateTime());
//                });
//                break;
//            } else if (pojo instanceof GenWebServiceVO) {
//                // 如果是服务VO类型
//                array.addAll(result2);
//                array.remove(o2);
//                array.add(serviceVO);
//                //根据创建时间降序排列
//                array.sort((o3, o4) -> {
//                    GenWebServiceVO service3 = JSONUtil.toBean((JSONObject) o3, GenWebServiceVO.class);
//                    GenWebServiceVO service4 = JSONUtil.toBean((JSONObject) o4, GenWebServiceVO.class);
//                    return service4.getCreateTime().compareTo(service3.getCreateTime());
//                });
//                break;
//            }
//        }
//
//        // 如果数组不为空，设置结果
//        if (!array.isEmpty()) {
//            result1.set(RESULT, array);
//        }
//    }

	// TODO 暂时注释
//    /**
//     * 转换对象
//     *
//     * @param o2            原对象
//     * @param type          类型
//     * @param catalog       校对1
//     * @param collectTaskVO 校对2
//     * @param serviceVO     校对3
//     * @return 对象转换后的实例
//     */
//    private static Object convertObj2Pojo(Object o2, String type, CatalogDTO catalog, CollectTaskVO collectTaskVO, GenWebServiceVO serviceVO) {
//        // 根据类型进行不同处理
//        if (CharSequenceUtil.equals(type, "catalog")) {
//            // 如果是目录类型
//            CatalogDTO curCatalog = JSONUtil.toBean((JSONObject) o2, CatalogDTO.class);
//            // 如果ID匹配，返回当前目录
//            if (curCatalog.getId().equals(catalog.getId())) {
//                return curCatalog;
//            }
//        } else if (CharSequenceUtil.equals(type, "aggregation")) {
//            // 如果是聚合类型
//            CollectTaskVO curCollect = JSONUtil.toBean((JSONObject) o2, CollectTaskVO.class);
//            // 如果ID匹配，返回当前采集任务
//            if (curCollect.getId().equals(collectTaskVO.getId())) {
//                return curCollect;
//            }
//        } else if (CharSequenceUtil.equals(type, "service")) {
//            // 如果是服务类型
//            GenWebServiceVO curService = JSONUtil.toBean((JSONObject) o2, GenWebServiceVO.class);
//            // 如果ID匹配，返回当前服务
//            if (curService.getId().equals(serviceVO.getId())) {
//                return curService;
//            }
//        }
//        // 返回null
//        return null;
//    }

    public R<Boolean> updateMessage(Long messageId, String componentName, String propsStr) {
        AgentDialogueMessage byId = agentDialogueMessageService.getById(messageId);
        if (ObjectUtil.isNull(byId)) {
            return R.fail("消息不存在");
        }
        JSONArray array = JSONUtil.parseArray(byId.getMessageContent());
//      筛选出列表中名称为componentName的元素
        for (Object o : array) {
            // 转换为JSON对象
            JSONObject content = (JSONObject) o;
            // 如果内容为空或不包含必要的属性，跳过
            if (content == null || !content.containsKey(PROPS) || !content.containsKey("name")) continue;
            // 如果名称不是"componentName"，跳过
            if (!CharSequenceUtil.equals(content.getStr("name"), componentName)) continue;
            // 替换props
            JSONObject props = (JSONObject) content.get(PROPS);
            // 如果属性为空或不包含"data"，跳过
            if (props == null || !props.containsKey("data")) continue;
            // 获取数据对象
            JSONObject data = (JSONObject) props.get("data");
            // 如果数据对象不为空
            if (data != null) {
                // 从数据中获取结果
                JSONObject json = (JSONObject) data.get(RESULT);
                JSONArray jsonArray = (JSONArray) json.get(RESULT);
                JSONObject propJson = JSONUtil.parseObj(propsStr);
				// TODO 暂时注释
//                CollectTaskVO propCollect = JSONUtil.toBean(propJson, CollectTaskVO.class);
                for (Object o1 : jsonArray) {
                    // 如果是聚合类型
//                    CollectTaskVO curCollect = JSONUtil.toBean((JSONObject) o1, CollectTaskVO.class);
//                    if (Objects.equals(curCollect.getId(), propCollect.getId())){
////                        将o1替换为propCollect
//                        if (ObjectUtil.isNotNull(propCollect.getTableConfigList()) && !propCollect.getTableConfigList().isEmpty()){
//                            curCollect.setTaskTableConfig(propCollect.getTableConfigList().get(0));
//                        }
//                        if (ObjectUtil.isNotNull(propCollect.getTaskTableConfig()) && ObjectUtil.isNotNull(propCollect.getTaskTableConfig().getTaskUnid())){
//                            curCollect.setTableConfigList(Collections.singletonList(propCollect.getTaskTableConfig()));
//                        }
//                        jsonArray.set(jsonArray.indexOf(o1), propCollect);
//                    }
                    json.set(RESULT, jsonArray);
                }
//              根据创建时间排序
                data.set(RESULT, json);
                props.set("data", data);
            }
            content.set(PROPS, props);
        }
        log.info("更新消息内容：{}", array);
        byId.setMessageContent(JSONUtil.toJsonStr(array));
        boolean b = agentDialogueMessageService.updateById(byId);
        return R.data(b);
    }
}
