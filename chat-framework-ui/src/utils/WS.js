import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

class Ws {
    constructor() {
        this.client = null;
        this.subscription = null;
        this.isConnected = false;
        this.connectContext = null;
        this.beforeReconnect = null;
        this.onConnectCallback = null;
        this.onDisconnectCallback = null;
        this.onErrorCallback = null;
    }

    /**
     * 连接WebSocket
     * @param {string} url - WebSocket服务器地址
     * @param {object} params - 连接参数 {userId, dialogueId}
     * @param {function} msgFn - 消息回调函数
     * @param {object} options - 可选配置
     * @param {number} options.maxReconnectAttempts - 最大重连次数，默认5
     * @param {number} options.reconnectDelay - 重连延迟(ms)，默认3000
     * @param {number} options.heartbeatIncoming - 接收心跳间隔(ms)，默认10000
     * @param {number} options.heartbeatOutgoing - 发送心跳间隔(ms)，默认10000
     * @param {boolean} options.debug - 是否开启调试日志，默认false
     */
    connect(url, params, msgFn, options = {}) {
        return new Promise((resolve, reject) => {
            try {
                // 保存连接上下文
                this.connectContext = { url, params, msgFn, options };

                // 清理旧连接
                if (this.client) {
                    this.dispose();
                }

                // 配置默认选项
                const {
                    maxReconnectAttempts = 5,
                    reconnectDelay = 3000,
                    heartbeatIncoming = 10000,
                    heartbeatOutgoing = 10000,
                    debug = false,
                } = options;

                // 创建STOMP客户端
                this.client = new Client({
                    // WebSocket工厂函数（使用SockJS）
                    webSocketFactory: () => {
                        return new SockJS(url, null, {
                            timeout: 5000,
                            transports: ['websocket', 'xhr_streaming', 'xhr_polling'],
                        });
                    },

                    // 连接头部（可选）
                    connectHeaders: {},

                    // 调试日志
                    debug: debug ? str => console.log('[STOMP Debug]', str) : () => {},

                    // 自动重连配置
                    reconnectDelay: reconnectDelay, // 重连延迟
                    heartbeatIncoming: heartbeatIncoming, // 接收心跳间隔
                    heartbeatOutgoing: heartbeatOutgoing, // 发送心跳间隔

                    // 连接超时
                    connectionTimeout: 10000,

                    // 连接成功回调
                    onConnect: frame => {
                        console.log('✅ WebSocket连接成功', frame);
                        this.isConnected = true;

                        // 订阅消息
                        const { userId, dialogueId } = params;
                        if (userId && dialogueId) {
                            // 订阅路径
                            const destination = `/user/${userId}/${dialogueId}/queue/messages`;

                            this.subscription = this.client.subscribe(destination, message => {
                                if (msgFn) {
                                    try {
                                        msgFn({ data: message.body });
                                    } catch (error) {
                                        console.error('❌ 消息处理失败:', error);
                                    }
                                }
                            });
                        }

                        // 执行连接回调
                        if (this.onConnectCallback) {
                            this.onConnectCallback(frame);
                        }

                        resolve(this.client);
                    },

                    // 连接断开回调
                    onDisconnect: frame => {
                        // console.log('⚠️ WebSocket连接断开', frame);
                        this.isConnected = false;

                        // 执行断开回调
                        if (this.onDisconnectCallback) {
                            this.onDisconnectCallback(frame);
                        }
                    },

                    // STOMP错误回调
                    onStompError: frame => {
                        console.error('❌ STOMP协议错误:', frame.headers['message']);
                        console.error('详细信息:', frame.body);
                        this.isConnected = false;

                        // 执行错误回调
                        if (this.onErrorCallback) {
                            this.onErrorCallback(frame);
                        }

                        reject(new Error(frame.headers['message']));
                    },

                    // WebSocket错误回调
                    onWebSocketError: event => {
                        console.error('❌ WebSocket连接错误:', {
                            type: event.type,
                            target: event.target?.url,
                            readyState: event.target?.readyState,
                            error: event.error,
                            timestamp: new Date().toISOString(),
                        });
                    },

                    // 重连前回调
                    beforeConnect: () => {
                        // console.log('🔄 准备连接/重连 WebSocket...');
                        if (this.beforeReconnect) {
                            this.beforeReconnect();
                        }
                    },
                });

                // 设置最大重连次数（通过修改内部属性）
                if (maxReconnectAttempts > 0) {
                    let reconnectAttempts = 0;
                    const originalReconnectDelay = this.client.reconnectDelay;

                    // 包装reconnectDelay为函数，实现重连次数限制
                    Object.defineProperty(this.client, 'reconnectDelay', {
                        get: () => {
                            if (reconnectAttempts >= maxReconnectAttempts) {
                                console.error(`❌ 达到最大重连次数(${maxReconnectAttempts})，停止重连`);
                                return 0; // 返回0表示不再重连
                            }
                            reconnectAttempts++;
                            console.log(`🔄 第${reconnectAttempts}次重连尝试...`);
                            return originalReconnectDelay;
                        },
                        set: value => {
                            // 允许外部修改
                        },
                    });

                    // 连接成功后重置计数器
                    const originalOnConnect = this.client.onConnect;
                    this.client.onConnect = frame => {
                        reconnectAttempts = 0;
                        originalOnConnect.call(this.client, frame);
                    };
                }

                // 激活连接
                this.client.activate();
            } catch (error) {
                console.error('❌ 创建WebSocket连接失败:', error);
                reject(error);
            }
        });
    }

