package com.diup.chat.pojo.vo;

import lombok.Data;

import java.util.List;

/**
 * 菜单与提示词的映射VO，包含菜单信息+对应提示词列表
 *
 * @author ht
 * @since 2026-01-13 15:47
 */
@Data
public class MenuPromptVO {
	/** 菜单ID */
	private Long menuId;

	/** 菜单路由path */
	private String menuPath;

	/** 菜单名称 */
	private String menuName;

	/** 该菜单下的所有提示词列表 */
	private List<PromptVO> promptList;
}
