package com.diup.chat.listener;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.diup.chat.common.constant.CommonConstant;
import com.diup.component.depend.annotation.ToolType;
import io.lettuce.core.dynamic.support.ReflectionUtils;
import lombok.extern.slf4j.Slf4j;
import org.springblade.core.cache.utils.CacheUtil;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.scheduling.annotation.Async;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.List;


/**
 * 项目启动事件通知
 *
 * @author Chill
 */
@Slf4j
@AutoConfiguration(CommonConstant.APPLICATION_NAME + "-StartEventListener")
public class StartEventListener {

    /**
     * Web服务器初始化后的事件处理函数。
     *
     * 在Web服务器初始化完成后，异步加载tools工具包。
     *
     * @param event Web服务器初始化完成事件对象
     * @throws Exception 如果加载工具包时发生异常，则抛出该异常
     */
    @Async
    @Order
    @EventListener(WebServerInitializedEvent.class)
    public void afterStart(WebServerInitializedEvent event) throws Exception {
        log.info("加载tools工具包完成...");
        // 获取需要处理的工具包名
        String packageName = CommonConstant.PACKAGES + ".tools";
        // 处理指定包下的工具信息
        handlerToolsInfo(packageName);
    }

    /**
     * 处理工具包信息。
     *
     * 根据指定的包名，查找并处理该包下的所有类文件。
     *
     * @param packageName 包名
     * @throws Exception 如果处理过程中发生异常，则抛出该异常
     */
    public void handlerToolsInfo(String packageName) {
        // 列出 JAR 内 /files 下的所有文件
        List<String> classList;
        try {
            // 根据包名查找所有类文件
            classList = findClasses(packageName);
        } catch (IOException e) {
            // 如果查找类文件出现IO异常，则包装为非法参数异常抛出
            throw new IllegalArgumentException(e);
        }
        // 遍历处理每一个类文件
        classList.forEach(StartEventListener::handleClassFile);
    }


    /**
     * 查找指定包名下的所有类。
     *
     * 使用Spring的ResourcePatternResolver来查找指定包名下的所有类文件，并将它们的类名返回为一个字符串列表。
     *
     * @param packageName 包名
     * @return 包含指定包名下所有类名的列表
     * @throws Exception 如果在查找过程中发生异常，则抛出该异常
     */
    public List<String> findClasses(String packageName) throws IOException {
        // 构造资源匹配模式，用于查找指定包下的所有class文件
        String pattern = "classpath*:" + packageName.replace('.', '/') + "/**/*.class";
        // 创建资源解析器实例
        ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        // 根据模式获取所有匹配的资源
        Resource[] resources = resolver.getResources(pattern);
        // 创建存储类名的列表
        List<String> classes = new ArrayList<>();
        // 遍历所有找到的资源
        for (Resource resource : resources) {
            // 从资源URL中提取类名
            String className = resource.getURL().toString()
                    .replace(resource.getURL().getProtocol() + ":", "")
                    .replace("/", ".")
                    .replace(".class", "")
                    .substring(packageName.length() + 1);
            // 重新构造完整的类名
            className = packageName + className.split(packageName)[1];
            // 将类名添加到列表中
            classes.add(className);
        }
        // 返回找到的所有类名列表
        return classes;
    }


    /**
     * 处理指定类文件的工具方法
     * @param className 要处理的完整类名
     */
    private static void handleClassFile(String className) {
        try {
            // 根据类名加载类对象
            Class<?> clazz = Class.forName(className);
            // 处理类中的所有方法
            processClassMethods(clazz);
        } catch (ClassNotFoundException e) {
            // 如果找不到类则打印异常堆栈信息
            e.printStackTrace();
        }
    }

    /**
     * 处理类中的所有方法，查找带有@Tool注解的方法
     * @param clazz 要处理的类对象
     */
    private static void processClassMethods(Class<?> clazz) {
        // 获取类中声明的所有方法
        Method[] declaredMethods = clazz.getDeclaredMethods();
        // 如果类中没有方法，直接返回
        if (declaredMethods.length == 0) return;

        // 初始化工具索引计数器
        int toolIndex = 0;
        // 遍历所有方法，只处理带有@Tool注解的方法
        for (Method method : declaredMethods) {
            // 检查方法是否包含@Tool注解
            if (method.isAnnotationPresent(Tool.class)) {
                // 处理带注解的方法，并更新工具索引
                toolIndex = processAnnotatedMethod(method, clazz, toolIndex);
            }
        }
    }

    /**
     * 处理带有@Tool注解的方法
     * @param method 被注解标记的方法
     * @param clazz 方法所属的类
     * @param toolIndex 当前工具索引
     * @return 更新后的工具索引
     */
    private static int processAnnotatedMethod(Method method, Class<?> clazz, int toolIndex) {
        // 获取方法上的注解信息
        Tool annotation = method.getAnnotation(Tool.class);
        ToolType toolType = method.getAnnotation(ToolType.class);
        // 处理方法参数信息
        JSONArray paramArr = processMethodParameters(method);
        // 构建工具描述对象
        JSONObject toolObject = createToolObject(
                clazz.getName(),
                method.getName(),
                annotation,
                toolType,
                paramArr
        );

        // 缓存工具数据
        cacheToolData(toolIndex, toolObject);
        // 返回更新后的工具索引
        return toolIndex + 1;
    }

