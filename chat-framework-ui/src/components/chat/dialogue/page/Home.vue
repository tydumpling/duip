<template>
    <el-container class="agent-container">
        <el-header class="header">
            <div class="logo">
                <img src="/chat/dialogue/indexlogo.png" alt="logo" />
                <span>AI数据治理智能体平台</span>
                <div class="ml-2">
                    <Icon
                        :name="!isShowAside ? 'tree-zhankai' : 'tree-shousuo'"
                        @click="isShowAside = !isShowAside"
                        :size="22"
                    />
                </div>
            </div>
            <div class="container_agent_header">
                <div class="header_user" v-if="token">
                    <img class="top-bar__img" :src="userStore.avatar.replace(/^\/+/, '')" @click="userStore.toCeshi" />
                    <el-dropdown>
                        <span class="el-dropdown-link">
                            {{ userStore.userInfo.real_name }}
                            <el-icon class="el-icon--right">
                                <arrow-down />
                            </el-icon>
                        </span>
                        <template #dropdown>
                            <el-dropdown-menu>
                                <el-dropdown-item>
                                    <router-link to="/index">{{ $t('navbar.dashboard') }}</router-link>
                                </el-dropdown-item>
                                <el-dropdown-item>
                                    <span @click="pushToManage(`${appTarget}/info/index`)">
                                        {{ $t('navbar.userinfo') }}
                                    </span>
                                </el-dropdown-item>
                                <el-dropdown-item>
                                    <span @click="pushToManage(`${appTarget}/prompt/index`)">
                                        {{ '后台管理' }}
                                    </span>
                                </el-dropdown-item>
                                <el-dropdown-item @click="userStore.logout" divided>
                                    {{ $t('navbar.logOut') }}
                                </el-dropdown-item>
                            </el-dropdown-menu>
                        </template>
                    </el-dropdown>
                </div>
                <div class="user-info" v-else @click="userStore.login">
                    <span>立即登录</span>
                    <img class="avatar" :src="deFaultAvatar" alt="avatar" />
                </div>
            </div>
        </el-header>
        <el-container class="content">
            <!-- 顶部导航 -->
            <transition name="slide">
                <el-aside width="auto" style="overflow: visible" v-if="isShowAside">
                    <agentTree :showHeader="false"></agentTree>
                </el-aside>
            </transition>
            <div class="box">
                <!-- 欢迎区域 -->
                <div class="welcome-section">
                    <h1 class="welcome-title">
                        您好！欢迎来到
                        <span class="highlight">AI数据治理</span>
                        小助手
                    </h1>
                    <p class="welcome-subtitle">我可以为您提供数据治理的相关服务哦~</p>
                </div>

                <!-- 输入框区域 -->
                <div class="mt-14">
                    <dialogueInput @sendMessage="SendIndexMessage" ref="dialogInputRef" />
                </div>
                <!-- 功能卡片区域 -->
                <div class="feature-grid" :class="{ collapsed: !isExpanded }">
                    <div
                        class="feature-card"
                        v-for="(item, index) in menuList"
                        :key="index"
                        @mouseenter="handleCardMouseEnter(index)"
                        @mouseleave="handleCardMouseLeave(index)"
                        @click="handleFirst(item)"
                    >
                        <div class="flex">
                            <div :class="`item-${index + 1}`" class="card-icon-wrapper"></div>
                            <div class="right">
                                <div class="card-icon">{{ item.indexTitle }}</div>
                                <div class="card-desc">{{ item.info }}</div>
                            </div>
                        </div>

                        <!-- 子项菜单 -->
                        <div
                            class="child-menu"
                            v-if="item.child && item.child.length && activeCardIndex === index"
                            @mouseenter="handleChildMenuMouseEnter"
                            @mouseleave="activeCardIndex = null"
                        >
                            <div class="child-menu-content">
                                <div
                                    class="child-menu-item"
                                    v-for="(child, childIndex) in item.child"
                                    :key="childIndex"
                                    @click.stop="handleSecond(child)"
                                >
                                    <Icon
                                        :name="child.icon"
                                        :size="20"
                                        class="child-icon mt-1"
                                        v-if="child.icon"
                                    ></Icon>
                                    <div class="child-info">
                                        <h4>{{ child.childName }}</h4>
                                        <p>{{ child.childInfo }}</p>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </el-container>
        <DesktopPet />
    </el-container>
</template>

