import SockJS from 'sockjs-client/dist/sockjs.min.js';
import Stomp from 'stompjs';

let stompClient = null;
let isConnected = false;
let reconnectOptions = {
    enabled: false,
    maxAttempts: 5,
    delay: 3000,
};
let connectResolve = null;
let connectPromise = null;

// 订阅实例缓存（重连后自动恢复订阅）
let subscriptionInstance = null;
// 心跳定时器（避免连接被断开）
let heartbeatTimer = null;
// 重连定时器（避免重复触发重连）
let reconnectTimer = null;
// 连接上下文缓存（重连时复用）
let connectContext = {
    url: '',
    messageContent: {},
    callback: null,
    options: {},
};

/**
 * 指数退避计算重连间隔
 * @param {number} attempt 重连次数
 * @returns {number} 延迟毫秒数
 */
const calcReconnectDelay = attempt => {
    return reconnectOptions.delay * Math.min(2 ** attempt, 8); // 最大间隔不超过24秒
};

/**
 * 初始化心跳（每10秒发送一次，避免连接被服务端断开）
 */
const initHeartbeat = () => {
    // 清除原有定时器
    if (heartbeatTimer) clearInterval(heartbeatTimer);
    // 每10秒发送心跳
    heartbeatTimer = setInterval(() => {
        if (isConnected) {
            sendMessage(
                JSON.stringify({
                    type: 'heartbeat',
                    timestamp: Date.now(),
                })
            );
        }
    }, 10000);
};

/**
 * 清除心跳定时器
 */
const clearHeartbeat = () => {
    if (heartbeatTimer) {
        clearInterval(heartbeatTimer);
        heartbeatTimer = null;
    }
};

/**
 * 清除重连定时器
 */
const clearReconnectTimer = () => {
    if (reconnectTimer) {
        clearTimeout(reconnectTimer);
        reconnectTimer = null;
    }
};

/**
 * 自动重连逻辑
 */
const autoReconnect = () => {
    // 未开启重连/达到最大次数，终止
    if (!reconnectOptions.enabled || reconnectOptions.currentAttempt >= reconnectOptions.maxAttempts) {
        console.error(`❌ WebSocket重连失败：已达到最大次数(${reconnectOptions.maxAttempts})`);
        isConnected = false;
        clearReconnectTimer();
        return;
    }

    // 递增重连次数
    reconnectOptions.currentAttempt = (reconnectOptions.currentAttempt || 0) + 1;
    const delay = calcReconnectDelay(reconnectOptions.currentAttempt);
    console.log(`⚠️ 准备WebSocket第${reconnectOptions.currentAttempt}次重连，延迟${delay}ms`);

    // 延迟重连
    reconnectTimer = setTimeout(() => {
        const { url, messageContent, callback, options } = connectContext;
        connect(url, messageContent, callback, options);
    }, delay);
};

/**
 * 连接WebSocket服务器
 * @param {string} url - WebSocket服务器地址
 * @param {Object} messageContent - 消息上下文（userId/dialogueId）
 * @param {Function} callback - 消息回调函数
 * @param {Object} options - 连接选项
 */
