/**
 * BladeX Commercial License Agreement
 * Copyright (c) 2018-2099, https://bladex.cn. All rights reserved.
 * <p>
 * Use of this software is governed by the Commercial License Agreement
 * obtained after purchasing a license from BladeX.
 * <p>
 * 1. This software is for development use only under a valid license
 * from BladeX.
 * <p>
 * 2. Redistribution of this software's source code to any third party
 * without a commercial license is strictly prohibited.
 * <p>
 * 3. Licensees may copyright their own code but cannot use segments
 * from this software for such purposes. Copyright of this software
 * remains with BladeX.
 * <p>
 * Using this software signifies agreement to this License, and the software
 * must not be used for illegal purposes.
 * <p>
 * THIS SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY. The author is
 * not liable for any claims arising from secondary or illegal development.
 * <p>
 * Author: Chill Zhuang (bladejava@qq.com)
 */
package com.diup.chat.common.constant;

import static com.diup.component.common.constant.CommonConstant.APPLICATION_NAME_PREFIX;
import static com.diup.component.common.constant.CommonConstant.BASE_PACKAGES_PREFIX;
/**
 * 通用常量
 *
 * @author Chill
 */
public interface CommonConstant {
	/**
	 * 组件核心名
	 * 英文 不可以 - 或 / 开头
	 */
	String CPN_NAME = "chat";

	/**
	 * 组件中文名称
	 */
	public static final String CPN_CN_NAME = "智能体对话模块";

	/**
	 * app name
	 */
	String APPLICATION_NAME = APPLICATION_NAME_PREFIX + CPN_NAME;

	/**
	 * base packages
	 */
	String BASE_PACKAGES = BASE_PACKAGES_PREFIX;

	/**
	 * 默认包
	 */
	String PACKAGES = BASE_PACKAGES + "." + CPN_NAME;

	/**
	 * 后缀名，部署时需要将其置为空字符串
	 */
	String SUFFIX_NAME = "";

	/**
	 * 意图信息
	 */
	public static final String INTENT_MESSAGE_FOLLOW_UP_TASK_RECOMMEND = "后续任务推荐";

	/**
	 * 回复动作
	 */
	public static final String REPLY_ACTION_DATA_PREVIEW_QUERY_ACTION = "数据预览查询动作";
}