<script setup>
import { ref, useTemplateRef, computed, defineAsyncComponent } from 'vue';
// 延迟加载 agentTree，只有在需要显示时才加载
const agentTree = defineAsyncComponent(() => import('@/components/chat/dialogue/components/AgentLeft/agent-tree.vue'));
import dialogueInput from '@/components/chat/dialogue/main/dialogInput.vue';
import { useSessionStore } from '@/components/chat/dialogue/store/modules/session.js';
import { useUserStore } from '@/components/chat/dialogue/store/modules/user';
import { useDialogInput } from '@/components/chat/dialogue/hooks/useDialogInput.js';
import { menuList } from '@/components/chat/dialogue/store/input.js';
import deFaultAvatar from '/chat/dialogue/indexpeople.png';
import { publicPath } from '@/components/chat/dialogue/store/main.js';
import DesktopPet from '@/components/chat/dialogue/page/DesktopPet.vue';
const { selectItem } = useDialogInput();
const isExpanded = ref(true);
const isShowAside = ref(false);
const sessionStore = useSessionStore();
const userStore = useUserStore();
const token = computed(() => userStore.token);
const dialogInputRef = useTemplateRef('dialogInputRef');
// 添加当前激活的卡片索引
const activeCardIndex = ref(null);
// 添加计时器引用
let menuCloseTimer = null;
const appTarget = import.meta.env.VITE_APP_TARGET;
const pushToManage = url => {
    window.open(url, '_blank');
};

// 鼠标进入卡片事件处理
const handleCardMouseEnter = index => {
    // 清除之前的计时器
    if (menuCloseTimer) {
        clearTimeout(menuCloseTimer);
        menuCloseTimer = null;
    }
    activeCardIndex.value = index;
};

// 鼠标离开卡片事件处理
const handleCardMouseLeave = index => {
    // 使用计时器延迟关闭菜单
    menuCloseTimer = setTimeout(() => {
        if (activeCardIndex.value === index) {
            activeCardIndex.value = null;
        }
    }, 300);
};

// 鼠标进入子菜单事件处理
const handleChildMenuMouseEnter = () => {
    // 清除关闭计时器
    if (menuCloseTimer) {
        clearTimeout(menuCloseTimer);
        menuCloseTimer = null;
    }
};

// 处理卡片点击事件
const handleFirst = item => {
    console.log('item', item);
    selectItem(item);
};

// 处理子项点击事件
const handleSecond = item => {
    console.log('item', item);

    selectItem(item);
};

const SendIndexMessage = async (message, files = []) => {
    try {
        sessionStore.setCurrentSession({
            title: message,
        });

        // 将消息和文件信息存储到 sessionStore 中
        sessionStore.setPendingMessage(message, files);

        await sessionStore.createSessionList(message);
    } catch (error) {
        console.error('发送消息失败:', error);
    }
};
</script>

