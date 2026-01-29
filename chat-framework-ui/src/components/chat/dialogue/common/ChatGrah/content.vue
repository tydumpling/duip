<template>
    <div class="graph-container">
        <div ref="chartRef" class="graph-chart"></div>
    </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick, watch } from 'vue';
import * as echarts from 'echarts';

defineOptions({ name: 'GraphChart' });

// 可配置的 props
const props = defineProps({
    // 中心节点数据
    centerNode: {
        type: Object,
        default: () => ({
            id: 'table',
            name: '默认中心节点',
            size: 40,
            color: '#8B4513',
        }),
    },
    // 子节点数据
    childNodes: {
        type: Array,
        default: () => [],
    },
    // 边的标签文本
    edgeLabelText: {
        type: String,
        default: 'HAS COLUMN',
    },
    // 图表高度
    chartHeight: {
        type: [Number, String],
        default: 600,
    },
    // 子节点半径比例（相对于容器）
    radiusRatio: {
        type: Number,
        default: 0.35,
        validator: value => value > 0 && value < 1,
    },
});

// 响应式引用
const chartRef = ref(null);
let chartInstance = null;

// 监听 props 变化，自动更新图表
watch(
    [() => props.centerNode, () => props.childNodes, () => props.edgeLabelText],
    () => {
        if (chartInstance) {
            const option = getChartOption();
            chartInstance.setOption(option);
        }
    },
    { deep: true }
);

/**
 * 初始化图表
 */
const initChart = () => {
    if (!chartRef.value) return;

    // 销毁已有实例
    if (chartInstance) {
        chartInstance.dispose();
    }

    chartInstance = echarts.init(chartRef.value);
    const option = getChartOption();
    chartInstance.setOption(option);

    // 监听窗口大小变化
    window.addEventListener('resize', handleResize);
};

/**
 * 计算子节点对称分布位置
 */
const calculateNodePositions = (nodeCount, centerX, centerY, radius) => {
    const positions = [];
    if (nodeCount === 0) return positions;

    // 超过4个节点时均匀分布在圆周上
    if (nodeCount > 4) {
        const step = (2 * Math.PI) / nodeCount;
        for (let i = 0; i < nodeCount; i++) {
            positions.push({
                x: centerX + radius * Math.sin(step * i),
                y: centerY - radius * Math.cos(step * i),
            });
        }
    } else {
        // 4个及以下节点时分布在上下左右四个方向
        const angles = [0, Math.PI / 2, Math.PI, (3 * Math.PI) / 2];
        for (let i = 0; i < nodeCount; i++) {
            positions.push({
                x: centerX + radius * Math.sin(angles[i]),
                y: centerY - radius * Math.cos(angles[i]),
            });
        }
    }

    return positions;
};

/**
 * 获取图表配置项
 */
