package com.diup.chat.pojo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springblade.core.mp.base.BaseEntity;

/**
 * 任务生成订单实体类
 * @author liuxu
 * @date 2025/7/30
 * @description
 */
@Data
@TableName("agent_task_gen_order")
@Schema( description = "智能体任务生成订单")
public class AgentTaskGenOrder extends BaseEntity {

    /**
     * 订单类型
     * 用于区分不同类型的任务生成订单
     */
    private String orderType;

    /**
     * 订单状态
     * 表示任务生成订单的当前状态，如待处理、处理中、已完成等
     */
    private String orderStatus;
}
