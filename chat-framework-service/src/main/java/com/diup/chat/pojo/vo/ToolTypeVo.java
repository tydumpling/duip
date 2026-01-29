package com.diup.chat.pojo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @author liuxu
 * @date 2025/4/23
 * @description
 */
@Data
public class ToolTypeVo {
    /**
     * 工具名称
     */
    @Schema(description= "工具名称")
    private String toolName;
    /**
     * 工具描述
     */
    @Schema(description= "工具描述")
    private String toolDesc;

    /**
     * 工具描述
     */
    @Schema(description= "工具key")
    private String toolKey;
    /**
     * 工具类型
     */
    @Schema(description= "工具类型")
    private Integer toolType;

}
