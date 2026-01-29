package com.diup.chat.pojo.dto;

import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * @author lhj
 * @date 2025年04月16日 11:31:56
 * @describe TODO
 */
@Data
@Component
public class KeyStepEventDTO {
	/**
	 * 对话id
	 */
	private Long dialogueId;
	/**
	 * 消息id
	 */
	private Long messageId;
	/**
	 * 关键步骤结果
	 */
	private String stepResult;
}
