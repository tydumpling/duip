<template>
    <div class="knowledge-graph-container">
        <!-- 暂无图谱空状态 -->
        <div v-if="!hasData" class="empty-state">
            <div class="empty-icon">📊</div>
            <div class="empty-text">暂无图谱</div>
        </div>

        <!-- 图谱容器 -->
        <div v-else ref="containerRef" style="width: 100%; height: 100%"></div>

        <!-- 节点文本 Tooltip -->
        <div v-if="showNodeTooltip && nodeTooltipContent" class="node-tooltip" :style="nodeTooltipStyle">
            {{ nodeTooltipContent }}
        </div>

        <!-- 节点右侧的标注详情面板 -->
        <div v-if="showInfoBox && selectedNodeId" class="info-box" :style="infoBoxStyle">
            <div class="info-box-header">{{ currentInfoBoxTitle }}</div>
            <div class="info-box-content">
                <div v-if="selectedNodeInfo && selectedNodeInfo.length > 0">
                    <div v-for="(info, index) in selectedNodeInfo" :key="index" class="info-item">
                        <div class="info-line">
                            <span class="info-label">标注{{ index + 1 }}:</span>
                            <el-tooltip :content="info.content || ''" placement="top" :disabled="!info.content">
                                <span class="info-value text-ellipsis">{{ info.content }}</span>
                            </el-tooltip>
                        </div>
                        <div class="info-line">
                            <span class="info-label">关联分段:</span>
                            <el-tooltip
                                :content="info.relatedSegment || ''"
                                placement="top"
                                :disabled="!info.relatedSegment"
                            >
                                <span class="info-value text-ellipsis">{{ info.relatedSegment }}</span>
                            </el-tooltip>
                        </div>
                        <div class="info-line">
                            <span class="info-label">关联文档:</span>
                            <el-tooltip
                                :content="info.relatedDocument || ''"
                                placement="top"
                                :disabled="!info.relatedDocument"
                            >
                                <span class="info-value text-ellipsis">{{ info.relatedDocument }}</span>
                            </el-tooltip>
                        </div>
                        <el-divider v-if="index < selectedNodeInfo.length - 1" style="margin: 8px 0" />
                    </div>
                </div>
                <div v-else class="info-empty">暂无标注信息</div>
            </div>
        </div>
    </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, computed, nextTick, watch } from 'vue';
import { Circle as CircleGeometry, Text as TextGeometry } from '@antv/g';
import { Circle, ExtensionCategory, Graph, register, NodeEvent, CanvasEvent } from '@antv/g6';
import { ElMessage } from 'element-plus';

defineOptions({
    name: 'KnowledgeGraph',
});

// 1. 定义 props
const props = defineProps({
    // 图谱数据：包含 nodes 和 edges/links（必传）
    data: {
        type: Object,
        required: true,
        validator: value => {},
    },
    // 节点大小（可选，默认 100）
    nodeSize: {
        type: Number,
        default: 100,
    },
    // 子节点围绕根节点的分布半径（可选，默认根据容器自适应）
    childNodeRadius: {
        type: Number,
        default: null,
    },
    // 信息框标题（可选，默认"关联标注及信息"）
    infoBoxTitle: {
        type: String,
        default: '关联标注及信息',
    },
});

