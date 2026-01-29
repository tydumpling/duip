package com.diup.chat.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.diup.chat.pojo.entity.AgentPromptInfo;
import com.diup.chat.pojo.vo.MenuPromptVO;
import com.diup.chat.pojo.vo.PromptVO;
import com.diup.chat.service.IAgentPromptInfoService;
import com.github.xiaoymin.knife4j.annotations.ApiOperationSupport;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import org.springblade.core.boot.ctrl.BladeController;
import org.springblade.core.mp.support.Condition;
import org.springblade.core.mp.support.Query;
import org.springblade.core.tool.api.R;
import org.springblade.core.tool.utils.Func;
import org.springblade.core.tool.utils.ObjectUtil;
import org.springblade.core.tool.utils.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;


/**
 * 提示词信息
 *
 * @author ht
 * @since 2026-01-13 18:27
 */
@RestController
@RequestMapping("/prompt")
public class PromptInfoController extends BladeController {

	@Autowired
	private IAgentPromptInfoService promptService;

	/**
	 * 详情
	 */
	@GetMapping("/detail")
	@ApiOperationSupport(order = 1)
	@Operation(summary = "详情", description = "传入prompt")
	public R<AgentPromptInfo> detail(AgentPromptInfo prompt) {
		AgentPromptInfo detail = promptService.getOne(Condition.getQueryWrapper(prompt));
		return R.data(detail);
	}

	/**
	 * 分页 岗位表
	 */
	@GetMapping("/list")
	@ApiOperationSupport(order = 2)
	@Operation(summary = "分页", description = "传入prompt")
	public R<List<AgentPromptInfo>> list(AgentPromptInfo prompt) {
		List<AgentPromptInfo> list = promptService.list(Condition.getQueryWrapper(prompt));
		return R.data(list);
	}

	/**
	 * 自定义分页 岗位表
	 */
	@GetMapping("/page")
	@ApiOperationSupport(order = 3)
	@Operation(summary = "分页", description = "传入prompt")
	public R<IPage<AgentPromptInfo>> page(AgentPromptInfo prompt, Query query) {
		IPage<AgentPromptInfo> pages = promptService.page(Condition.getPage(query), Condition.getQueryWrapper(prompt));
		return R.data(pages);
	}

	/**
	 * 新增 岗位表
	 */
	@PostMapping("/save")
	@ApiOperationSupport(order = 4)
	@Operation(summary = "新增", description = "传入prompt")
	public R save(@Valid @RequestBody AgentPromptInfo prompt) {
		return R.status(promptService.save(prompt));
	}

	/**
	 * 修改 岗位表
	 */
	@PostMapping("/update")
	@ApiOperationSupport(order = 5)
	@Operation(summary = "修改", description = "传入prompt")
	public R update(@Valid @RequestBody AgentPromptInfo prompt) {
		return R.status(promptService.updateById(prompt));
	}

	/**
	 * 新增或修改 岗位表
	 */
	@PostMapping("/submit")
	@ApiOperationSupport(order = 6)
	@Operation(summary = "新增或修改", description = "传入prompt")
	public R submit(@Valid @RequestBody AgentPromptInfo prompt) {
		return R.status(promptService.saveOrUpdate(prompt));
	}

	/**
	 * 删除 岗位表
	 */
	@PostMapping("/remove")
	@ApiOperationSupport(order = 7)
	@Operation(summary = "逻辑删除", description = "传入ids")
	public R remove(@Parameter(description = "主键集合", required = true) @RequestParam String ids) {
		return R.status(promptService.deleteLogic(Func.toLongList(ids)));
	}

	@GetMapping("/getPromptListByMenu")
	@ApiOperationSupport(order = 8)
	@Operation(summary = "查询接口", description = "传入menuId,menuPath")
	public R<List<PromptVO>> getPromptListByMenu(@RequestParam String menuId, @RequestParam String menuPath) {
		List<PromptVO> promptList = null;
		if (ObjectUtil.isNotEmpty(menuId)){
			promptList = promptService.getPromptListByMenuId(menuId);
		} else if (StringUtil.isNotBlank(menuPath)) {
			promptList = promptService.getPromptListByMenuPath(menuPath);
		}
		return R.data(promptList);
	}

	@GetMapping("/getBindedMenuIds")
	public R<List<Long>> getBindedMenuIds(@RequestParam String promptId) {
		List<Long> menuIds = promptService.getBindedMenuIds(promptId);
		return R.data(menuIds);
	}

	@PostMapping("/savePromptMenuBind")
	public R<Boolean> savePromptMenuBind(@RequestBody Map<String, Object> param) {
		String promptId = param.get("promptId").toString();
		List<String> addMenuIds = (List<String>) param.get("addMenuIds");
		List<String> delMenuIds = (List<String>) param.get("delMenuIds");
		boolean flag = promptService.savePromptMenuBind(promptId, addMenuIds, delMenuIds);
		return R.data(flag);
	}

	@GetMapping("/getAllMenuPrompt")
	@ApiOperationSupport(order = 9)
	@Operation(summary = "批量查询接口")
	public R<List<MenuPromptVO>> getAllMenuPromptList() {
		List<MenuPromptVO> list = promptService.getAllMenuPromptList();
		return R.data(list);
	}


	@PostMapping("/bind")
	@ApiOperationSupport(order = 10)
	@Operation(summary = "绑定接口")
	public R<Boolean> bindMenuPrompt(@RequestParam String menuId, @RequestParam String promptId, @RequestParam(defaultValue = "1") Integer sort) {
		boolean flag = promptService.bindMenuPrompt(menuId, promptId, sort);
		return flag ? R.success("绑定成功") : R.fail("绑定失败");
	}

	@PostMapping("/unbind")
	@ApiOperationSupport(order = 11)
	@Operation(summary = "解绑接口")
	public R<Boolean> unbindMenuPrompt(@RequestParam String menuId, @RequestParam Long promptId) {
		boolean flag = promptService.unbindMenuPrompt(menuId, String.valueOf(promptId));
		return flag ? R.success("解绑成功") : R.fail("解绑失败");
	}
}
