package com.diup.chat.event;

import com.diup.chat.pojo.dto.ToolInvokeEventDTO;
import org.springframework.context.ApplicationEvent;

/**
 * @author lhj
 * @date 2025年04月16日 10:22:59
 * @describe 工具调用事件
 */
public class ToolInvokeEvent extends ApplicationEvent {

    /**
     * 构造函数，创建一个新的工具调用事件实例
     *
     * @param toolInvokeEventDTO 工具调用事件数据传输对象
     */
    public ToolInvokeEvent(ToolInvokeEventDTO toolInvokeEventDTO) {
        super(toolInvokeEventDTO);
    }

}