// 2. 自定义节点：保持原有样式逻辑，适配 props 传入的根节点 ID
class ActivityChart extends Circle {
    // 渲染节点的通用方法
    renderNode() {
        const nodeId = this.id;
        const radius = this.shapeMap.key.style.r;
        // 从全局 graph 实例获取根节点 ID
        const currentRootId = globalGraphInstance ? globalGraphInstance._rootNodeId || null : null;
        const isRootNode = currentRootId ? nodeId === currentRootId : false;

        // 获取节点数据
        let nodeData = nodeDataMap.value?.get(nodeId);
        if (!nodeData && globalGraphInstance) {
            try {
                const graphNodeData = globalGraphInstance.getNodeData?.(nodeId);
                if (graphNodeData) {
                    nodeDataMap.value?.set(nodeId, { ...graphNodeData });
                    nodeData = graphNodeData;
                }
            } catch (e) {
                console.warn('从 graph 实例获取节点数据失败:', e);
            }
        }

        // 获取节点样式配置
        const originalNodeText = nodeData?.label || nodeData?.text || (isRootNode ? '表名' : '标注');
        // 根节点：浅蓝色/青色；子节点：浅紫色
        const defaultColors = isRootNode ? { bg: '#a9efff', stroke: '#69d1e8' } : { bg: '#bebdff', stroke: '#9370DB' };

        const backgroundColor =
            nodeData?.color || nodeData?.backgroundColor || nodeData?.style?.fill || defaultColors.bg;
        const strokeColor =
            nodeData?.strokeColor || nodeData?.stroke || nodeData?.style?.stroke || defaultColors.stroke;
        const textColor = nodeData?.textColor || nodeData?.style?.textFill || '#000';
        const fontSize = nodeData?.fontSize || nodeData?.style?.fontSize || 14;

        // 计算文本截断：根据节点半径计算最大可显示字符数
        // 可用宽度约为直径的 80%（留边距），中文字符宽度约为 fontSize，英文字符约为 fontSize * 0.6
        const maxWidth = radius * 2 * 0.8;
        const avgCharWidth = fontSize * 0.9; // 中英文字符平均宽度
        const maxChars = Math.floor(maxWidth / avgCharWidth);

        // 截断文本并添加省略号
        let nodeText = originalNodeText;
        if (originalNodeText.length > maxChars) {
            nodeText = originalNodeText.substring(0, Math.max(1, maxChars - 1)) + '...';
        }

        // 节点主圆形
        this.upsert(
            'chart-container',
            CircleGeometry,
            {
                r: radius,
                fill: backgroundColor,
                stroke: strokeColor,
                lineWidth: nodeData?.style?.lineWidth || 1,
            },
            this.shapeMap.key
        );

        // 节点文本：支持自定义，限制文本宽度在圆形内部
        this.upsert(
            'label-text',
            TextGeometry,
            {
                text: nodeText,
                fill: textColor,
                fontSize: fontSize,
                textAlign: 'center',
                textBaseline: 'middle',
                x: 0,
                y: 0,
                // 限制文本宽度，确保在圆形内部
                wordWrapWidth: maxWidth,
                wordWrap: false, // 使用单行显示，超出部分已被截断
            },
            this.shapeMap.key
        );

        // 保存原始文本到节点数据，用于 tooltip 显示
        if (nodeDataMap.value && nodeDataMap.value.has(nodeId)) {
            const savedNodeData = nodeDataMap.value.get(nodeId);
            savedNodeData._originalText = originalNodeText;
            savedNodeData._displayText = nodeText;
            // 如果文本被截断，标记需要显示 tooltip
            savedNodeData._textTruncated = originalNodeText !== nodeText;
        }

        // 子节点右上角标注数量徽章（根节点无徽章）
        if (!isRootNode) {
            // 从节点数据中获取 detailinfo 字段
            const detailinfo = nodeData?.detailinfo || [];
            const annotationCount = detailinfo.length || 0;

            // 如果节点数据中指定了 badgeCount，使用指定值
            const badgeCount = nodeData?.badgeCount !== undefined ? nodeData.badgeCount : annotationCount;

            // 支持通过 showBadge 控制是否显示徽章，默认为 true（有标注时显示）
            const showBadge = nodeData?.showBadge !== false && badgeCount > 0;

            if (showBadge) {
                const badgeRadius = nodeData?.badgeRadius || radius * 0.3;
                const badgeX = nodeData?.badgeX !== undefined ? nodeData.badgeX : radius * 0.7;
                const badgeY = nodeData?.badgeY !== undefined ? nodeData.badgeY : -radius * 0.7;

                // 徽章颜色：支持自定义（蓝色圆圈）
                const badgeColor = nodeData?.badgeColor || nodeData?.style?.badgeFill || '#36b6d5';
                const badgeTextColor = nodeData?.badgeTextColor || nodeData?.style?.badgeTextFill || '#FFFFFF';
                const badgeFontSize = nodeData?.badgeFontSize || nodeData?.style?.badgeFontSize || 10;

                // 徽章圆形
                this.upsert(
                    'badge-circle',
                    CircleGeometry,
                    {
                        r: badgeRadius,
                        fill: badgeColor,
                        stroke: badgeColor,
                        lineWidth: nodeData?.style?.badgeLineWidth || 1,
                        cx: badgeX,
                        cy: badgeY,
                    },
                    this.shapeMap.key
                );

                // 徽章数字
                this.upsert(
                    'badge-text',
                    TextGeometry,
                    {
                        text: String(badgeCount),
                        fill: badgeTextColor,
                        fontSize: badgeFontSize,
                        textAlign: 'center',
                        textBaseline: 'middle',
                        x: badgeX,
                        y: badgeY,
                    },
                    this.shapeMap.key
                );
            } else {
                // 如果不显示徽章，移除徽章元素（如果存在）
                if (this.shapeMap['badge-circle']) {
                    this.removeChild('badge-circle');
                }
                if (this.shapeMap['badge-text']) {
                    this.removeChild('badge-text');
                }
            }
        }
    }

