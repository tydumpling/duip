package com.diup.chat.agent;

import com.diup.component.common.entity.ToolResult;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public abstract class ReActAgent extends Agent {

	abstract void think(String prompt);

	abstract ToolResult action();

	public ToolResult step(String prompt){
		think(prompt);
		if ("1".equals(getSpeechless())){
			return new ToolResult();
		}
		return action();
	}

}
