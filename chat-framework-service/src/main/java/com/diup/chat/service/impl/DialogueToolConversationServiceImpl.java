package com.diup.chat.service.impl;

import com.diup.chat.dao.DialogueToolConversationMapper;
import com.diup.chat.pojo.entity.DialogueToolConversation;
import com.diup.chat.service.IDialogueToolConversationService;
import org.springblade.core.mp.base.BaseServiceImpl;
import org.springframework.stereotype.Service;

/**
 * @author liuxu
 * @date 2025/9/1
 * @description 对话工具会话服务实现类，用于管理对话中使用的工具会话信息
 */
@Service
// 继承BaseServiceImpl基类并实现IDialogueToolConversationService接口，提供对话工具会话的基本操作功能
public class DialogueToolConversationServiceImpl extends BaseServiceImpl<DialogueToolConversationMapper, DialogueToolConversation> implements IDialogueToolConversationService {

}
