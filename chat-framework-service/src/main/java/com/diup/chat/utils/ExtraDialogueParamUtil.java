package com.diup.chat.utils;

import cn.hutool.core.util.ObjectUtil;
import com.diup.chat.pojo.dto.ReceiveMsgDTO;
import com.diup.component.chat.dto.DialogueParamDTO;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * 附件参数配置统一处理工具
 * @author liuxu
 * @date 2025/8/19
 * @description
 */
public class ExtraDialogueParamUtil {
    private ExtraDialogueParamUtil() {
        // 不实例化
    }

// TODO 暂时注释
//    /**
//     * 根据接收到的消息和目录参数，生成对话参数对象
//     *
//     * @param receiveMsgDTO 接收到的消息对象
//     * @param dataCatalogParamDto 目录参数对象
//     *
//     * 示例用法:
//     * ReceiveMsgDTO receiveMsgDTO = new ReceiveMsgDTO();
//     * DataCatalogParamDto dataCatalogParamDto = new DataCatalogParamDto();
//     * ExtraDialogueParamUtil.dialogueParamMake(receiveMsgDTO, dataCatalogParamDto);
//     */
//    public static void dialogueParamMake(ReceiveMsgDTO receiveMsgDTO, DataCatalogParamDto dataCatalogParamDto) {
//        DialogueParamDTO dialogueParamDTO = getDialogueParamDTO(receiveMsgDTO);
//        dataCatalogParamDto.setDialogueParamDTO(dialogueParamDTO);
//    }

// TODO 暂时注释
//    /**
//     * 根据接收到的消息DTO和AI采集参数DTO构建对话参数DTO
//     *
//     * @param receiveMsgDTO 接收到的消息DTO
//     * @param aiCollectParamDTO AI采集参数DTO
//     *
//     * 示例用法:
//     * ReceiveMsgDTO receiveMsgDTO = new ReceiveMsgDTO();
//     * AICollectParamDTO aiCollectParamDTO = new AICollectParamDTO();
//     * ExtraDialogueParamUtil.dialogueParamMake(receiveMsgDTO, aiCollectParamDTO);
//     */
//    public static void dialogueParamMake(ReceiveMsgDTO receiveMsgDTO, AICollectParamDTO aiCollectParamDTO) {
//        DialogueParamDTO dialogueParamDTO = getDialogueParamDTO(receiveMsgDTO);
//        aiCollectParamDTO.setDialogueParamDTO(dialogueParamDTO);
//    }

	// TODO 暂时注释
//    /**
//     * 根据接收到的消息DTO和API服务生成参数DTO构建对话参数DTO
//     *
//     * @param receiveMsgDTO 接收到的消息DTO
//     * @param dataServiceParamDto API服务生成参数DTO
//     *
//     * 示例用法:
//     * ReceiveMsgDTO receiveMsgDTO = new ReceiveMsgDTO();
//     * DataServiceParamDTO dataServiceParamDto = new DataServiceParamDTO();
//     * ExtraDialogueParamUtil.dialogueParamMake(receiveMsgDTO, dataServiceParamDto);
//     */
//    public static void dialogueParamMake(ReceiveMsgDTO receiveMsgDTO, DataServiceParamDTO dataServiceParamDto) {
//        DialogueParamDTO dialogueParamDTO = getDialogueParamDTO(receiveMsgDTO);
//        dataServiceParamDto.setDialogueParamDTO(dialogueParamDTO);
//    }

	// TODO 暂时注释
//    /**
//     * 根据接收到的消息DTO和API服务测试参数DTO构建对话参数DTO
//     *
//     * @param receiveMsgDTO 接收到的消息DTO
//     * @param methodDTO API服务测试参数DTO
//     *
//     * 示例用法:
//     * ReceiveMsgDTO receiveMsgDTO = new ReceiveMsgDTO();
//     * MethodDTO methodDTO = new MethodDTO();
//     * ExtraDialogueParamUtil.dialogueParamMake(receiveMsgDTO, methodDTO);
//     */
//    public static void dialogueParamMake(ReceiveMsgDTO receiveMsgDTO, MethodDTO methodDTO) {
//        DialogueParamDTO dialogueParamDTO = getDialogueParamDTO(receiveMsgDTO);
//        methodDTO.setDialogueParamDTO(dialogueParamDTO);
//    }

	// TODO 暂时注释
//    /**
//     * 生成对话参数
//     *
//     * @param receiveMsgDTO 接收到的消息DTO对象
//     * @param dataIndicatorsParamDto 数据指标参数DTO对象
//     *
//     * 示例用法:
//     * ReceiveMsgDTO receiveMsgDTO = new ReceiveMsgDTO();
//     * DataIndicatorsParamDto dataIndicatorsParamDto = new DataIndicatorsParamDto();
//     * ExtraDialogueParamUtil.dialogueParamMake(receiveMsgDTO, dataIndicatorsParamDto);
//     */
//    public static void dialogueParamMake(ReceiveMsgDTO receiveMsgDTO, DataIndicatorsParamDto dataIndicatorsParamDto) {
//        DialogueParamDTO dialogueParamDTO = getDialogueParamDTO(receiveMsgDTO);
//        dataIndicatorsParamDto.setDialogueParamDTO(dialogueParamDTO);
//    }

    /**
     * 根据接收到的消息DTO对象，生成对话参数DTO对象。
     *
     * @param receiveMsgDTO 接收到的消息DTO对象
     * @return 对话参数DTO对象
     *
     * 示例用法:
     * ReceiveMsgDTO receiveMsgDTO = new ReceiveMsgDTO();
     * DialogueParamDTO dialogueParamDTO = ExtraDialogueParamUtil.getDialogueParamDTO(receiveMsgDTO);
     */
    @NotNull
    private static DialogueParamDTO getDialogueParamDTO(ReceiveMsgDTO receiveMsgDTO) {
        DialogueParamDTO dialogueParamDTO = new DialogueParamDTO();
        dialogueParamDTO.setDialogueId(receiveMsgDTO.getDialogueId());
        dialogueParamDTO.setMessageId(receiveMsgDTO.getMessageId());
        dialogueParamDTO.setUserId(receiveMsgDTO.getUserId());
        //      提取消息参数，进行状态配置
        Map<String, Object> params = receiveMsgDTO.getParams();
        //      配置消息状态，如果存在preMessageId则更新为确认状态
        if (ObjectUtil.isNotNull(params) && ObjectUtil.isNotNull(params.get("preMessageId"))) {
//          传入待处理的消息ID
            dialogueParamDTO.setPreMessageId(Long.valueOf(params.get("preMessageId").toString()));
        }
        return dialogueParamDTO;
    }
}