    /**
     * 发送消息
     * @param {string} destination - 目标地址
     * @param {object} message - 消息内容
     * @param {object} headers - 可选的消息头
     * @returns {boolean} 是否发送成功
     */
    send(destination, message, headers = {}) {
        if (!this.client || !this.isConnected) {
            console.error('❌ WebSocket未连接，无法发送消息');
            return false;
        }

        try {
            this.client.publish({
                destination: destination,
                body: JSON.stringify(message),
                headers: headers,
            });
            console.log('📤 消息已发送:', destination);
            return true;
        } catch (error) {
            console.error('❌ 发送消息失败:', error);
            return false;
        }
    }

    /**
     * 断开连接
     * @returns {Promise<void>}
     */
    async dispose() {
        if (!this.client) return;

        try {
            // 取消订阅
            if (this.subscription) {
                this.subscription.unsubscribe();
                this.subscription = null;
            }

            // 停用客户端（会自动断开连接）
            await this.client.deactivate();
            console.log('🛑 WebSocket已断开');
            this.isConnected = false;
            this.client = null;
        } catch (error) {
            console.warn('⚠️ 断开连接时出现错误:', error);
        }
    }

    /**
     * 手动重连
     * @returns {Promise}
     */
    reconnect() {
        if (!this.connectContext) {
            console.error('❌ 无连接上下文，无法重连');
            return Promise.reject(new Error('无连接上下文'));
        }

        const { url, params, msgFn, options } = this.connectContext;
        return this.connect(url, params, msgFn, options);
    }

    /**
     * 获取连接状态
     * @returns {boolean}
     */
    getConnectionStatus() {
        return this.isConnected && this.client?.connected;
    }

    /**
     * 设置连接回调
     * @param {function} callback
     */
    onConnect(callback) {
        this.onConnectCallback = callback;
    }

    /**
     * 设置断开连接回调
     * @param {function} callback
     */
    onDisconnect(callback) {
        this.onDisconnectCallback = callback;
    }

    /**
     * 设置错误回调
     * @param {function} callback
     */
    onError(callback) {
        this.onErrorCallback = callback;
    }

    /**
     * 设置重连前回调
     * @param {function} callback
     */
    setBeforeReconnect(callback) {
        this.beforeReconnect = callback;
    }
}

// 心跳检查对象（保持向后兼容，但已不需要手动管理）
const heartCheck = {
    timeout: 10000,
    timeoutObj: null,
    serverTimeoutObj: null,
    reset() {
        clearTimeout(this.timeoutObj);
        clearTimeout(this.serverTimeoutObj);
        return this;
    },
    start() {
        console.warn('');
    },
};

export { heartCheck, Ws };
