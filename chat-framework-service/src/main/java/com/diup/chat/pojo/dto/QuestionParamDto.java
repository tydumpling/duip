package com.diup.chat.pojo.dto;

import com.diup.component.chat.dto.DialogueParamDTO;
import lombok.Data;
import org.springframework.ai.tool.annotation.ToolParam;

/**
 * @author liuxu
 * @date 2025/7/17
 * @description
 */
@Data
public class QuestionParamDto {

    @ToolParam(description = "用户输入的完整问题")
    String message;

    /**
     * 对话参数
     */
    DialogueParamDTO dialogueParamDTO;
}
