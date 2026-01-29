package com.diup.chat.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.diup.chat.pojo.entity.AgentPromptInfo;
import com.diup.chat.pojo.vo.PromptVO;

import java.util.List;

/**
 * 提示词 Mapper 接口
 *
 * @author ht
 * @since 2026-01-13 14:54
 */
public interface AgentPromptInfoMapper extends BaseMapper<AgentPromptInfo> {

	/**
	 * 根据菜单ID查询提示词列表
	 * @param menuId
	 * @return
	 */
	List<PromptVO> selectPromptByMenuId(Long menuId);

	/**
	 * 根据菜单路径查询提示词列表
	 * @param menuPath
	 * @return
	 */
	List<PromptVO> selectPromptByMenuPath(String menuPath);

}
