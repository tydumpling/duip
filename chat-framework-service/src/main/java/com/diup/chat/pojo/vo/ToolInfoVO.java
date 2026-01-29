package com.diup.chat.pojo.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * @author lhj
 * @date 2025年04月09日 14:03:25
 * @describe 工具信息实体
 */
@Data
public class ToolInfoVO {

    /**
     * 工具名称
     */
    @Schema(description= "工具名称")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String toolName;
    /**
     * 工具描述
     */
    @Schema(description= "工具描述")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String toolDesc;

    /**
     * 工具类型
     */
    @Schema(description= "工具类型")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer type;

    /**
     * 工具所在类
     */
    @Schema(description= "工具所在类")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String toolClass;
    /**
     * 工具方法
     */
    @Schema(description= "工具方法")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String toolMethod;
    /**
     * 工具方法
     */
    @Schema(description= "工具参数")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<ToolParamVO> toolParams;

    @Schema(description= "工具参数值")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<ToolParamFieldVO> paramFields;
}
