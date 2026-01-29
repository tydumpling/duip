package com.diup.chat.pojo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * @author lhj
 * @date 2025年04月09日 14:03:25
 * @describe 工具参数实体
 */
@Data
public class ToolParamVO {

    /**
     * 工具参数描述
     */
    @Schema(description= "工具参数描述")
    private String paramDesc;
    /**
     * 工具参数名称
     */
    @Schema(description= "工具参数名称")
    private String paramName;
    /**
     * 工具参数顺序
     */
    @Schema(description= "工具参数顺序")
    private Integer paramOrder;

    /**
     * 工具参数类型
     */
    @Schema(description= "工具参数类型")
    private String paramType;

    /**
     * 工具参数值
     */
    @Schema(description= "工具参数值")
    private List<ToolParamFieldVO> paramValue;
    /**
     * 工具参数值
     */
    @Schema(description= "工具参数字段值")
    private List<ToolParamFieldVO> paramFields;
}
