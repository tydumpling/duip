package com.diup.chat.event;


import com.diup.chat.pojo.dto.ThinkingContentEventDTO;
import org.springframework.context.ApplicationEvent;


/**
 * @author lhj
 * @date 2025年04月16日 10:22:59
 * @describe 思考内容事件
 */
public class ThinkingContentEvent extends ApplicationEvent {

    /**
     * 构造函数，创建一个新的思考内容事件实例
     *
     * @param thinkingContentEventDTO 思考内容事件数据传输对象
     */
    public ThinkingContentEvent(ThinkingContentEventDTO thinkingContentEventDTO) {
        super(thinkingContentEventDTO);
    }

}
