package com.diup.chat.common.config;

import com.diup.chat.common.constant.CommonConstant;
import com.diup.chat.event.ThinkingContentListener;
import com.diup.chat.event.ToolInvokeListener;
import com.diup.chat.service.IAgentDialogueTaskNodeService;
import com.diup.chat.service.impl.DefaultToolReplyServiceImpl;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericToStringSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 *  配置扫描
 * @author WCP
 * @since 2022/5/18 20:26
 */
@Configuration(
        proxyBeanMethods = false
)
@ComponentScan(basePackages = {CommonConstant.PACKAGES})
@MapperScan(CommonConstant.PACKAGES + ".dao")
public class AgentCpnDialogueServiceAutoConfiguration {
    public AgentCpnDialogueServiceAutoConfiguration() {
        //空构造方法
    }

    /**
     * 创建一个ThinkingContentListener Bean，如果系统中不存在名为"thinkingContentListener"的Bean。
     *
     * @param agentDialogueTaskNodeService IAgentDialogueTaskNodeService接口的实现类，用于处理任务节点服务
     * @return 返回配置好的ThinkingContentListener实例
     */
    @Bean
    @ConditionalOnMissingBean(name = "thinkingContentListener")
    public ThinkingContentListener thinkingContentListener(IAgentDialogueTaskNodeService agentDialogueTaskNodeService) {
        return new ThinkingContentListener(agentDialogueTaskNodeService);
    }
    /**
     * 创建并注册一个工具调用监听器Bean。
     *
     * @param defaultToolReplyService 默认工具回复服务实现，用于处理工具调用后的回复逻辑
     * @return 返回注册的工具调用监听器实例
     * @ConditionalOnMissingBean 注解表示如果Spring容器中不存在名为"toolInvokeListener"的Bean，则创建并注册该Bean
     */
    @Bean
    @ConditionalOnMissingBean(name = "toolInvokeListener")
    public ToolInvokeListener toolInvokeListener(DefaultToolReplyServiceImpl defaultToolReplyService) {
        return new ToolInvokeListener(defaultToolReplyService);
    }
    /**
     * 创建一个RedisTemplate Bean，用于操作Redis数据库。
     *
     * @param redisConnectionFactory Redis连接工厂，用于创建Redis连接
     * @return 配置好的RedisTemplate对象
     */
    @Bean
    public RedisTemplate<Object, Object> stringRedisTemplate(RedisConnectionFactory redisConnectionFactory) {
        // 1.创建 redisTemplate 模版
        RedisTemplate<Object, Object> template = new RedisTemplate<>();
        // 2.关联 redisConnectionFactory
        template.setConnectionFactory(redisConnectionFactory);
        // 3.创建 序列化类
        GenericToStringSerializer<Object> genericToStringSerializer = new GenericToStringSerializer<>(Object.class);
        // 6.序列化类，对象映射设置
        // 7.设置 value 的转化格式和 key 的转化格式
        template.setValueSerializer(genericToStringSerializer);
        template.setKeySerializer(new StringRedisSerializer());
        template.afterPropertiesSet();
        return template;
    }
}
