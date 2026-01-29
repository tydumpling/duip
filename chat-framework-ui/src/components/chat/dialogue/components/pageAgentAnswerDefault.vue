<template>
    <div class="ask">
        <div class="ask_icon">
            <img src="/chat/dialogue/ask_icon.png" />
        </div>
        <div class="ask_content">
            <div class="ask_title">
                <p>欢迎使用智能助手～</p>
                <small>我是您的人工智能助手，很高兴为您服务。在这里，您可以问我任何问题，我会尽我所能帮助您。</small>
            </div>

            <!-- <div class="task_section">
                <div class="task_prompt">
                    <span>你可以试着生成任务:</span>
                    <span class="refresh_btn" @click="refreshHandle">
                        <i class="el-icon-refresh"></i>
                        换一换
                    </span>
                </div>

                <div class="task_cards">
                    <div
                        v-for="(task, index) in defaultAskList"
                        :key="index"
                        class="task_card"
                        @click="handleTaskClick(task)"
                    >
                        <div class="task_icon">
                            <i class="el-icon-connection"></i>
                        </div>
                        <div class="task_info">
                            <h4>{{ task.title }}</h4>
                            <p>{{ task.description }}</p>
                        </div>
                        <div class="task_action">
                            <span>去生成></span>
                        </div>
                    </div>
                </div>
            </div> -->
        </div>
    </div>
</template>

<script setup name="pageAgentAnswerDefault">
/**
 * 默认回答页面组件
 * 显示欢迎信息和示例任务
 */
import { ref } from 'vue';
import { publicPath } from '@/components/chat/dialogue/store/main.js';

/**
 * 默认任务列表
 */
const defaultAskList = ref([
    {
        title: '01.数据采集',
        description: '采集数据，查看采集情况',
    },
    {
        title: '02.API生成',
        description: '生成接口，调用接口测试',
    },
]);

/**
 * 刷新任务列表
 */
const refreshHandle = () => {
    console.log('换一批');
};

/**
 * 处理任务卡片点击
 * @param {Object} task - 任务对象
 */
const handleTaskClick = task => {
    console.log('点击任务:', task);
    // 这里可以添加任务点击后的逻辑，比如发送消息或跳转
};
</script>

<style lang="scss" scoped>
.ask {
    display: flex;
    gap: 12px;
    width: 850px;
}

.ask_icon {
    flex-shrink: 0;

    img {
        width: 40px;
        height: 40px;
        border-radius: 50%;
    }
}

.ask_content {
    flex: 1;
    border-radius: 8px;
    padding: 16px;
    box-shadow: 0px 0px 10px 0px rgba(222, 230, 240, 0.6);
    background: #fff;
}

.ask_title {
    margin-bottom: 20px;

    p {
        font-size: 18px;
        font-weight: 600;
        color: #333;
        margin: 0 0 8px 0;
    }

    small {
        font-size: 14px;
        color: #666;
        line-height: 1.5;
    }
}

.task_section {
    .task_prompt {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 16px;
        font-size: 14px;
        color: #666;

        .refresh_btn {
            display: flex;
            align-items: center;
            gap: 4px;
            cursor: pointer;
            color: #409eff;
            font-size: 12px;

            &:hover {
                color: #66b1ff;
            }
        }
    }
}

.task_cards {
    display: flex;
    gap: 12px;
}

.task_card {
    flex: 1;
    display: flex;
    align-items: center;
    padding: 16px;
    background: #f8f9fa;
    border: 1px solid #e9ecef;
    border-radius: 8px;
    cursor: pointer;
    transition: all 0.3s ease;

    &:hover {
        border-color: #409eff;
        box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
        transform: translateY(-2px);
    }
}

.task_icon {
    margin-right: 12px;

    i {
        font-size: 20px;
        color: #409eff;
    }
}

.task_info {
    flex: 1;

    h4 {
        font-size: 14px;
        font-weight: 600;
        color: #333;
        margin: 0 0 4px 0;
    }

    p {
        font-size: 12px;
        color: #666;
        margin: 0;
        line-height: 1.4;
    }
}

.task_action {
    span {
        font-size: 12px;
        color: #409eff;
        font-weight: 500;
    }
}
</style>
