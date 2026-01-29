<template>
    <div ref="containerRef" class="mindmap-wrapper"></div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, nextTick } from 'vue';
import { Graph, treeToGraphData } from '@antv/g6';

defineOptions({
    name: 'MindMap',
});

const props = defineProps({
    /**
     * @description 思维导图数据（树形结构）
     */
    data: {
        type: Object,
        default: () => ({
            id: 'Classification',
            value: {
                title: '分类',
            },
            children: [
                {
                    id: 'Regression',
                    value: {
                        title: '回归',
                    },
                    children: [
                        {
                            id: 'Linear',
                            value: {
                                title: '线性回归',
                            },
                        },
                        {
                            id: 'Logistic',
                            value: {
                                title: '逻辑回归',
                            },
                        },
                    ],
                },
                {
                    id: 'Clustering',
                    value: {
                        title: '聚类',
                    },
                    children: [
                        {
                            id: 'K-means',
                            value: {
                                title: 'K均值',
                            },
                        },
                        {
                            id: 'DBSCAN',
                            value: {
                                title: 'DBSCAN',
                            },
                        },
                    ],
                },
                {
                    id: 'Classification-Algorithms',
                    value: {
                        title: '分类算法',
                    },
                    children: [
                        {
                            id: 'Decision Tree',
                            value: {
                                title: '决策树',
                            },
                        },
                        {
                            id: 'SVM',
                            value: {
                                title: '支持向量机',
                            },
                        },
                        {
                            id: 'Naive Bayes',
                            value: {
                                title: '朴素贝叶斯',
                            },
                        },
                    ],
                },
            ],
        }),
    },
    /**
     * @description 布局配置
     */
    layout: {
        type: Object,
        default: () => ({
            type: 'mindmap',
            direction: 'H',
            getHeight: () => 32,
            getWidth: () => 32,
            getVGap: () => 4,
            getHGap: () => 64,
        }),
    },
    /**
     * @description 节点配置
     */
    node: {
        type: Object,
        default: () => ({
            style: {
                labelText: d => d.value?.title || d.id,
                labelBackground: true,
                ports: [{ placement: 'right' }, { placement: 'left' }],
            },
            animation: {
                enter: false,
            },
        }),
    },
    /**
     * @description 边配置
     */
    edge: {
        type: Object,
        default: () => ({
            type: 'cubic-horizontal',
            animation: {
                enter: false,
            },
        }),
    },
    /**
     * @description 交互行为
     */
    behaviors: {
        type: Array,
        default: () => ['collapse-expand', 'drag-canvas', 'zoom-canvas'],
    },
    /**
     * @description 是否自动适应视图
     */
    autoFit: {
        type: [String, Boolean],
        default: 'view',
    },
    /**
     * @description 容器宽度
     */
    width: {
        type: [String, Number],
        default: '100%',
    },
    /**
     * @description 容器高度
     */
    height: {
        type: [String, Number],
        default: '600px',
    },
});

const containerRef = ref(null);
let graphInstance = null;

/**
 * @description 获取节点所在侧（左/右/中心）
 * @param {Object} graph - G6 图实例
 * @param {Object} datum - 节点数据
 * @returns {string} 'left' | 'right' | 'center'
 */
const getNodeSide = (graph, datum) => {
    const parentData = graph.getParentData(datum.id, 'tree');
    if (!parentData) return 'center';
    return datum.style.x > parentData.style.x ? 'right' : 'left';
};

/**
 * @description 初始化思维导图
 */
const initMindMap = async () => {
    if (!containerRef.value) {
        console.warn('MindMap 容器未找到');
        return;
    }

    try {
        await nextTick();

        // 如果已存在实例，先销毁
        if (graphInstance) {
            graphInstance.destroy();
            graphInstance = null;
        }

        // 将树形数据转换为图数据
        const graphData = treeToGraphData(props.data);

        // 合并配置
        const config = {
            container: containerRef.value,
            autoFit: props.autoFit,
            data: graphData,
            node: {
                ...props.node,
                style: {
                    ...props.node.style,
                    labelPlacement: function (d) {
                        const side = getNodeSide(this, d);
                        return side === 'center' ? 'right' : side;
                    },
                },
            },
            edge: {
                ...props.edge,
            },
            layout: {
                ...props.layout,
            },
            behaviors: props.behaviors,
        };

        // 创建 G6 图实例
        graphInstance = new Graph(config);

        // 渲染
        graphInstance.render();
    } catch (error) {
        console.error('思维导图初始化失败:', error);
    }
};

// 监听数据变化
watch(
    () => props.data,
    () => {
        if (graphInstance && props.data) {
            const graphData = treeToGraphData(props.data);
            graphInstance.read(graphData);
        }
    },
    { deep: true }
);

onMounted(() => {
    initMindMap();
});

onBeforeUnmount(() => {
    if (graphInstance) {
        graphInstance.destroy();
        graphInstance = null;
    }
});
</script>

<style scoped lang="scss">
.mindmap-wrapper {
    width: 100%;
    height: 100%;
    min-height: 400px;
    position: relative;
    background: #fff;
    border-radius: 8px;
    overflow: hidden;
}
</style>
