<template>
    <common-thinkingContentStep :stepTitle="dataList.stepTitle">
        <template #content>
            <div class="step-content">
                <div class="export-excel-btn-wrapper">
                    <button
                        v-if="showKnowledgeGraph"
                        class="export-excel-btn knowledge-graph-btn mr-2"
                        @click="openKnowledgeGraph"
                        :disabled="knowledgeGraphLoading"
                    >
                        <el-icon class="export-icon"><Document /></el-icon>
                        <span>{{ knowledgeGraphLoading ? '图谱关联中...' : '关联知识图谱' }}</span>
                    </button>
                    <button
                        v-if="showDownLoad"
                        class="export-excel-btn"
                        @click="handleExportExcel"
                        :disabled="exportLoading"
                    >
                        <el-icon class="export-icon"><Document /></el-icon>
                        <span>{{ exportLoading ? '导出中...' : '导出数据' }}</span>
                    </button>
                </div>
                <div class="extraText" v-if="extraText">
                    {{ extraText }}
                </div>
                <div class="markdown-wrapper">
                    <XMarkdown
                        :markdown="dataList.markdown"
                        class="self-markdown-body"
                        :code-x-slot="selfCodeXSlot"
                        :mermaid-config="selfMermaidConfig"
                        :allow-html="true"
                    />
                </div>
                <slot name="content"></slot>
            </div>
            <div class="knowledge-source" v-if="knowledgeSourceList && knowledgeSourceList.length > 0">
                <div class="knowledge-source-title">知识来源</div>
                <div class="knowledge-source-list">
                    <div v-for="(item, index) in knowledgeSourceList" :key="index" class="knowledge-source-item">
                        <div class="item-number">{{ index + 1 }}</div>
                        <el-icon class="item-icon"><Document /></el-icon>
                        <span class="item-text">{{ item }}</span>
                    </div>
                </div>
            </div>
            <!-- <KnowledgeGraph :data="knowledgeGraphData" v-if="false" /> -->
            <MindMap v-if="showPortrait" :data="portraitData" />
        </template>
    </common-thinkingContentStep>
</template>

<script setup>
import { createCodeXSlot, selfMermaidConfig, processKnowledgeGraph } from './xMarkdownConfig.js';
import { Document } from '@element-plus/icons-vue';
import { exportExcel } from '@/components/chat/dialogue/utils';
import { buildAnnotationGraph } from '@/api/chat/dialogue/knowledgeGraph';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';
import MindMap from './MindMap.vue';
defineOptions({
    name: 'StepMarkdown',
});

const props = defineProps({
    data: {
        type: Object,
        default: () => ({}),
    },
});

const { setRightPanel } = useRightPanelStore();

/**
 * @description 知识图谱加载状态
 */
const knowledgeGraphLoading = ref(false);

/**
 * @description 打开知识图谱
 */
const openKnowledgeGraph = async () => {
    try {
        knowledgeGraphLoading.value = true;
        const res = await buildAnnotationGraph({
            documentId: props.data?.result?.documentId,
            documentName: props.data?.result?.documentName,
            knowledgeBaseId: props.data?.result?.datasetId,
        });
        // 处理知识图谱数据
        const graphData = processKnowledgeGraph(res.data.data);
        const rootNodeId = graphData.nodes?.find(node => node.type === 'document')?.id || 'root';

        // 打开右侧面板显示知识图谱
        setRightPanel('KnowledgeGraph', {
            title: '知识图谱',
            data: graphData,
            rootNodeId: rootNodeId,
        });
    } catch (error) {
        console.error('打开知识图谱失败:', error);
    } finally {
        knowledgeGraphLoading.value = false;
    }
};
const showKnowledgeGraph = computed(() => {
    return props.data?.result?.documentId && props.data?.result?.documentName && props.data?.result?.datasetId;
});
const dataList = computed(() => props.data.result || props.data);
const extraText = computed(() => props.data.result.extraText || null);

const selfCodeXSlot = createCodeXSlot({
    title: props.data.result?.chartTitle || '',
});

/**
 * @description 知识来源列表
 */
const knowledgeSourceList = computed(() => {
    return props.data.result?.knowledgeSource || [];
});

/**
 * @description 导出加载状态
 */
const exportLoading = ref(false);

/**
 * @description 检查是否有表格数据
 */
const showDownLoad = computed(() => {
    return props.data.result?.showDownLoad || false;
});
const showPortrait = computed(() => {
    // 如果明确设置了 showPortrait 为 true，则显示
    if (props.data.result?.showPortrait === true) {
        return true;
    }
    // 如果有 list 数据（即使是空数组），也显示组件（组件内部会处理空状态）
    if (props.data.result?.list !== undefined) {
        return true;
    }
    return false;
});

/**
 * @description 数据画像数据
 */
const portraitData = computed(() => {
    const list = props.data.result?.list;
    if (!list) {
        return [];
    }
    if (Array.isArray(list)) {
        return list;
    }

    return [];
});

/**
 * @description 导出Excel文件
 */
const handleExportExcel = async () => {
    const result = props.data.result || props.data;
    await exportExcel(result, loading => {
        exportLoading.value = loading;
    });
};
</script>

<style scoped lang="scss">
.step-content {
    position: relative;
    .extraText {
        font-size: 14px;
        color: #606266;
        font-weight: 500;
    }
    .markdown-wrapper {
        position: relative;
    }

    .export-excel-btn-wrapper {
        display: flex;
        justify-content: end;
        align-items: center;
    }

    .export-excel-btn {
        border: 1px solid #409eff;
        border-radius: 4px;
        padding: 5px 10px;
        background: #fff;
        color: #409eff;
        font-size: 14px;
        cursor: pointer;
        display: flex;
        justify-content: end;
        align-items: center;
        &:hover:not(:disabled) {
            background: #ecf5ff;
            border-color: #66b1ff;
        }

        &:active:not(:disabled) {
            background: #d9ecff;
        }

        &:disabled {
            opacity: 0.6;
            cursor: not-allowed;
        }

        .export-icon {
            font-size: 16px;
        }
    }

    .knowledge-graph-btn {
        border-color: #67c23a;
        color: #67c23a;
        &:hover:not(:disabled) {
            background: #f0f9ff;
            border-color: #85ce61;
        }

        &:active:not(:disabled) {
            background: #e1f3d8;
        }
    }
}
.knowledge-source {
    margin-top: 16px;
    padding-top: 16px;
    border-top: 1px solid #e4e7ed;

    .knowledge-source-title {
        font-size: 14px;
        color: #909399;
        margin-bottom: 12px;
        font-weight: 500;
    }

    .knowledge-source-list {
        display: flex;
        flex-direction: column;
        gap: 8px;

        .knowledge-source-item {
            display: flex;
            align-items: center;
            padding: 8px 12px;
            border: 1px solid #e4e7ed;
            border-radius: 4px;
            background: #fff;
            transition: all 0.3s;
            cursor: grab;
            &:hover {
                border-color: #c0c4cc;
            }

            .item-number {
                width: 24px;
                height: 24px;
                display: flex;
                align-items: center;
                justify-content: center;
                background: #f5f7fa;
                border-radius: 4px;
                color: #606266;
                font-size: 12px;
                font-weight: 500;
                margin-right: 12px;
                flex-shrink: 0;
            }

            .item-icon {
                font-size: 18px;
                color: #409eff;
                margin-right: 8px;
                flex-shrink: 0;
            }

            .item-text {
                font-size: 14px;
                color: #606266;
                flex: 1;
                word-break: break-all;
            }
        }
    }
}
</style>