const getChartOption = () => {
    // 基础配置
    const nodeSize = 60;
    const badgeSize = 20;
    const centerNodeSize = props.centerNode.size || 60;

    // 容器尺寸计算
    const chartWidth = chartRef.value ? chartRef.value.clientWidth : 800;
    const chartHeight = parseInt(props.chartHeight) || 600;
    const centerX = chartWidth / 2;
    const centerY = chartHeight / 2;
    const radius = Math.min(chartWidth, chartHeight) * props.radiusRatio;

    // 计算子节点位置
    const nodePositions = calculateNodePositions(props.childNodes.length, centerX, centerY, radius);

    // 构建节点数据
    const nodes = [
        // 中心节点
        {
            id: props.centerNode.id,
            name: props.centerNode.name,
            symbolSize: centerNodeSize,
            x: centerX,
            y: centerY,
            itemStyle: {
                color: props.centerNode.color || '#8B4513',
            },
            label: {
                show: true,
                color: '#000',
                fontSize: 10,
                formatter: '{centerText|{b}}',
                rich: {
                    centerText: {
                        align: 'center',
                        verticalAlign: 'middle',
                        width: centerNodeSize,
                        height: centerNodeSize,
                        overflow: 'truncate',
                        ellipsis: '...',
                        lineHeight: 20,
                    },
                },
            },
        },
        // 子节点
        ...props.childNodes.map((item, index) => ({
            id: item.id,
            name: item.name,
            symbolSize: nodeSize,
            x: nodePositions[index].x,
            y: nodePositions[index].y,
            itemStyle: {
                color: item.color || '#008000',
            },
            label: {
                show: true,
                formatter:
                    item.annotationCount > 0
                        ? `{text|${item.name}}{badge|${item.annotationCount}}`
                        : `{text|${item.name}}`,
                rich: {
                    text: {
                        color: '#000',
                        fontSize: 12,
                        fontWeight: 'bold',
                        width: nodeSize - 10,
                        overflow: 'truncate',
                        ellipsis: '...',
                        align: 'center',
                        verticalAlign: 'middle',
                    },
                    badge: {
                        backgroundColor: '#4285F4',
                        color: '#fff',
                        fontSize: 12,
                        width: badgeSize,
                        height: badgeSize,
                        borderRadius: badgeSize / 2,
                        align: 'center',
                        verticalAlign: 'middle',
                        position: 'absolute',
                        right: -5,
                        top: -5,
                    },
                },
            },
            // 关键修复：显式添加 annotations 字段
            annotations: item.annotations || [],
        })),
    ];

    // 构建边数据
    const links = props.childNodes.map(item => ({
        source: props.centerNode.id,
        target: item.id,
        label: {
            show: true,
            formatter: props.edgeLabelText,
            fontSize: 12,
            color: '#666',
            backgroundColor: 'rgba(255,255,255,0.8)',
            padding: [2, 5],
            borderRadius: 3,
        },
    }));

    return {
        backgroundColor: '#ffffff',
        tooltip: {
            trigger: 'item',
            triggerOn: 'mousemove',
            enterable: true,
            padding: 10, // 增加内边距
            borderWidth: 1,
            borderColor: '#e0e0e0',
            backgroundColor: 'rgba(255, 255, 255, 0.95)', // 添加背景色
            borderRadius: 8,
            // 添加文本样式配置，允许自动换行
            textStyle: {
                whiteSpace: 'normal',
                lineHeight: 1.6,
            },
            formatter: function (params) {
                // 保持原有的 formatter 逻辑不变
                if (params.dataType === 'node' && params.data.id !== props.centerNode.id) {
                    const { annotations } = params.data;
                    const nodeName = params.data.name;

                    let html = `<div class="custom-tooltip"><div class="tooltip-header">${nodeName}</div>`;
                    if (annotations && annotations.length > 0) {
                        annotations.forEach((anno, idx) => {
                            if (idx > 0) html += '<div class="tooltip-divider"></div>';
                            html += `
                <div class="annotation-item">
                  <div class="anno-label">标注${idx + 1}: ${anno.annotationContent}</div>
                  <div class="anno-segment">文档ID: ${anno.documentId}</div>
                </div>
              `;
                        });
                    } else {
                        html += '<div class="no-annotations">无关联标注信息</div>';
                    }

                    html += '</div>';
                    return html;
                }
                return '';
            },
            position: (point, params, dom, rect, size) => {
                // 保持原有的位置计算逻辑不变
                const x = point[0],
                    y = point[1];
                const posX = x + size.contentSize[0] > size.viewSize[0] ? x - size.contentSize[0] - 10 : x + 10;
                const posY = y + size.contentSize[1] > size.viewSize[1] ? y - size.contentSize[1] - 10 : y + 10;
                return [posX, posY];
            },
        },
        toolbox: {
            show: true,
            feature: {
                zoom: { show: true, title: { zoom: '区域缩放', back: '缩放还原' } },
                restore: {
                    show: true,
                    title: '重置',
                    // 自定义重置逻辑：先恢复默认状态，再重新计算布局
                    onclick: () => {
                        if (chartInstance) {
                            // 1. 恢复图表默认状态（缩放、平移）
                            chartInstance.dispatchAction({ type: 'restore' });
                            // 2. 强制重新计算节点位置并更新图表
                            const option = getChartOption();
                            chartInstance.setOption(option);
                        }
                    },
                },
                saveAsImage: { show: true, title: '保存为图片' },
            },
            right: 20,
            top: 20,
        },
        series: [
            {
                type: 'graph',
                layout: 'none',
                roam: true,
                focusNodeAdjacency: true,
                edgeSymbol: ['none', 'arrow'],
                edgeSymbolSize: [0, 10],
                lineStyle: {
                    color: '#999',
                    width: 1.5,
                    opacity: 0.8,
                    curveness: 0,
                },
                label: {
                    show: true,
                    position: 'inside',
                    align: 'center',
                    verticalAlign: 'middle',
                },
                data: nodes,
                links: links,
                emphasis: {
                    focus: 'adjacency',
                    lineStyle: { width: 3 },
                },
            },
        ],
    };
};

/**
 * 处理窗口大小变化
 */
const handleResize = () => {
    if (chartInstance) {
        // 先调整图表尺寸
        chartInstance.resize();
        // 再重新计算节点位置（基于新尺寸）并更新
        const option = getChartOption();
        chartInstance.setOption(option);
    }
};

// 组件挂载时初始化
onMounted(() => {
    nextTick(initChart);
});

// 组件卸载时清理
onBeforeUnmount(() => {
    if (chartInstance) {
        chartInstance.dispose();
        chartInstance = null;
    }
    window.removeEventListener('resize', handleResize);
});

// 暴露公共方法
defineExpose({
    getChartInstance: () => chartInstance,
    resize: handleResize,
    refresh: initChart, // 手动刷新图表
});
</script>

<style scoped lang="scss">
.graph-container {
    position: relative;
    width: 100%;
    height: 100%;
}

.graph-chart {
    width: 100%;
    height: v-bind(chartHeight);
    min-height: 300px;
    background-color: #ffffff;
}

// 自定义tooltip样式
:deep(.custom-tooltip) {
    max-width: 300px; /* 使用最大宽度而不是固定宽度 */
    width: auto; /* 宽度自动适应内容 */
    overflow: visible;
}

:deep(.tooltip-header) {
    background-color: #e6f4ff;
    color: #333;
    font-size: 14px;
    font-weight: bold;
    padding: 15px 15px;
    border-radius: 6px;
    border-bottom: 1px solid #e0e0e0;
}

:deep(.annotation-item) {
    padding: 12px 15px;
}

// 关键修改：让标注文本和文档ID都能自动换行
:deep(.anno-label),
:deep(.anno-segment) {
    font-size: 14px;
    color: #333;
    margin-bottom: 8px;
    white-space: normal; /* 允许自动换行 */
    line-height: 1.6;
    word-break: break-all; /* 强制换行，即使是在单词中间 */
}

// 为文档ID设置不同的样式
:deep(.anno-segment) {
    font-size: 13px;
    color: #666;
}

:deep(.tooltip-divider) {
    height: 1px;
    background-color: #f0f0f0;
    margin: 0 15px;
}

:deep(.no-annotations) {
    font-size: 14px;
    color: #999;
    padding: 15px;
    text-align: center;
}
</style>