    onCreate() {
        this.renderNode();
    }

    onUpdate() {
        // 节点更新时（如拖拽后），重新渲染节点，但使用 upsert 避免重复创建
        this.renderNode();
    }
}

// 注册自定义节点
register(ExtensionCategory.NODE, 'activity-chart', ActivityChart);

// 3. 通用辅助函数

/**
 * @description 合并节点数据，保留所有必要属性
 */
const mergeNodeData = node => ({
    ...node,
    detailinfo: node.detailinfo || [],
    infoBoxTitle: node.infoBoxTitle,
    label: node.label,
    text: node.text,
    style: node.style || {},
});

/**
 * @description 计算节点分布半径
 */
const calculateRadius = (childNodeCount, nodeSize, containerWidth, containerHeight, customRadius) => {
    if (customRadius) return customRadius;
    if (childNodeCount === 0) return 0;

    const minSpacing = nodeSize * 1.5;
    const requiredCircumference = childNodeCount * minSpacing;
    const calculatedRadius = requiredCircumference / (2 * Math.PI);
    const maxRadius = Math.min(containerWidth, containerHeight) * 0.4;
    let radius = Math.max(calculatedRadius, Math.min(containerWidth, containerHeight) * 0.25);

    if (childNodeCount > 8) {
        radius = Math.min(radius * 1.2, maxRadius);
    }
    return radius;
};

// 4. 响应式变量
const containerRef = ref(null);
let graph = null;
const showInfoBox = ref(false);
const selectedNodeId = ref(null);
const infoBoxStyle = ref({});
const nodeDataMap = ref(new Map()); // 存储节点完整数据（含标注）

// 节点文本 Tooltip 相关
const showNodeTooltip = ref(false);
const nodeTooltipContent = ref('');
const nodeTooltipStyle = ref({});

// 全局 graph 引用，用于在 ActivityChart 中访问节点数据
let globalGraphInstance = null;

// 5. 计算属性
const selectedNodeInfo = computed(() => {
    if (!selectedNodeId.value) return [];
    return nodeDataMap.value.get(selectedNodeId.value)?.detailinfo || [];
});

const currentInfoBoxTitle = computed(() => {
    if (!selectedNodeId.value) return '';
    return nodeDataMap.value.get(selectedNodeId.value)?.infoBoxTitle || props.infoBoxTitle;
});

// 计算根节点 ID：自动识别 type 为 'document' 的节点，如果没有则使用第一个节点
const rootNodeId = computed(() => {
    if (!props.data?.nodes || !Array.isArray(props.data.nodes) || props.data.nodes.length === 0) {
        return null;
    }
    // 优先查找 type 为 'document' 的节点
    const documentNode = props.data.nodes.find(node => node.type === 'document');
    if (documentNode) {
        return documentNode.id;
    }
    // 如果没有 document 类型的节点，使用第一个节点作为根节点
    return props.data.nodes[0]?.id || null;
});

