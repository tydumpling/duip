package com.diup.chat.pojo.vo;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import reactor.core.publisher.Flux;

import java.io.Serializable;

/**
 * @author lhj
 * @date 2025年03月07日 08:54:04
 * @describe 对话回复VO载体类
 */
public class ReplyMessageCarrier implements Serializable {
    private transient Flux<String> thinkingMessage;
    private JSONObject replyMessageObj;
    private JSONArray replyMessageArr;

    /**
     * ReplyMessageCarrier的构造函数。
     *
     * @param replyMessageObj 包含回复消息的JSON对象
     * @param replyMessageArr 包含回复消息的JSON数组
     * @param thinkingMessage 包含思考消息的响应式流
     */
    public ReplyMessageCarrier(JSONObject replyMessageObj,JSONArray replyMessageArr,Flux<String> thinkingMessage) {
        this.replyMessageObj = replyMessageObj;
        this.replyMessageArr = replyMessageArr;
        this.thinkingMessage = thinkingMessage;
    }

    /**
     * ReplyMessageCarrier的无参构造函数。
     * 初始化ReplyMessageCarrier对象，将replyMessageObj、replyMessageArr和thinkingMessage属性设置为null。
     */
    public ReplyMessageCarrier() {
        this.replyMessageObj = null;
        this.replyMessageArr = null;
        this.thinkingMessage = null;
    }

    /**
     * 获取包含回复消息的JSON对象。
     *
     * @return 包含回复消息的JSON对象
     */
    public JSONObject getReplyMessageObj() {
        return replyMessageObj;
    }

    /**
     * 设置包含回复消息的JSON对象。
     *
     * @param replyMessageObj 包含回复消息的JSON对象
     */
    public void setReplyMessageObj(JSONObject replyMessageObj) {
        this.replyMessageObj = replyMessageObj;
    }
    /**
     * 获取包含回复消息的JSON数组。
     *
     * @return 包含回复消息的JSON数组
     */
    public JSONArray getReplyMessageArr() {
        return replyMessageArr;
    }

    /**
     * 设置包含回复消息的JSON数组。
     *
     * @param replyMessageArr 包含回复消息的JSON数组
     */
    public void setReplyMessageArr(JSONArray replyMessageArr) {
        this.replyMessageArr = replyMessageArr;
    }
    /**
     * 获取包含思考消息的响应式流。
     *
     * @return 包含思考消息的响应式流
     */
    public Flux<String> getThinkingMessage() {
        return thinkingMessage;
    }

    /**
     * 设置包含思考消息的响应式流。
     *
     * @param thinkingMessage 包含思考消息的响应式流
     */
    public void setThinkingMessage(Flux<String> thinkingMessage) {
        this.thinkingMessage = thinkingMessage;
    }

    /**
     * 根据给定的对象生成回复消息载体。
     *
     * @param object 待解析的对象
     * @return 返回生成的回复消息载体
     */
    public static ReplyMessageCarrier replyMessage(Object object) {
        JSONObject parseObj = JSONUtil.parseObj(object);
        return replyMessageObj(parseObj);
    }

    /**
     * 根据给定的JSON对象生成回复消息载体。
     *
     * @param jsonObject 包含回复消息的JSON对象
     * @return 返回生成的回复消息载体
     */
    public static ReplyMessageCarrier replyMessageObj(JSONObject jsonObject) {
        return new ReplyMessageCarrier(jsonObject,null,null);
    }

    /**
     * 根据给定的JSON数组生成回复消息载体。
     *
     * @param jsonArray 包含回复消息的JSON数组
     * @return 返回生成的回复消息载体
     */
    public static ReplyMessageCarrier replyMessageArr(JSONArray jsonArray) {
        return new ReplyMessageCarrier(null,jsonArray,null);
    }

    /**
     * 根据给定的思考消息流生成思考消息载体。
     *
     * @param thinkingMessage 包含思考消息的响应式流
     * @return 返回生成的思考消息载体
     */
    public static ReplyMessageCarrier thinkingMessage(Flux<String> thinkingMessage) {
        return new ReplyMessageCarrier(null,null,thinkingMessage);
    }

}
