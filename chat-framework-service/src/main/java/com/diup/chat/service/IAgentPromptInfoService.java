package com.diup.chat.service;

import com.diup.chat.pojo.entity.AgentPromptInfo;
import com.diup.chat.pojo.vo.MenuPromptVO;
import com.diup.chat.pojo.vo.PromptVO;
import org.springblade.core.mp.base.BaseService;

import java.util.List;

/**
 * 提示词服务类
 *
 * @author ht
 * @since 2026-01-13 16:07
 */
public interface IAgentPromptInfoService extends BaseService<AgentPromptInfo> {

	List<PromptVO> getPromptListByMenuId(String menuId);

	List<PromptVO> getPromptListByMenuPath(String menuPath);

	List<Long> getBindedMenuIds(String promptId);

	boolean savePromptMenuBind(String promptId, List<String> addMenuIds, List<String> delMenuIds);

	List<MenuPromptVO> getAllMenuPromptList();

	/**
	 * 绑定菜单和提示词
	 * @param menuId 菜单ID
	 * @param promptId 提示词ID
	 * @param sortNum 排序号
	 * @return 绑定结果
	 */
	boolean bindMenuPrompt(String menuId, String promptId, Integer sortNum);

	/**
	 * 解绑菜单和提示词
	 * @param menuId 菜单ID
	 * @param promptId 提示词ID
	 * @return 解绑结果
	 */
	boolean unbindMenuPrompt(String menuId, String promptId);
}
