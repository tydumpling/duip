<template>
    <div v-if="true" class="desktop-pet" :class="{ 'is-expanded': isExpanded }" :style="petStyle">
        <!-- 桌宠主体 -->
        <div class="pet-avatar" @click="toggleExpand">
            <div class="pet-icon">
                <el-icon :size="isExpanded ? 32 : 40">
                    <User />
                </el-icon>
            </div>
        </div>

        <!-- 展开面板 -->
        <Transition name="slide-up">
            <div class="pet-panel" v-if="isExpanded">
                <div class="panel-header">
                    <el-icon v-if="showIframe" @click="backToMenu" class="back-btn" :size="18" title="返回菜单">
                        <ArrowLeft />
                    </el-icon>
                    <span class="panel-title">{{ panelTitle }}</span>
                    <el-button text type="primary" size="small" @click="toggleExpand" class="close-btn" title="关闭">
                        <el-icon :size="16">
                            <Close />
                        </el-icon>
                    </el-button>
                </div>

                <!-- 功能列表 -->
                <div v-if="!showIframe" class="menu-container">
                    <div class="menu-section">
                        <div class="section-title">
                            <el-icon :size="18">
                                <TrendCharts />
                            </el-icon>
                            <span>推荐提示词</span>
                        </div>
                        <div class="prompt-list">
                            <div
                                v-for="prompt in promptSuggestions"
                                :key="prompt.text"
                                class="prompt-item"
                                @click="handlePromptClick(prompt)"
                            >
                                <span class="prompt-text">{{ prompt.text }}</span>
                                <span class="prompt-desc">{{ prompt.desc }}</span>
                                <el-icon class="prompt-arrow" :size="16">
                                    <ArrowRight />
                                </el-icon>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- iframe 对话页 -->
                <div v-else class="chat-container">
                    <iframe
                        v-if="chatUrl"
                        :src="chatUrl"
                        class="chat-iframe"
                        ref="chatIframeRef"
                        @load="handleIframeLoad"
                        frameborder="0"
                        allow="microphone; camera"
                    ></iframe>
                    <div v-else class="chat-loading">
                        <el-icon class="is-loading" :size="24">
                            <Loading />
                        </el-icon>
                        <p>加载中...</p>
                    </div>
                </div>
            </div>
        </Transition>
    </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue';
import { User, Close, Loading, ArrowLeft, ArrowRight, TrendCharts } from '@element-plus/icons-vue';
import { useRoute } from 'vue-router';

defineOptions({
    name: 'DesktopPet',
});

const props = defineProps({
    chatUrl: {
        type: String,
        default: 'https://ai-template-sigma.vercel.app',
    },
    position: {
        type: Object,
        default: () => ({
            right: '20px',
            bottom: '20px',
        }),
    },
});

const route = useRoute();
const isExpanded = ref(false);
const showIframe = ref(false);
const currentFeature = ref(null);
const chatIframeRef = ref(null);
const pendingPromptText = ref('');

// iframe 就绪状态和消息队列
const iframeReady = ref(false);
const messageQueue = ref([]);

// 桌宠位置样式
const petStyle = computed(() => {
    return {
        right: props.position.right || '20px',
        bottom: props.position.bottom || '20px',
    };
});

// 面板标题
const panelTitle = computed(() => {
    if (!showIframe.value) return '智能助手';
    return currentFeature.value?.name || '对话';
});

// 推荐提示词配置
const promptSuggestions = ref([
    {
        text: '我要采集数据',
        desc: '根据需求求采集数据，查看采集情况',
        bizType: 'cj1',
        prompt: '帮我采集数据',
    },
    {
        text: '我要编目数据',
        desc: '将数据生成目录，提供目录订阅',
        bizType: 'catalog',
        prompt: '帮我编目数据',
    },
    {
        text: '我要问数',
        desc: '查询数据，生成可视化数据图表',
        bizType: 'ws1',
        prompt: '帮我查询指标数据',
    },
    {
        text: '我要生成服务',
        desc: '根据需求生成接口，提供共享服务',
        bizType: 'service',
        prompt: '帮我生成服务接口',
    },
    {
        text: '我的知识库',
        desc: '上传文档解析，提供知识检索服务',
        bizType: 'knowledgeSearch',
        prompt: '检索知识库内容',
    },
]);

