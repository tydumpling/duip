package com.diup.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.diup.chat.dao.AgentPromptInfoMapper;
import com.diup.chat.dao.AgentPromptMenuRelMapper;
import com.diup.chat.pojo.entity.AgentPromptInfo;
import com.diup.chat.pojo.entity.AgentPromptMenuRel;
import com.diup.chat.pojo.vo.MenuPromptVO;
import com.diup.chat.pojo.vo.PromptVO;
import com.diup.chat.service.IAgentPromptInfoService;
import com.diup.component.modules.system.mapper.MenuMapper;
import com.diup.component.modules.system.pojo.entity.Menu;
import org.springblade.core.mp.base.BaseServiceImpl;
import org.springblade.core.tool.utils.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 提示词服务实现类
 *
 * @author ht
 * @since 2026-01-13 16:08
 */
@Service
public class AgentPromptInfoServiceImpl extends BaseServiceImpl<AgentPromptInfoMapper, AgentPromptInfo> implements IAgentPromptInfoService {

	@Autowired
	private AgentPromptMenuRelMapper agentPromptMenuRelMapper;

	@Autowired
	private MenuMapper menuMapper;

	@Override
	public List<PromptVO> getPromptListByMenuId(String menuId) {
		if (menuId == null) {
			return Collections.emptyList();
		}
		return baseMapper.selectPromptByMenuId(Long.valueOf(menuId));
	}

	@Override
	public List<PromptVO> getPromptListByMenuPath(String menuPath) {
		if (StringUtil.isBlank(menuPath)) {
			return Collections.emptyList();
		}
		return baseMapper.selectPromptByMenuPath(menuPath);
	}

	@Override
	public List<Long> getBindedMenuIds(String promptId) {
		LambdaQueryWrapper<AgentPromptMenuRel> wrapper = new LambdaQueryWrapper<AgentPromptMenuRel>()
			.eq(AgentPromptMenuRel::getPromptId, promptId)
			.eq(AgentPromptMenuRel::getIsDeleted, "0");
		List<AgentPromptMenuRel> relList = agentPromptMenuRelMapper.selectList(wrapper);
		return relList.stream().map(AgentPromptMenuRel::getMenuId).collect(Collectors.toList());
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public boolean savePromptMenuBind(String promptId, List<String> addMenuIds, List<String> delMenuIds) {
		// 批量解绑：删除要取消的关联关系
		if (!CollectionUtils.isEmpty(delMenuIds)) {
			LambdaQueryWrapper<AgentPromptMenuRel> delWrapper = new LambdaQueryWrapper<AgentPromptMenuRel>()
				.eq(AgentPromptMenuRel::getPromptId, promptId)
				.in(AgentPromptMenuRel::getMenuId, delMenuIds);
			agentPromptMenuRelMapper.delete(delWrapper);
		}
		// 批量绑定：新增要绑定的关联关系
		if (!CollectionUtils.isEmpty(addMenuIds)) {
			List<AgentPromptMenuRel> relList = addMenuIds.stream()
				.filter(Objects::nonNull)
				.map(menuId -> {
					AgentPromptMenuRel rel = new AgentPromptMenuRel();
					rel.setPromptId(Long.valueOf(promptId));
					rel.setMenuId(Long.valueOf(menuId));
					rel.setSort(1);
					rel.setIsDeleted(0);
					return rel;
				})
				.collect(Collectors.toList());
			agentPromptMenuRelMapper.insert(relList);
		}
		return true;
	}

	@Override
	public List<MenuPromptVO> getAllMenuPromptList() {
		// ============ 步骤1：查询所有【未删除】的菜单-提示词关联关系 ============
		List<AgentPromptMenuRel> allRelList = agentPromptMenuRelMapper.selectList(new LambdaQueryWrapper<AgentPromptMenuRel>().eq(AgentPromptMenuRel::getIsDeleted, "0"));
		if (CollectionUtils.isEmpty(allRelList)) {
			return Collections.emptyList();
		}

		// ============ 步骤2：提取关联关系中的 菜单ID集合 + 提示词ID集合 ============
		Set<Long> promptIdSet = allRelList.stream().map(AgentPromptMenuRel::getPromptId).collect(Collectors.toSet());

		// ============ 步骤3：批量查询【未删除+正常状态】的菜单详情 ============
		List<Menu> menuList = menuMapper.allMenu();
		Map<Long, Menu> menuMap = menuList.stream().collect(Collectors.toMap(Menu::getId, menu -> menu));

		// ============ 步骤4：批量查询【未删除+启用】的提示词详情 ============
		LambdaQueryWrapper<AgentPromptInfo> promptQuery = new LambdaQueryWrapper<AgentPromptInfo>()
			.in(AgentPromptInfo::getId, promptIdSet)
			.eq(AgentPromptInfo::getStatus, "1")
			.eq(AgentPromptInfo::getIsDeleted, "0");
		List<AgentPromptInfo> promptList = this.list(promptQuery);
		Map<Long, PromptVO> promptVoMap = promptList.stream().collect(Collectors.toMap(AgentPromptInfo::getId, p -> {
			PromptVO vo = new PromptVO();
			vo.setId(p.getId());
			vo.setContent(p.getContent());
			return vo;
		}));

		// ============ 步骤5：将关联关系 按菜单ID分组：菜单ID -> 该菜单下的所有关联关系 ============
		Map<Long, List<AgentPromptMenuRel>> menuRelGroup = allRelList.stream()
			.collect(Collectors.groupingBy(AgentPromptMenuRel::getMenuId));

		// ============ 步骤6：遍历组装最终返回的 MenuPromptVO 列表 ============
		List<MenuPromptVO> resultVOList = new ArrayList<>();
		menuRelGroup.forEach((menuId, relList) -> {
			Menu sysMenu = menuMap.get(menuId);
			if (sysMenu == null) {
				return; // 菜单不存在/已删除/已停用，跳过
			}
			// 组装当前菜单的提示词列表
			List<PromptVO> promptVOList = relList.stream()
				.sorted(Comparator.comparing(AgentPromptMenuRel::getSort))
				.map(rel -> promptVoMap.get(rel.getPromptId()))
				.filter(Objects::nonNull)
				.collect(Collectors.toList());
			if (CollectionUtils.isEmpty(promptVOList)) {
				return;
			}
			// 封装VO对象
			MenuPromptVO menuPromptVO = new MenuPromptVO();
			menuPromptVO.setMenuId(menuId);
			menuPromptVO.setMenuPath(sysMenu.getPath());
			menuPromptVO.setMenuName(sysMenu.getName());
			menuPromptVO.setPromptList(promptVOList);
			resultVOList.add(menuPromptVO);
		});
		return resultVOList;
	}

	@Override
	public boolean bindMenuPrompt(String menuId, String promptId, Integer sort) {
		AgentPromptMenuRel rel = new AgentPromptMenuRel();
		rel.setMenuId(Long.valueOf(menuId));
		rel.setPromptId(Long.valueOf(promptId));
		rel.setSort(Objects.isNull(sort) ? 1 : sort);
		return agentPromptMenuRelMapper.insert(rel) > 0;
	}

	@Override
	public boolean unbindMenuPrompt(String menuId, String promptId) {
		LambdaQueryWrapper<AgentPromptMenuRel> wrapper = new LambdaQueryWrapper<AgentPromptMenuRel>()
			.eq(AgentPromptMenuRel::getMenuId, menuId)
			.eq(AgentPromptMenuRel::getPromptId, promptId);
		return agentPromptMenuRelMapper.delete(wrapper) > 0;
	}
}