    /**
     * 处理方法参数信息
     * @param method 要处理方法
     * @return 包含所有参数信息的JSON数组
     */
    private static JSONArray processMethodParameters(Method method) {
        // 创建用于存储参数信息的JSON数组
        JSONArray paramArr = new JSONArray();
        // 获取方法的所有参数
        Parameter[] parameters = method.getParameters();

        // 遍历所有参数
        for (int i = 0; i < parameters.length; i++) {
            // 获取当前参数
            Parameter parameter = parameters[i];
            // 为每个参数创建描述对象
            JSONObject paramObj = createParameterObject(parameter, i);
            // 将参数对象添加到数组中
            paramArr.add(paramObj);
        }

        // 返回包含所有参数信息的数组
        return paramArr;
    }

    /**
     * 创建参数描述对象
     * @param parameter 方法参数
     * @param order 参数在方法中的顺序位置
     * @return 参数描述JSON对象
     */
    private static JSONObject createParameterObject(Parameter parameter, int order) {
        // 创建用于存储参数信息的JSON对象
        JSONObject paramObj = new JSONObject();
        // 获取参数上的@ToolParam注解
        ToolParam toolParamAnnotation = parameter.getAnnotation(ToolParam.class);

        // 设置参数基本信息
        paramObj.set("paramDesc", toolParamAnnotation.description());
        paramObj.set("paramRequired", toolParamAnnotation.required());
        paramObj.set("paramType", parameter.getType().getName());
        paramObj.set("paramName", parameter.getName());
        paramObj.set("paramOrder", order);

        // 处理非基本类型的参数
        if (!parameter.getType().isPrimitive()) {
            // 递归处理参数类的字段信息
            JSONArray paramFieldArr = processParameterFields(parameter.getType());
            paramObj.set("paramValue", paramFieldArr);
        }

        // 返回构建好的参数对象
        return paramObj;
    }

    /**
     * 处理参数类的字段信息
     * @param parameterClass 参数类型对应的类
     * @return 包含字段信息的JSON数组
     */
    private static JSONArray processParameterFields(Class<?> parameterClass) {
        // 创建用于存储字段信息的JSON数组
        JSONArray paramFieldArr = new JSONArray();
        // 创建字段列表用于存储收集到的字段
        List<Field> fields = new ArrayList<>();
        // 收集类中所有字段（包括父类字段）
        ReflectionUtils.doWithFields(parameterClass, fields::add);

        // 遍历所有字段，只处理带有@ToolParam注解的字段
        for (int i = 0; i < fields.size(); i++) {
            // 获取当前字段
            Field field = fields.get(i);
            // 检查字段是否包含@ToolParam注解
            if (field.isAnnotationPresent(ToolParam.class)) {
                // 为字段创建描述对象
                JSONObject fieldObj = createFieldObject(field, i);
                // 将字段对象添加到数组中
                paramFieldArr.put(fieldObj);
            }
        }

        // 返回包含所有字段信息的数组
        return paramFieldArr;
    }

    /**
     * 创建字段描述对象
     * @param field 要描述的字段
     * @param order 字段在类中的顺序位置
     * @return 字段描述JSON对象
     */
    private static JSONObject createFieldObject(Field field, int order) {
        // 创建用于存储字段信息的JSON对象
        JSONObject fieldObj = new JSONObject();
        // 获取字段上的@ToolParam注解
        ToolParam toolParam = field.getAnnotation(ToolParam.class);

        // 设置字段基本信息
        fieldObj.set("fieldDesc", toolParam.description());
        fieldObj.set("fieldRequired", toolParam.required());
        fieldObj.set("fieldType", field.getType().getName());
        fieldObj.set("fieldName", field.getName());
        fieldObj.set("fieldOrder", order);
        // 设置字段值模板
        fieldObj.set("fieldValue", "{{param}}");

        // 返回构建好的字段对象
        return fieldObj;
    }

    /**
     * 创建工具描述对象
     * @param className 工具所属类名
     * @param methodName 工具方法名
     * @param annotation @Tool注解信息
     * @param toolType @ToolType注解信息
     * @param paramArr 参数信息数组
     * @return 完整的工具描述JSON对象
     */
    private static JSONObject createToolObject(
            String className,
            String methodName,
            Tool annotation,
            ToolType toolType,
            JSONArray paramArr
    ) {
        // 创建用于存储工具信息的JSON对象
        JSONObject entries = new JSONObject();
        // 设置工具类名
        entries.set("toolClass", className);
        // 设置工具方法名
        entries.set("toolMethod", methodName);
        // 设置工具名称
        entries.set("toolName", annotation.name());
        // 设置工具类型
        entries.set("toolType", toolType.type().getType());
        // 设置工具描述
        entries.set("toolDesc", annotation.description());
        // 设置工具参数信息
        entries.set("toolParam", paramArr);
        // 返回构建好的工具对象
        return entries;
    }

    /**
     * 缓存工具数据
     * @param toolIndex 工具索引号
     * @param toolObject 工具描述对象
     */
    private static void cacheToolData(int toolIndex, JSONObject toolObject) {
        // 将工具信息缓存到指定的缓存区域中
        CacheUtil.put(
                "agent:tools",
                CommonConstant.APPLICATION_NAME + ":",
                "tool-" + toolIndex,
                JSONUtil.toJsonStr(toolObject)
        );
    }
}
