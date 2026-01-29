package com.diup.chat.aspect;

import com.diup.chat.annotation.UpdateMessage;
import com.diup.chat.service.impl.HistoryMakeSelectServiceImpl;
import jakarta.annotation.Resource;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;


/**
 * @author liuxu
 * @date 2025/7/25
 * @description
 */
@Aspect
@Component
public class UpdateMessageAspect {

    @Resource
    private HistoryMakeSelectServiceImpl makeSelectService;

    /**
     * 在方法执行完毕后执行的切面方法。
     *
     * @param joinPoint 切点信息
     * @param updateMessage 切点方法上的@UpdateMessage注解
     * @param result 切点方法的返回值
     */
    @AfterReturning(pointcut = "@annotation(updateMessage)",returning = "result")
    public void logAfterReturning(JoinPoint joinPoint, UpdateMessage updateMessage, Long result) {
        if (result != null) {
            makeSelectService.makeMessageContent(result);
        }
    }
}
