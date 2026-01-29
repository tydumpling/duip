package com.diup.chat.controller;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONObject;
import com.diup.chat.factory.AbstractReplyFactory;
import com.diup.chat.factory.ReplyFactory;
import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.chat.pojo.vo.ReplyMessageCarrier;
import com.diup.chat.service.IAgentDialogueMessageService;
import com.diup.chat.service.IAgentDialogueService;
import com.diup.chat.service.IReplyService;
import com.diup.component.chat.dto.DialogueParamDTO;
import com.diup.component.common.props.DifyWorkflowProperties;
import com.diup.component.depend.dify.DifyWorkFlowRequest;
import com.diup.component.depend.utils.NodeOrdeUtil;
import jakarta.annotation.Resource;
import org.springblade.core.redis.cache.BladeRedis;
import org.springblade.core.secure.BladeUser;
import org.springblade.core.secure.utils.AuthUtil;
import org.springblade.core.tool.api.R;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;


/**
 * @author lhj
 * @date 2025年03月20日 14:32:22
 * @describe 消息回复控制器
 */
@RestController
//@AllArgsConstructor
@RequestMapping("/noauth/dialogue")
// 提供消息回复相关接口服务
public class ReplyController {
    /**
     * Dify工作流配置属性类，包含Dify工作流相关配置信息
     */
    @Resource
    private DifyWorkflowProperties difyWorkflowProperties;

    /**
     * 对话消息服务接口，提供对话消息相关操作功能
     */
    @Resource
    private IAgentDialogueMessageService agentDialogueMessageService;

    /**
     * 对话服务接口，提供对话相关操作功能
     */
    @Resource
    private IAgentDialogueService agentDialogueService;

    /**
     * Redis缓存服务，用于存储和获取缓存数据
     */
    @Resource
    private BladeRedis bladeRedis;

    /**
     * 生成对话消息。
     *
     * @param receiveMsgDTO 接收到的消息DTO对象，包含生成对话消息所需的信息
     * @return 返回包含对话参数DTO的响应对象
     */
    @PostMapping("/generateDialogueMsg")
    public R<DialogueParamDTO> generateDialogueMsg(@RequestBody ReceiveMsgDTO receiveMsgDTO) {
        // 创建对话参数DTO对象
        DialogueParamDTO dialogueParamDTO = new DialogueParamDTO();
        // 获取对话ID
        Long dialogueId = receiveMsgDTO.getDialogueId();
        // 如果对话ID为空，说明是新对话
        if(ObjectUtil.isNull(dialogueId)){
            // 调用对话服务保存对话信息并获取对话ID
            dialogueId = agentDialogueService.saveAgentDialogue(receiveMsgDTO);
            // 如果对话ID仍然为空，说明生成对话失败
            if(ObjectUtil.isNull(dialogueId)){
                // 返回失败响应
                return R.fail("生成对话失败");
            }
        }
        // 如果对话ID不为空
        if(!ObjectUtil.isNull(dialogueId)){
            //异步创建消息，保存用户输入的消息
            // 设置对话ID
            receiveMsgDTO.setDialogueId(dialogueId);
            // 设置对话参数DTO的对话ID
            dialogueParamDTO.setDialogueId(dialogueId);
            // 异步保存接收消息
            agentDialogueMessageService.saveReceiveMessageAsync(receiveMsgDTO);
            //同步创建空消息，获取消息ID用户后续步骤
            // 创建空消息并获取消息ID
            Long emptyMessageId = agentDialogueMessageService.creatEmptyMessage(receiveMsgDTO);
            // 设置接收消息DTO的消息ID
            receiveMsgDTO.setMessageId(emptyMessageId);
            // 设置对话参数DTO的消息ID
            dialogueParamDTO.setMessageId(emptyMessageId);
            //创建消息之后，在Redis中创建消息节点顺序缓存，用于后续的消息组装(适用于方便快速为节点排序)
            // 获取当前时间
            LocalDateTime now = LocalDateTime.now();
            // 构建当天晚上的23:59:59
            LocalDateTime endOfDay = now.with(LocalTime.MAX);
            // 计算时间差（秒数）
            Duration duration = Duration.between(now, endOfDay);
            // 获取秒数
            long seconds = duration.getSeconds();
            // 设置Redis键的过期时间
            bladeRedis.expire(NodeOrdeUtil.getNodeOrderKey(dialogueId,emptyMessageId),seconds);
            // 在Redis中设置节点顺序初始值为0
            bladeRedis.set(NodeOrdeUtil.getNodeOrderKey(dialogueId,emptyMessageId),0);
        }
        // 返回成功的响应数据
        return R.data(dialogueParamDTO);
    }