const hasData = computed(() => {
    if (!props.data) return false;
    const nodes = props.data.nodes || [];
    if (!Array.isArray(nodes) || nodes.length === 0) return false;

    const currentRootId = rootNodeId.value;
    const hasChildNodes = currentRootId ? nodes.some(node => node.id !== currentRootId) : nodes.length > 0;
    const edges = props.data.edges || props.data.links || [];
    const hasEdges = Array.isArray(edges) && edges.length > 0;

    return hasChildNodes || hasEdges;
});

// 6. 初始化图谱
const initGraph = () => {
    if (!containerRef.value || !props.data) return;

    // 容器尺寸
    const containerWidth = containerRef.value.offsetWidth || 800;
    const containerHeight = containerRef.value.offsetHeight || 600;
    const centerX = containerWidth / 2;
    const centerY = containerHeight / 2;

    // 分离根节点和子节点
    const currentRootId = rootNodeId.value;
    if (!currentRootId) {
        console.warn('未找到根节点，无法初始化图谱');
        return;
    }
    const rootNode = props.data.nodes.find(n => n.id === currentRootId);
    const childNodes = props.data.nodes.filter(n => n.id !== currentRootId);

    // 计算子节点分布半径
    const radius = calculateRadius(
        childNodes.length,
        props.nodeSize,
        containerWidth,
        containerHeight,
        props.childNodeRadius
    );

    // 处理子节点，计算它们的坐标
    const processedChildNodes = childNodes.map((node, index) => {
        const fullNodeData = mergeNodeData(node);

        // 如果没有坐标，自动计算环绕位置
        if (!node.style?.x || !node.style?.y) {
            const angle = (index * 2 * Math.PI) / childNodes.length - Math.PI / 2;
            const childNode = {
                ...fullNodeData,
                style: {
                    ...fullNodeData.style,
                    x: centerX + radius * Math.cos(angle),
                    y: centerY + radius * Math.sin(angle),
                    size: props.nodeSize,
                },
            };
            nodeDataMap.value.set(node.id, childNode);
            return childNode;
        }

        // 已传坐标：直接使用
        const childNode = {
            ...fullNodeData,
            style: { ...fullNodeData.style, size: props.nodeSize },
        };
        nodeDataMap.value.set(node.id, childNode);
        return childNode;
    });

    // 处理根节点：始终放在容器中心
    let processedRootNode = null;
    if (rootNode) {
        const fullNodeData = mergeNodeData(rootNode);
        const rootX = rootNode.style?.x ?? centerX;
        const rootY = rootNode.style?.y ?? centerY;

        processedRootNode = {
            ...fullNodeData,
            style: {
                ...fullNodeData.style,
                x: rootX,
                y: rootY,
                size: props.nodeSize,
            },
        };
        nodeDataMap.value.set(rootNode.id, processedRootNode);
    }

    // 合并根节点和子节点，保持原有顺序
    const nodes = props.data.nodes
        .map(node => {
            if (node.id === currentRootId) return processedRootNode;
            return processedChildNodes.find(n => n.id === node.id);
        })
        .filter(Boolean);

    // 处理边数据：补充默认样式（支持 edges 和 links）
    const edgesData = props.data.edges || props.data.links || [];
    const edges = edgesData.map(edge => ({
        ...edge,
        style: {
            labelText: edge.label || '',
            labelFill: '#666',
            labelFontSize: 12,
            labelBackground: true,
            labelBackgroundFill: '#fff',
            labelBackgroundOpacity: 0.8,
            stroke: '#999',
            lineWidth: 2,
            ...edge.style,
        },
    }));

    // 创建 G6 图谱实例
    graph = new Graph({
        container: containerRef.value,
        autoFit: 'view',
        data: { nodes, edges },
        node: {
            type: 'activity-chart', // 使用自定义节点
            style: {
                fillOpacity: 0, // 保持原有透明设置
                // 根节点/子节点边框区分（根节点：钢蓝色，子节点：中紫色）
                stroke: d => (d.id === currentRootId ? '#69d1e8' : '#9370DB'),
                lineWidth: d => (d.id === currentRootId ? 1 : 2),
            },
            animation: { enter: false },
        },
        edge: { style: d => d.style }, // 边样式从数据中获取
        layout: { type: 'preset' }, // 固定位置布局（按计算好的坐标渲染）
        behaviors: ['zoom-canvas', 'drag-canvas', 'drag-element'], // 支持缩放、拖拽画布、拖拽节点
        plugins: [
            {
                type: 'toolbar',
                position: 'top-right',
                onClick: value => {
                    if (value === 'zoom-in') {
                        // 使用 zoom 方法进行相对缩放，放大 1.2 倍
                        const currentZoom = graph.getZoom();
                        graph.zoomTo(currentZoom * 1.2);
                    } else if (value === 'zoom-out') {
                        // 使用 zoom 方法进行相对缩放，缩小到 0.8 倍
                        const currentZoom = graph.getZoom();
                        graph.zoomTo(currentZoom * 0.8);
                    } else if (value === 'auto-fit') {
                        graph.fitView({ padding: 50, animation: false });
                    }
                },
                getItems: () => [
                    { id: 'zoom-in', value: 'zoom-in' },
                    { id: 'zoom-out', value: 'zoom-out' },
                    { id: 'auto-fit', value: 'auto-fit' },
                ],
            },
        ],
    });

    // 保存全局 graph 引用，供 ActivityChart 使用
    globalGraphInstance = graph;
    // 将根节点 ID 保存到 graph 实例，供 ActivityChart 使用
    if (graph) {
        graph._rootNodeId = currentRootId;
    }

    /**
     * @description 更新信息框位置（节点右侧）
     */
    const updateInfoBoxPosition = nodeId => {
        nextTick(() => {
            if (!graph || !nodeId) return;
            try {
                const canvasPosition = graph.getElementPosition(nodeId);
                const rect = containerRef.value.getBoundingClientRect();
                const viewportPoint = graph.getViewportByCanvas(canvasPosition);

                infoBoxStyle.value = {
                    left: `${viewportPoint[0] + rect.left + props.nodeSize / 2 + 20}px`,
                    top: `${viewportPoint[1] + rect.top}px`,
                    transform: 'translateY(-50%)',
                };
            } catch (error) {
                console.error('更新信息框位置失败:', error);
            }
        });
    };

    // 节点点击事件：显示信息框（根节点不显示）
    graph.on(NodeEvent.CLICK, evt => {
        if (!evt?.target) return;
        try {
            const nodeId = evt.target.id || evt.target.getModel?.()?.id;
            if (nodeId && nodeId !== currentRootId) {
                selectedNodeId.value = nodeId;
                showInfoBox.value = true;
                updateInfoBoxPosition(nodeId);
            }
        } catch (error) {
            console.error('节点点击事件失败:', error);
        }
    });

    // 画布空白处点击：隐藏信息框
    graph.on(CanvasEvent.CLICK, evt => {
        if (!evt?.target || !evt.target.id) {
            showInfoBox.value = false;
        }
    });

    /**
     * @description 更新节点文本 Tooltip 位置（节点上方）
     */
    const updateNodeTooltipPosition = nodeId => {
        nextTick(() => {
            if (!graph || !nodeId) return;
            try {
                const canvasPosition = graph.getElementPosition(nodeId);
                const rect = containerRef.value.getBoundingClientRect();
                const viewportPoint = graph.getViewportByCanvas(canvasPosition);

                nodeTooltipStyle.value = {
                    left: `${viewportPoint[0] + rect.left}px`,
                    top: `${viewportPoint[1] + rect.top - props.nodeSize / 2 - 10}px`,
                    transform: 'translate(-50%, -100%)',
                };
            } catch (error) {
                console.error('更新节点 Tooltip 位置失败:', error);
            }
        });
    };

    // 获取节点ID的辅助函数
    const getNodeIdFromEvent = evt => {
        if (!evt) return null;
        // 尝试从不同位置获取节点ID
        if (evt.item) {
            const model = evt.item.getModel?.();
            return model?.id;
        }
        if (evt.target) {
            // 如果 target 是节点本身
            if (evt.target.id && nodeDataMap.value.has(evt.target.id)) {
                return evt.target.id;
            }
            // 尝试从 target 获取模型
            const model = evt.target.getModel?.();
            if (model?.id) {
                return model.id;
            }
            // 如果 target 是节点内部的元素，向上查找节点
            let current = evt.target;
            while (current) {
                if (current.id && nodeDataMap.value.has(current.id)) {
                    return current.id;
                }
                current = current.parent;
            }
        }
        return null;
    };

    // 节点鼠标悬停事件：显示文本 Tooltip（仅当文本被截断时）
    graph.on('node:pointerenter', evt => {
        if (!evt) return;
        try {
            const nodeId = getNodeIdFromEvent(evt);
            if (nodeId) {
                const nodeData = nodeDataMap.value.get(nodeId);
                if (nodeData) {
                    const originalText = nodeData._originalText || nodeData.label || nodeData.text || '';
                    const displayText = nodeData._displayText || nodeData.label || nodeData.text || '';
                    // 如果原始文本和显示文本不同，说明文本被截断了
                    if (originalText && originalText !== displayText && originalText.length > displayText.length) {
                        nodeTooltipContent.value = originalText;
                        showNodeTooltip.value = true;
                        updateNodeTooltipPosition(nodeId);
                    }
                }
            }
        } catch (error) {
            console.error('节点悬停事件失败:', error);
        }
    });

    // 节点鼠标离开事件：隐藏文本 Tooltip
    graph.on('node:pointerleave', evt => {
        showNodeTooltip.value = false;
        nodeTooltipContent.value = '';
    });

    /**
     * @description 节点拖拽结束事件：同步节点位置到 nodeDataMap
     */
    graph.on('node:dragend', evt => {
        if (!evt) return;
        try {
            const nodeId = getNodeIdFromEvent(evt);
            if (nodeId && nodeDataMap.value.has(nodeId)) {
                const nodeData = nodeDataMap.value.get(nodeId);
                const position = graph.getElementPosition(nodeId);
                if (position && nodeData.style) {
                    nodeData.style.x = position[0];
                    nodeData.style.y = position[1];
                }
            }
        } catch (error) {
            console.error('节点拖拽结束事件处理失败:', error);
        }
    });

    // 渲染图谱
    graph.render();

    // 渲染后自动调整视图，确保所有节点可见
    nextTick(() => {
        if (graph) {
            try {
                graph.fitView({ padding: 50, animation: false });
            } catch (error) {
                console.warn('自动调整视图失败:', error);
            }
        }
    });
};