<style lang="scss" scoped>
/* 滑入滑出动画 */
.slide-enter-active,
.slide-leave-active {
    transition: transform 0.3s ease-in-out;
}
.slide-enter {
    transform: translateX(100%); /* 从左侧滑入 */
}
.slide-leave-to {
    transform: translateX(-100%); /* 向右侧滑出 */
}
.agent-container {
    width: 100%;
    height: 100%;
    // 使用 CSS 的 image-set 或延迟加载背景图，优化首屏性能
    background: url('/chat/dialogue/index_bj.png') no-repeat center top / 100% 100%;
    // 如果背景图很大，可以考虑使用 loading="lazy" 或预加载策略

    .header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        padding: 30px 40px;
        .logo {
            display: flex;
            align-items: center;
            gap: 8px;

            span {
                font-size: 24px;
                font-weight: bold;
                color: #1d2939;
            }
        }

        .user-info {
            display: flex;
            align-items: center;
            gap: 8px;
            cursor: pointer;

            span {
                font-size: 14px;
                color: #1570ef;
            }

            .avatar {
                width: 24px;
                height: 24px;
                border-radius: 50%;
            }
        }
    }

    .content {
        flex: 1;
        overflow: auto;

        .box {
            width: 100%;
            max-width: 1080px;
            margin: 0 auto;
        }
    }

    .welcome-section {
        text-align: center;
        //margin-bottom: 60px;
        margin-top: 10rem;
        .welcome-title {
            font-size: 42px;
            font-weight: bold;
            color: #000;
            margin-bottom: 40px;

            .highlight {
                color: #0f50f5;
                background: linear-gradient(90deg, #00a6ff 3.25%, #0d4cf8 46.28%, #cc65f9 98.88%);
                background-clip: text;
                -webkit-background-clip: text;
                -webkit-text-fill-color: transparent;
            }
        }

        .welcome-subtitle {
            font-size: 28px;
            color: #525252;
        }
    }

    .input-section {
        max-width: 800px;
        margin: 0 auto 40px;

        .input-wrapper {
            background: $bg;
            border: 1px solid #e8e8e8;
            border-radius: 8px;
            padding: 16px;

            input {
                width: 100%;
                border: none;
                outline: none;
                font-size: 14px;
                margin-bottom: 12px;

                &::placeholder {
                    color: #999;
                }
            }

            .input-tools {
                display: flex;
                justify-content: space-between;
                align-items: center;

                .deep-thought {
                    color: #666;
                    font-size: 14px;
                    background: #f5f5f5;
                    padding: 4px 8px;
                    border-radius: 4px;
                }

                .action-buttons {
                    display: flex;
                    gap: 8px;

                    .tool-btn {
                        background: none;
                        border: none;
                        cursor: pointer;
                        padding: 8px;
                    }

                    .send-btn {
                        background: #1890ff;
                        color: white;
                        border: none;
                        border-radius: 4px;
                        padding: 8px 16px;
                        cursor: pointer;
                    }
                }
            }
        }
    }

    .feature-grid {
        display: flex;
        gap: 16px;
        margin-top: 40px;
        position: relative;
        justify-content: center;
        align-items: stretch;
        flex-wrap: wrap;
        width: 100%;
        &.collapsed {
            height: 146px;
            overflow: hidden;
        }

        .feature-card {
            position: relative;
            background: $bg;
            border-radius: 8px;
            box-shadow: 2px 2px 10px 0px rgba(94, 137, 249, 0.08);
            padding: 20px;
            cursor: pointer;
            transition: all 0.3s;
            flex: 1;
            min-width: 160px;
            max-width: 200px;
            display: flex;
            flex-direction: column;

            @media (max-width: 1200px) {
                min-width: 140px;
                max-width: 180px;
                padding: 16px;
            }

            @media (max-width: 768px) {
                min-width: calc(50% - 8px);
                max-width: calc(50% - 8px);
            }

            .item-1 {
                background: url('/chat/dialogue/cardimg1.png') no-repeat center;
                background-size: contain;
            }

            .item-2 {
                background: url('/chat/dialogue/cardimg2.png') no-repeat center;
                background-size: contain;
            }

            .item-3 {
                background: url('/chat/dialogue/cardimg3.png') no-repeat center;
                background-size: contain;
            }

            .item-4 {
                background: url('/chat/dialogue/cardimg4.png') no-repeat center;
                background-size: contain;
            }

            .item-5 {
                background: url('/chat/dialogue/cardimg5.png') no-repeat center;
                background-size: contain;
            }

            .item-6 {
                background: url('/chat/dialogue/cardimg6.png') no-repeat center;
                background-size: contain;
            }

            .item-7 {
                background: url('/chat/dialogue/cardimg7.png') no-repeat center;
                background-size: contain;
            }

            .item-8 {
                background: url('/chat/dialogue/cardimg8.png') no-repeat center;
                background-size: contain;
            }

            &:hover {
                transform: translateY(-4px);
                box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
            }

            .flex {
                display: flex;
                align-items: flex-start;
                gap: 12px;
            }

            .card-icon-wrapper {
                width: 40px;
                height: 40px;
                flex-shrink: 0;
            }

            .right {
                flex: 1;
                display: flex;
                flex-direction: column;
                min-width: 0;
            }

            .card-icon {
                font-size: 18px;
                font-weight: 600;
                color: #101828;
                margin-bottom: 8px;
                line-height: 1.4;
            }

            .card-desc {
                font-size: 13px;
                color: #667085;
                line-height: 1.5;
            }

            // 子菜单样式
            .child-menu {
                position: absolute;
                bottom: 160px;
                left: 0;
                z-index: 100;
                padding-top: 8px;
                .child-menu-content {
                    background: $bg;
                    border-radius: 8px;
                    box-shadow: 0px 0px 10px 0px rgba(222, 230, 240, 0.6);
                    padding: 8px;
                    width: 300px;

                    .child-menu-item {
                        display: flex;
                        padding: 10px;
                        border-radius: 4px;

                        .child-icon {
                            margin-right: 10px;
                        }

                        .child-info {
                            h4 {
                                font-size: 14px;
                                color: #1d2939;
                                margin: 0 0 5px 0;
                                font-weight: normal;
                            }

                            p {
                                font-size: 12px;
                                color: #475467;
                                margin: 0;
                            }
                        }

                        &:hover {
                            background-color: #eff8ff;
                            h4 {
                                color: #1570ef;
                            }
                        }
                    }
                }
            }
        }
    }

    .collapse-btn {
        height: 40px;
        display: flex;
        align-items: center;
        gap: 10px;
        font-size: 14px;
        color: #475467;
        cursor: pointer;

        img {
            transition: transform 0.3s ease;

            &.rotate {
                transform: rotate(270deg);
            }
        }

        &:hover {
            color: #1570ef;
        }
    }
}
</style>