/**
 * @description 创建可序列化的消息对象
 */
const createSerializableMessage = (type, data) => {
    return {
        type: String(type),
        data: JSON.parse(JSON.stringify(data || {})),
        timestamp: Date.now(),
    };
};

/**
 * @description 监听来自 iframe 的消息
 */
const handleMessage = event => {
    // 生产环境需要验证 origin
    // if (event.origin !== 'http://localhost:5173') return;

    try {
        const messageData = event.data;
        if (!messageData || typeof messageData !== 'object') {
            return;
        }

        const { type } = messageData;

        if (type === 'iframeReady') {
            iframeReady.value = true;

            // 发送队列中的消息
            const queueLength = messageQueue.value.length;
            if (queueLength > 0) {
                const iframe = chatIframeRef.value;
                if (iframe?.contentWindow) {
                    // 🔧 遍历并发送队列消息
                    messageQueue.value.forEach((msg, index) => {
                        try {
                            // 再次确保数据可序列化
                            const safeMsg = createSerializableMessage(msg.type, msg.data);
                            iframe.contentWindow.postMessage(safeMsg, '*');
                        } catch (err) {}
                    });
                }

                // 清空队列
                messageQueue.value = [];
            }
        }
    } catch (error) {
        console.error('❌ 处理消息时出错:', error);
    }
};

const sendMessageToIframe = (type, data) => {
    const iframe = chatIframeRef.value;

    if (!iframe?.contentWindow) {
        return;
    }

    // 创建可序列化的消息
    const message = createSerializableMessage(type, data);

    // 如果 iframe 还未就绪，加入队列
    if (!iframeReady.value) {
        console.log('📥 未就绪，消息加入队列');
        messageQueue.value.push(message);
        return;
    }

    try {
        iframe.contentWindow.postMessage(message, '*');
    } catch (error) {}
};

/**
 * @description 切换展开/收起状态
 */
const toggleExpand = () => {
    isExpanded.value = !isExpanded.value;
    if (!isExpanded.value) {
        // 收起时重置状态
        showIframe.value = false;
        currentFeature.value = null;
    }
};

/**
 * @description 返回菜单
 */
const backToMenu = () => {
    showIframe.value = false;
    currentFeature.value = null;
    // 重置 iframe 状态
    iframeReady.value = false;
    messageQueue.value = [];
};

/**
 * @description 处理提示词点击
 */
const handlePromptClick = prompt => {
    currentFeature.value = {
        name: prompt.text,
        bizType: prompt.bizType,
    };

    // 保存需要传递给 iframe 的提示词文本
    pendingPromptText.value = prompt.text;

    // 重置 iframe 就绪状态（新的 iframe）
    iframeReady.value = false;
    messageQueue.value = [];

    showIframe.value = true;
};

/**
 * @description iframe 加载完成后，准备发送消息
 */
const handleIframeLoad = () => {
    sendMessageToIframe('setUserData', {
        text: pendingPromptText.value,
        username: panelTitle.value,
    });

    // 清空已发送的提示词
    pendingPromptText.value = '';
};

// 生命周期钩子
onMounted(() => {
    window.addEventListener('message', handleMessage);
});