// 7. 监听 props 变化：数据更新时重新初始化图谱
watch(
    () => props.data,
    newVal => {
        if (newVal && hasData.value) {
            // 销毁旧图谱，避免内存泄漏
            if (graph) {
                graph.destroy();
                nodeDataMap.value.clear();
                selectedNodeId.value = null;
                showInfoBox.value = false;
            }
            initGraph(); // 重新初始化
        } else if (graph) {
            // 数据为空时，销毁图谱
            graph.destroy();
            graph = null;
            nodeDataMap.value.clear();
            selectedNodeId.value = null;
            showInfoBox.value = false;
        }
    },
    { deep: true } // 深度监听，确保数据内部变化也能触发
);

// 8. 组件挂载时初始化图谱
onMounted(() => {
    if (hasData.value) {
        initGraph();
    }
});

// 9. 组件卸载时销毁图谱
onBeforeUnmount(() => {
    if (graph) {
        graph.destroy();
        graph = null;
    }
});

// 10. 暴露下载方法给父组件
/**
 * @description 下载知识图谱为图片
 */
const downloadGraphImage = async () => {
    if (!graph) {
        ElMessage.warning('图谱尚未加载完成');
        return;
    }
    try {
        // 尝试使用 G6 的 downloadFullImage 方法（如果存在）
        if (typeof graph.downloadFullImage === 'function') {
            await graph.downloadFullImage('知识图谱', 'image/png', {
                backgroundColor: '#fff',
                padding: [20, 20, 20, 20],
            });
            ElMessage.success('下载成功');
            return;
        }

        // 尝试使用 toDataURL 方法（G6 5.x）
        if (typeof graph.toDataURL === 'function') {
            const dataURL = await graph.toDataURL('image/png', {
                backgroundColor: '#fff',
                padding: [20, 20, 20, 20],
            });
            const link = document.createElement('a');
            link.download = `知识图谱_${new Date().getTime()}.png`;
            link.href = dataURL;
            document.body.appendChild(link);
            link.click();
            document.body.removeChild(link);
            ElMessage.success('下载成功');
            return;
        }

        // 如果以上方法都不存在，尝试获取 canvas 元素
        const canvas = graph.getCanvas();
        if (!canvas) {
            ElMessage.error('无法获取画布，下载失败');
            return;
        }

        // G6 5.x 的 canvas 可能是 G Canvas 对象，需要获取原生 canvas
        let nativeCanvas = null;
        if (canvas.getContext) {
            // 如果是原生 canvas
            nativeCanvas = canvas;
        } else if (canvas.document && canvas.document.defaultView) {
            // 如果是 G Canvas，尝试获取内部的 canvas 元素
            const container = containerRef.value;
            const canvasElement = container.querySelector('canvas');
            if (canvasElement) {
                nativeCanvas = canvasElement;
            }
        }

        if (!nativeCanvas) {
            // 最后尝试从容器中查找 canvas 元素
            const container = containerRef.value;
            const canvasElement = container.querySelector('canvas');
            if (canvasElement) {
                nativeCanvas = canvasElement;
            }
        }

        if (!nativeCanvas) {
            ElMessage.error('无法获取画布元素，下载失败');
            return;
        }

        // 将 canvas 转换为图片并下载
        const dataURL = nativeCanvas.toDataURL('image/png');
        const link = document.createElement('a');
        link.download = `知识图谱_${new Date().getTime()}.png`;
        link.href = dataURL;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        ElMessage.success('下载成功');
    } catch (error) {
        console.error('下载图谱失败:', error);
        ElMessage.error('下载失败，请稍后重试');
    }
};

