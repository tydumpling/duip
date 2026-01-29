package com.diup.chat.pojo.vo;

import lombok.Builder;
import lombok.Data;

/**
 * @author lhj
 * @date 2025年03月21日 09:43:57
 * @describe 文本信息回复VO
 */
@Builder
@Data
public class TextReplyMessageVO {
    private String text;
}