    /**
     * 处理回复请求
     *
     * @param receiveMsgDTO 发送的消息对象，包含请求信息
     * @return 包含回复内容的响应对象
     */
    @PostMapping("/reply")
    public Object reply(@RequestBody ReceiveMsgDTO receiveMsgDTO) {
        // 获取当前登录用户信息
        BladeUser user = AuthUtil.getUser();
        // 如果用户不为空或者用户ID为空
        if(ObjectUtil.isNotNull(user) || ObjectUtil.isNull(receiveMsgDTO.getUserId())){
            // 设置用户ID
            receiveMsgDTO.setUserId(user.getUserId());
        }
            // 获取回复工厂
            AbstractReplyFactory factory = ReplyFactory.getFactory(receiveMsgDTO);
            // 获取回复服务
            IReplyService replyService = factory.getReplyService(receiveMsgDTO);
            // 生成回复消息载体
            ReplyMessageCarrier replyMessageCarrier = replyService.reply(receiveMsgDTO);
            // 如果回复消息载体不为空
            if(replyMessageCarrier!=null){
                // 获取思考消息流
                Flux<String> replyMessageFlux = replyMessageCarrier.getThinkingMessage();
                // 如果思考消息流不为空
                if(replyMessageFlux !=null){
                    // 返回思考消息流
                    return replyMessageFlux;
                }else{
                    // 返回回复消息对象
                    // 如果回复消息数组不为空
                    if (replyMessageCarrier.getReplyMessageArr() != null){
                        // 返回回复消息数组
                        return R.data(replyMessageCarrier.getReplyMessageArr());
                    }else{
                        // 返回回复消息对象
                        return R.data(replyMessageCarrier.getReplyMessageObj());
                    }
                }
            }
            // 返回空字符串的响应数据
            return R.data("");
    }

    /**
     * 获取工具信息。
     *
     * 通过POST请求接收ReceiveMsgDTO对象作为参数，使用DifyWorkFlowRequest对象发送请求到指定的URL，
     * 获取工具信息，并将结果封装在ReplyMessageCarrier对象中返回。
     *
     * @param receiveMsgDTO 包含请求信息的ReceiveMsgDTO对象
     * @return 包含工具信息的ReplyMessageCarrier对象
     */
    @PostMapping("/getTool")
    public ReplyMessageCarrier getTool(@RequestBody  ReceiveMsgDTO receiveMsgDTO) {
        // 获取选择工具的关键字
        String selectToolKey = difyWorkflowProperties.getSelectToolKey();
        // 获取Dify Workflow的URL
        String url = difyWorkflowProperties.getUrl();
        // 获取请求消息内容
        String msg = receiveMsgDTO.getMsg();
        // 创建DifyWorkFlowRequest对象，并设置其属性
        DifyWorkFlowRequest difyWorkFlowRequest = new DifyWorkFlowRequest(selectToolKey, url, msg);
        // 调用DifyWorkFlowRequest的workflowBlocking方法，获取工具信息，并存储在JSONObject对象中
        JSONObject difyWorkflow = difyWorkFlowRequest.workflowBlocking();
        // 创建ReplyMessageCarrier对象
        ReplyMessageCarrier replyMessageCarrier = new ReplyMessageCarrier();
        // 将工具信息设置到ReplyMessageCarrier对象中
        replyMessageCarrier.setReplyMessageObj(difyWorkflow);
        // 返回包含工具信息的ReplyMessageCarrier对象
        return replyMessageCarrier;
    }


}
