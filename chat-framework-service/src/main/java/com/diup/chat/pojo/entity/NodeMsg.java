package com.diup.chat.pojo.entity;

import cn.hutool.json.JSONObject;
import com.diup.chat.pojo.dto.KeyStepNodeDTO;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 关键步骤执行上下文
 * @author liuxu
 * @date 2025/4/21
 * @description
 */
@Data
@Accessors(chain = true)
public class NodeMsg<T> extends KeyStepNodeDTO {
	/**
	 * 当前步骤执行状态(用于告知mq步骤执行结果以及控制流程)
	 */
	private boolean nodeSuccess = true;

	/**
	 * 当前步骤状态
	 */
	private String nodeState;

	/**
	 * 大模型构建的工具参数输入实体
	 */
	private T inputEntity;

	/**
	 * 实际关键步骤逐步构建的业务实体
	 */
	private T busEntity;

	/**
	 * 当前步骤返回的消息,用于传递关键步骤执行后需返回的消息内容(用于页面展示)
	 */
	private JSONObject nodeMsg;



}
