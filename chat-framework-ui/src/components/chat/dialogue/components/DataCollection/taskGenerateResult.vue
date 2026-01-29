<template>
    <thinkingContentStep :stepTitle="title">
        <template #content>
            <!-- 生成结果状态 -->
            <div class="result-container">
                <div class="result-wrapper">
                    <span class="result-label">生成结果:</span>
                    <div class="result-content">
                        <!-- 成功状态 -->
                        <div
                            v-if="resultStatus === 'success'"
                            class="result-block success"
                            role="status"
                            aria-label="任务生成成功"
                        >
                            <el-icon class="status-icon">
                                <Check />
                            </el-icon>
                            {{ resultContent || '生成成功' }}
                        </div>

                        <!-- 失败状态 -->
                        <div
                            v-else-if="resultStatus === 'failure'"
                            class="result-block failure"
                            role="alert"
                            aria-label="任务生成失败"
                        >
                            <el-icon class="status-icon">
                                <Close />
                            </el-icon>
                            {{ resultContent || '生成失败' }}
                        </div>

                        <!-- 处理中状态 -->
                        <div v-else class="result-block processing" role="status" aria-label="任务处理中">
                            <el-icon class="status-icon processing">
                                <Loading />
                            </el-icon>
                            {{ resultContent || '处理中...' }}
                        </div>

                        <!-- 预览按钮 -->
                        <el-button
                            v-if="resultStatus === 'success'"
                            @click="handlePreview"
                            class="btn-preview"
                            type="primary"
                            size="small"
                        >
                            预览
                        </el-button>
                    </div>
                </div>
            </div>
        </template>
    </thinkingContentStep>
</template>

<script setup>
/**
 * 采集结果组件
 * @description 用于展示数据采集的结果和进度
 */
import { ref, watch } from 'vue';
import thinkingContentStep from '@/components/chat/dialogue/common/thinkingContentStep.vue';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';
import { currentViewItem } from '../DataCatalog/righStore';

defineOptions({
    name: 'TaskGenerateResult',
});

// 获取右侧面板状态管理
const { setRightPanel } = useRightPanelStore();
// 定义组件的props
const props = defineProps({
    /**
     * @description 数据对象，包含结果信息
     */
    data: {
        type: Object,
        default: () => ({}),
        required: true,
    },
});

// 响应式数据
const resultStatus = ref('');
const resultContent = ref('');
const title = ref('采集任务生成结果');

// 监听数据变化
watch(
    () => props.data,
    newData => {
        if (newData?.result) {
            resultStatus.value = newData.result.resultStatus || '';
            resultContent.value = newData.result.resultContent || '';
        }
    },
    {
        deep: true,
        immediate: true,
    }
);

/**
 * @description 预览处理
 */
const handlePreview = () => {
    console.log('预览数据', props.data);

    // 在右侧面板显示预览组件
    setRightPanel('Previewcj', {
        data: props.data?.result.entity || {},
        title: '预览生成结果',
    });
    currentViewItem.value = props.data?.result.entity || {};
    console.log('currentViewItem', currentViewItem.value);
};
</script>

<style scoped lang="scss">
// 结果容器
.result-container {
    padding: 16px 0;
}

// 结果包装器
.result-wrapper {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
}

// 结果标签
.result-label {
    color: #1d2939;
    font-size: 14px;
    font-weight: 500;
    white-space: nowrap;
}

// 结果内容区域
.result-content {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
}

// 结果状态块
.result-block {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 3px 8px;
    border-radius: 8px;
    font-weight: 500;
    font-size: 14px;
    transition: all 0.2s ease;

    &:hover {
        transform: translateY(-1px);
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
    }

    // 成功状态
    &.success {
        color: #67c23a;
        background-color: #edfcf2;
        border: 1px solid #d1fae5;
    }

    // 失败状态
    &.failure {
        color: #d00d23;
        background-color: #fef2f2;
        border: 1px solid #fecaca;
    }

    // 处理中状态
    &.processing {
        color: #f59e0b;
        background-color: #fef3c7;
        border: 1px solid #fde68a;
    }
}

// 预览按钮样式
.btn-preview {
    margin-left: 8px;
    font-size: 12px;
    padding: 4px 12px;
    height: 28px;
    border-radius: 4px;
    transition: all 0.2s ease;

    &:hover {
        transform: translateY(-1px);
        box-shadow: 0 2px 8px rgba(64, 158, 255, 0.3);
    }
}

// 状态图标样式
.status-icon {
    font-size: 16px;
    flex-shrink: 0;

    &.processing {
        animation: spin 1s linear infinite;
    }
}

// 旋转动画
@keyframes spin {
    from {
        transform: rotate(0deg);
    }
    to {
        transform: rotate(360deg);
    }
}

// 响应式设计
@media (max-width: 768px) {
    .result-wrapper {
        flex-direction: column;
        align-items: flex-start;
        gap: 8px;
    }

    .result-content {
        flex-direction: column;
        align-items: flex-start;
        gap: 8px;
    }

    .result-block {
        padding: 8px 12px;
        font-size: 13px;
    }

    .status-icon {
        font-size: 14px;
    }

    .btn-preview {
        margin-left: 0;
        align-self: flex-start;
    }
}
</style>
