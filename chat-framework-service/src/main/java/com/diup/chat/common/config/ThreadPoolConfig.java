package com.diup.chat.common.config;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * @author lhj
 * @date 2025年03月21日 08:46:55
 * @describe 线程池配置类
 */
@Component
public class ThreadPoolConfig {

    /**
     * 创建一个名为 "dialogueMessageExecutor" 的线程池执行器Bean。
     *
     * 该线程池执行器使用ThreadPoolExecutor类创建，配置为拥有8个核心线程和16个最大线程数，
     * 允许线程在空闲时存活60秒，任务队列为LinkedBlockingQueue，容量为1024，
     * 线程工厂使用ThreadFactoryBuilder设置线程名称为"agent-dialogueMessage-pool-"，
     * 拒绝策略为CallerRunsPolicy，即当线程池无法处理新任务时，由调用线程处理被拒绝的任务。
     *
     * @return 配置好的ThreadPoolExecutor对象
     */
    @Bean("dialogueMessageExecutor")
    public ThreadPoolExecutor getDialogueMessageExecutor() {
        return new ThreadPoolExecutor(8, 16, 18L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(1024),
                new ThreadFactoryBuilder().setNameFormat("agent-dialogueMessage-pool-").build(),
                new ThreadPoolExecutor.CallerRunsPolicy());
    }
}