// 使用 defineExpose 暴露方法
defineExpose({
    downloadGraphImage,
});
</script>

<style scoped lang="scss">
.knowledge-graph-container {
    width: 100%;
    height: 100%;
    position: relative;
}

.info-box {
    position: fixed;
    z-index: 1000;
    background-color: #e3f2fd;
    border: 1px solid #90caf9;
    border-radius: 4px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
    min-width: 280px;
    max-width: 400px;
}

.info-box-header {
    padding: 12px 16px;
    background-color: #bbdefb;
    border-bottom: 1px solid #90caf9;
    font-weight: 600;
    font-size: 14px;
    color: #1976d2;
}

.info-box-content {
    padding: 12px 16px;
    max-height: 400px;
    overflow-y: auto;
}

.info-item {
    margin-bottom: 8px;
}

.info-item:last-child {
    margin-bottom: 0;
}

.info-line {
    margin-bottom: 6px;
    font-size: 13px;
    line-height: 1.5;
    display: flex;
    align-items: flex-start;
}

.info-label {
    color: #666;
    font-weight: 500;
    margin-right: 4px;
    flex-shrink: 0;
}

.info-value {
    color: #333;
    flex: 1;
    min-width: 0;
}

.text-ellipsis {
    display: inline-block;
    max-width: 100%;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    vertical-align: top;
}

.info-empty {
    color: #999;
    text-align: center;
    padding: 8px 0;
}

.empty-state {
    width: 100%;
    height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    color: #999;
}

.empty-icon {
    font-size: 48px;
    margin-bottom: 16px;
    opacity: 0.6;
}

.empty-text {
    font-size: 14px;
    color: #999;
}

.node-tooltip {
    position: fixed;
    z-index: 2000;
    background-color: rgba(0, 0, 0, 0.85);
    color: #fff;
    padding: 8px 12px;
    border-radius: 4px;
    font-size: 12px;
    line-height: 1.5;
    max-width: 300px;
    word-wrap: break-word;
    word-break: break-all;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.3);
    pointer-events: none;
    white-space: normal;
}
</style>