export function connect(url, messageContent, callback, options = {}) {
    // 缓存连接上下文（用于重连）
    connectContext = { url, messageContent, callback, options };

    // 重置重连次数
    reconnectOptions.currentAttempt = 0;
    // 设置重连配置
    if (options.reconnect) {
        reconnectOptions = {
            enabled: true,
            maxAttempts: options.maxAttempts || 5,
            delay: options.reconnectDelay || 3000,
            currentAttempt: 0,
        };
    }

    // 清除原有连接和定时器
    disconnect();
    clearReconnectTimer();
    clearHeartbeat();

    // 初始化连接Promise
    connectPromise = new Promise(resolve => {
        connectResolve = resolve;

        // SockJS配置优化
        const sockJsOptions = {
            timeout: 5000,
            transports: ['websocket', 'xhr_streaming', 'xhr_polling'], // 优先原生WS
            heartbeatDelay: 10000,
            cookies: false, // 避免跨域Cookie问题
        };
        const socket = new SockJS(url, null, sockJsOptions);
        stompClient = Stomp.over(socket);

        // 禁用STOMP日志
        stompClient.debug = () => {};

        stompClient.connect(
            {},
            frame => {
                console.log('✅ WebSocket连接成功', frame);
                isConnected = true;
                clearReconnectTimer(); // 重连成功，清除定时器

                // 订阅消息
                const userId = messageContent.userId;
                const dialogueId = messageContent.dialogueId;
                if (userId && dialogueId) {
                    subscriptionInstance = stompClient.subscribe(
                        `/user/${userId}/${dialogueId}/queue/messages`,
                        message => callback(message.body)
                    );
                }

                // 执行onConnect回调
                if (options.onConnect) {
                    options.onConnect(frame);
                }

                // 初始化心跳
                initHeartbeat();

                connectResolve(true);
            },
            error => {
                console.error('❌ WebSocket连接失败:', error);
                isConnected = false;

                // 执行onError回调
                if (options.onError) {
                    options.onError(error);
                }

                connectResolve(false);

                // 自动重连
                if (reconnectOptions.enabled) {
                    autoReconnect();
                }
            }
        );
    });
}

/**
 * 异步等待连接就绪
 * @param {number} timeout - 超时时间
 * @returns {Promise<boolean>}
 */
export async function waitWsConnected(timeout = 10000) {
    if (isConnected) return true;
    if (!connectPromise) return false;

    const timeoutPromise = new Promise(resolve => setTimeout(() => resolve(false), timeout));
    return Promise.race([connectPromise, timeoutPromise]);
}

/**
 * 断开WebSocket连接
 */
export function disconnect() {
    // 清除定时器
    clearHeartbeat();
    clearReconnectTimer();

    // 取消订阅
    if (subscriptionInstance) {
        try {
            subscriptionInstance.unsubscribe();
        } catch (error) {
            console.error('❌ 取消订阅失败:', error);
        }
        subscriptionInstance = null;
    }

    // 原有断开逻辑
    if (stompClient) {
        try {
            stompClient.disconnect(() => {
                console.log('🛑 WebSocket已断开连接');
                isConnected = false;
            });
        } catch (error) {
            console.error('❌ 断开连接失败:', error);
        }
        stompClient = null;
    }
}

/**
 * 发送消息
 * @param {string} message - 消息内容
 * @param {string} destination - 目标地址
 * @returns {boolean}
 */
export function sendMessage(message, destination = '/app/send') {
    if (!stompClient || !isConnected) {
        console.error('❌ WebSocket未连接，无法发送消息');
        return false;
    }

    try {
        stompClient.send(destination, {}, message);
        return true;
    } catch (error) {
        console.error('❌ 发送消息失败:', error);
        // 发送失败触发重连
        if (reconnectOptions.enabled) {
            autoReconnect();
        }
        return false;
    }
}

/**
 * 获取连接状态
 * @returns {boolean}
 */
export function isWebSocketConnected() {
    return isConnected;
}

/**
 * 发送心跳
 * @returns {boolean}
 */
export function sendHeartbeat() {
    return sendMessage(JSON.stringify({ type: 'heartbeat', timestamp: Date.now() }));
}

/**
 * 手动触发重连
 * @returns {Promise<boolean>}
 */
export function reconnect() {
    const { url, messageContent, callback, options } = connectContext;
    reconnectOptions.currentAttempt = 0; // 重置重连次数
    return connect(url, messageContent, callback, options);
}

/**
 * 销毁WebSocket
 */
export function destroyWebSocket() {
    disconnect();
    connectContext = { url: '', messageContent: {}, callback: null, options: {} };
    connectPromise = null;
    connectResolve = null;
}
