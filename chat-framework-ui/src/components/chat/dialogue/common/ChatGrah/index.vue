<template>
    <div class="graph-page-container">
        <h1>文档关联图谱</h1>
        <!-- 引入我们封装好的图表组件 -->
        <GraphChart
            v-if="chartDataReady"
            :center-node="processedCenterNode"
            :child-nodes="processedChildNodes"
            edge-label-text="关联"
            :chartHeight="800"
        />
        <div v-else class="loading">正在加载数据...</div>
    </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import GraphChart from './content.vue'; // 确保路径正确

// 响应式状态
const rawData = ref(null);
const chartDataReady = ref(false);
const processedCenterNode = ref({});
const processedChildNodes = ref([]);

// 模拟API调用
const fetchGraphData = () => {
    // 这里使用你提供的静态数据作为示例
    // 在真实环境中，你应该使用 axios 或 fetch 来调用后端接口
    const mockApiData = {
        nodes: [
            {
                id: 'e92b0e60-d168-4413-a7aa-150b77dbe42d',
                name: '重点指标-经济调节.txt',
                value: 'e92b0e60-d168-4413-a7aa-150b77dbe42d',
                similarityCount: null,
                type: 'document',
                similarity: null,
            },
            {
                id: 'acdc7b5c-dd25-42e4-ac59-bf738af99698',
                name: '深圳市宝安区工业技改类固定资产投资',
                value: 'acdc7b5c-dd25-42e4-ac59-bf738af99698',
                similarityCount: 2,
                type: 'segment',
                similarity: [
                    {
                        id: '1992135825441771521',
                        annotationContent: '深圳市福田迁入至深圳市宝安区航城街道的教育企业数量',
                        documentId: '44c63714-9d4b-4e9f-a9c8-5707866589ed',
                    },
                    {
                        id: '1992135950314590210',
                        annotationContent:
                            '深圳市宝安区福海街道重点企业中半导体与集成电路,工业母机,激光与增材制造的企业数量',
                        documentId: '44c63714-9d4b-4e9f-a9c8-5707866589ed',
                    },
                ],
            },
            {
                id: '52e8cc63-0e1d-4a2e-ba1f-466624ec2779',
                name: '深圳市宝安区固定资产投资的全年目标增速',
                value: '52e8cc63-0e1d-4a2e-ba1f-466624ec2779',
                similarityCount: 2,
                type: 'segment',
                similarity: [
                    {
                        id: '1992135825441771521',
                        annotationContent: 'asdasd数量',
                        documentId: '44c63714-9d4b-4e9f-a9c8-5707866589ed',
                    },
                    {
                        id: '1992135950314590210',
                        annotationContent:
                            '深圳市宝安区福海街道重点企业中半导体与集成电路,工业母机,激光与增材制造的企业数量',
                        documentId: '44c63714-9d4b-4e9f-a9c8-5707866589ed',
                    },
                ],
            },
        ],
        links: [
            {
                source: 'e92b0e60-d168-4413-a7aa-150b77dbe42d',
                target: 'acdc7b5c-dd25-42e4-ac59-bf738af99698',
            },
            {
                source: 'e92b0e60-d168-4413-a7aa-150b77dbe42d',
                target: '52e8cc63-0e1d-4a2e-ba1f-466624ec2779',
            },
        ],
    };

    // 模拟网络延迟
    setTimeout(() => {
        rawData.value = mockApiData;
        processData(); // 数据获取后进行处理
    }, 1000);
};

// 处理原始API数据为图表所需格式
const processData = () => {
    if (!rawData.value) return;

    const { nodes, links } = rawData.value;

    // 1. 找出中心节点 (type: "document")
    const centerNodeFromApi = nodes.find(node => node.type === 'document');
    if (centerNodeFromApi) {
        processedCenterNode.value = {
            id: centerNodeFromApi.id,
            name: centerNodeFromApi.name,
            size: 100, // 可以自定义中心节点大小
            color: '#8B4513',
        };
    }

    // 2. 处理子节点 (type: "segment")
    // 我们需要确保只处理与中心节点有链接的子节点
    const childNodeIds = links.filter(link => link.source === processedCenterNode.value.id).map(link => link.target);
    // 在 MyGraphPage.vue 的 processData 函数中
    processedChildNodes.value = nodes
        .filter(node => node.type === 'segment' && childNodeIds.includes(node.id))
        .map(node => ({
            id: node.id,
            name: node.name,
            annotationCount: node.similarityCount || 0,
            // 关键修复：确保 annotations 正确赋值
            annotations: node.similarity || [],
            color: '#008000',
        }));

    // 标记数据已处理完毕，可以渲染图表
    chartDataReady.value = true;
};

// 组件挂载时获取数据
onMounted(() => {
    fetchGraphData();
});
</script>

<style scoped>
.graph-page-container {
    width: 100%;
    padding: 20px;
    box-sizing: border-box;
}

h1 {
    text-align: center;
    color: #333;
}

.loading {
    text-align: center;
    font-size: 1.2em;
    padding: 100px;
    color: #666;
}
</style>
