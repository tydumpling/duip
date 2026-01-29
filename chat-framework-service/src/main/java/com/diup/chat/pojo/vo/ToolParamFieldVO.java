package com.diup.chat.pojo.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @author lhj
 * @date 2025年04月09日 14:03:25
 * @describe 工具参数字段实体
 */
@Data
public class ToolParamFieldVO {

    /**
     * 参数描述
     */
    @Schema(description= "参数描述")
    private String fieldDesc;
    /**
     * 参数名称
     */
    @Schema(description= "参数名称")
    private String fieldName;
    /**
     * 参数顺序
     */
    @Schema(description= "参数顺序")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer fieldOrder;

    /**
     * 参数类型
     */
    @Schema(description= "参数类型")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String fieldType;

    /**
     * 参数值
     */
    @Schema(description= "参数值")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String fieldValue;
}
