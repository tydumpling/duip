package com.diup.chat.pojo.vo;

import com.diup.component.chat.dto.DialogueParamDTO;
import lombok.Data;

/**
 * @author liuxu
 * @date 2025/5/21
 * @description
 */
@Data
public class IntentRecVo extends DialogueParamDTO {
    /**
     * 意图定位步骤名称
     */
    private String stepName;
    /**
     * 意图定位
     */
    private String intentPosition;

    /**
     * 目标定位
     */
    private String targetPosition;


    /**
     * 工作流程
     */
    private String[] toolWorkFlow;

}