onBeforeUnmount(() => {
    window.removeEventListener('message', handleMessage);
});
</script>
<style lang="scss" scoped>
.desktop-pet {
    position: fixed;
    z-index: 9999;
    user-select: none;

    .pet-avatar {
        width: 60px;
        height: 60px;
        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        border-radius: 50%;
        display: flex;
        align-items: center;
        justify-content: center;
        cursor: pointer;
        box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
        transition: all 0.3s ease;
        position: relative;

        &:hover {
            transform: scale(1.1);
            box-shadow: 0 6px 20px rgba(102, 126, 234, 0.6);
        }

        .pet-icon {
            color: #fff;
            display: flex;
            align-items: center;
            justify-content: center;
        }
    }

    &.is-expanded {
        .pet-avatar {
            background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
        }
    }

    .pet-panel {
        position: absolute;
        bottom: 70px;
        right: 0;
        width: 400px;
        height: 600px;
        max-width: calc(100vw - 40px);
        max-height: calc(100vh - 100px);
        background: #fff;
        border-radius: 12px;
        box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
        overflow: hidden;
        display: flex;
        flex-direction: column;

        .panel-header {
            display: flex;
            align-items: center;
            gap: 12px;
            padding: 12px 16px;
            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
            color: #fff;
            flex-shrink: 0;

            .back-btn {
                cursor: pointer;
                padding: 4px;
                border-radius: 4px;
                transition: background 0.2s;

                &:hover {
                    background: rgba(255, 255, 255, 0.2);
                }
            }

            .panel-title {
                flex: 1;
                font-size: 16px;
                font-weight: 600;
            }

            .close-btn {
                color: #fff;
                padding: 4px;

                &:hover {
                    background: rgba(255, 255, 255, 0.2);
                }
            }
        }

        .menu-container {
            flex: 1;
            overflow-y: auto;
            padding: 16px;
            background: #f8f9fa;

            .menu-section {
                margin-bottom: 24px;

                &:last-child {
                    margin-bottom: 0;
                }

                .section-title {
                    display: flex;
                    align-items: center;
                    gap: 8px;
                    margin-bottom: 12px;
                    font-size: 14px;
                    font-weight: 600;
                    color: #344054;
                }

                .prompt-list {
                    display: flex;
                    flex-direction: column;
                    gap: 8px;

                    .prompt-item {
                        background: #fff;
                        border-radius: 8px;
                        padding: 12px 16px;
                        cursor: pointer;
                        transition: all 0.2s;
                        border: 1px solid #e4e7ec;
                        display: flex;
                        flex-direction: column;
                        gap: 4px;
                        position: relative;

                        &:hover {
                            border-color: #667eea;
                            box-shadow: 0 2px 8px rgba(102, 126, 234, 0.15);
                            transform: translateX(4px);
                        }

                        .prompt-text {
                            font-size: 14px;
                            font-weight: 500;
                            color: #1d2939;
                        }

                        .prompt-desc {
                            font-size: 12px;
                            color: #667085;
                        }

                        .prompt-arrow {
                            position: absolute;
                            right: 12px;
                            top: 50%;
                            transform: translateY(-50%);
                            color: #98a2b3;
                        }
                    }
                }

                .feature-list {
                    display: flex;
                    flex-direction: column;
                    gap: 8px;

                    .feature-item {
                        background: #fff;
                        border-radius: 8px;
                        padding: 12px 16px;
                        cursor: pointer;
                        transition: all 0.2s;
                        border: 1px solid #e4e7ec;
                        display: flex;
                        align-items: center;
                        gap: 12px;
                        position: relative;

                        &:hover {
                            border-color: #667eea;
                            box-shadow: 0 2px 8px rgba(102, 126, 234, 0.15);
                            transform: translateX(4px);
                        }

                        .feature-icon {
                            width: 40px;
                            height: 40px;
                            border-radius: 8px;
                            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
                            display: flex;
                            align-items: center;
                            justify-content: center;
                            color: #fff;
                            flex-shrink: 0;
                        }

                        .feature-content {
                            flex: 1;
                            display: flex;
                            flex-direction: column;
                            gap: 4px;

                            .feature-name {
                                font-size: 14px;
                                font-weight: 500;
                                color: #1d2939;
                            }

                            .feature-desc {
                                font-size: 12px;
                                color: #667085;
                            }
                        }

                        .feature-arrow {
                            color: #98a2b3;
                            flex-shrink: 0;
                        }
                    }
                }
            }
        }

        .chat-container {
            flex: 1;
            position: relative;
            background: #f5f5f5;

            .chat-iframe {
                width: 100%;
                height: 100%;
                border: none;
                display: block;
            }

            .chat-loading {
                display: flex;
                flex-direction: column;
                align-items: center;
                justify-content: center;
                height: 100%;
                color: #98a2b3;

                p {
                    margin-top: 12px;
                    font-size: 14px;
                }
            }
        }
    }
}

.slide-up-enter-active,
.slide-up-leave-active {
    transition: all 0.3s ease;
}

.slide-up-enter-from {
    opacity: 0;
    transform: translateY(20px);
}

.slide-up-leave-to {
    opacity: 0;
    transform: translateY(20px);
}
</style>
