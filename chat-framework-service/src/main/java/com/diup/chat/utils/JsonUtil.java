package com.diup.chat.utils;

import com.diup.component.util.exception.RunTimeException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Objects;

/**
 * JSON工具类
 * 提供JSON字符串与Java对象之间的转换功能
 */
public class JsonUtil {

    /**
     * 全局ObjectMapper实例，用于JSON序列化和反序列化
     */
    private static final ObjectMapper objectMapper =new ObjectMapper();
    /**
     * 私有构造函数，防止实例化
     */
    private JsonUtil(){
    }

    /**
     * 将JSON字符串转换为指定类型的对象
     * @param str JSON字符串
     * @param clazz 目标类的Class对象
     * @param <T> 泛型参数，表示目标类型
     * @return 转换后的对象，如果输入字符串为空则返回null
     * @throws RunTimeException 当JSON解析失败时抛出此异常
     */
    public static <T> T toJsonobject(String str,Class<T> clazz) {
        //判断输入字符串是否为空，如果为空则直接返回null
        if (Objects.isNull(str)) {
            return null;
        }
        try {
            //使用全局ObjectMapper实例将JSON字符串转换为目标类型的对象
            return objectMapper.readValue(str, clazz);
        } catch (JsonProcessingException e) {
            //当JSON解析出现异常时，封装为RunTimeException并抛出
            throw new RunTimeException("json parse error", e);
        }
    }
}
