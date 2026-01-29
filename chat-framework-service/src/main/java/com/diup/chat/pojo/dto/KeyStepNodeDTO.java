package com.diup.chat.pojo.dto;

import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * @author lhj
 * @date 2025年04月17日 16:33:56
 * @describe TODO
 */
@Data
@Component
public class KeyStepNodeDTO {

	/**
	 * 对话id
	 */
	private Long dialogueId;
	/**
	 * 消息id
	 */
	private Long messageId;

	/**
	 * 当期逻辑处理的消息id
	 */
	private Long preMessageId;

	/**
	 * 消息id
	 */
	private Long userId;

	/**
	 * 节点名称
	 */
	private String nodeName;

	/**
	 * 节点组件
	 */
	private String nodeComponent;

	/**
	 * 节点顺序
	 */
	private Integer nodeOrder;
	/**
	 * 节点内容
	 */
	private String nodeContent;
}
