<template>
    <!-- 词云容器，必须设置宽高 -->
    <div ref="wordCloudRef" class="word-cloud" style="width: 100%; height: 500px">
        <div v-if="!hasValidData" class="empty-tip">
            <el-empty description="暂无数据画像内容" :image-size="120" />
        </div>
    </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch, nextTick } from 'vue';
import * as echarts from 'echarts';
// 引入词云插件（自动注册）
import 'echarts-wordcloud';

// 定义容器引用
const wordCloudRef = ref(null);
// 存储 ECharts 实例
let chartInstance = null;
const props = defineProps({
    data: {
        type: Array,
        default: () => [],
    },
});

// 检查是否有有效数据
const hasValidData = ref(false);
// 存储上一次的数据，用于比较是否真正变化
let lastDataHash = '';
// 存储已渲染的数据哈希，用于判断是否需要重新渲染
let renderedDataHash = '';

/**
 * @description 生成数据的哈希值，用于比较数据是否真正变化
 * @param {Array} data - 数据数组
 * @returns {String} 数据哈希值
 */
const generateDataHash = data => {
    if (!data || !Array.isArray(data) || data.length === 0) {
        return '';
    }
    // 对数据进行排序并生成字符串，确保相同数据生成相同哈希
    const sortedData = [...data]
        .map(item => {
            const name = item?.name || item?.label || item?.text || '';
            const value = item?.value || item?.count || item?.weight || 0;
            return `${name}:${value}`;
        })
        .sort()
        .join('|');
    return sortedData;
};

/**
 * @description 基于文本内容生成稳定的颜色（相同文本总是相同颜色）
 * @param {String} text - 文本内容
 * @returns {String} RGB颜色字符串
 */
const generateStableColor = text => {
    if (!text) return 'rgb(100, 100, 100)';
    // 使用文本内容的哈希值生成颜色，确保相同文本总是相同颜色
    let hash = 0;
    for (let i = 0; i < text.length; i++) {
        hash = text.charCodeAt(i) + ((hash << 5) - hash);
    }
    // 生成RGB值，确保颜色在合理范围内且有一定对比度
    const r = (((hash & 0xff0000) >> 16) % 200) + 30; // 30-230
    const g = (((hash & 0x00ff00) >> 8) % 200) + 30;
    const b = ((hash & 0x0000ff) % 200) + 30;
    return `rgb(${r}, ${g}, ${b})`;
};

// 数据验证和处理
const validateAndProcessData = data => {
    if (!data || !Array.isArray(data) || data.length === 0) {
        hasValidData.value = false;
        return [];
    }

    // 过滤有效数据：必须有 name 和 value 属性，且 value 为正数
    const validData = data.filter(item => {
        return (
            item &&
            (item.name || item.label || item.text) &&
            (item.value || item.count || item.weight) !== undefined &&
            (item.value || item.count || item.weight) > 0
        );
    });

    // 格式化数据，统一为 { name, value } 格式
    let formattedData = validData.map(item => ({
        name: item.name || item.label || item.text || '',
        value: item.value || item.count || item.weight || 0,
    }));

    // 对数据进行固定排序，确保每次渲染时数据顺序一致
    // 先按 value 降序，再按 name 升序，确保顺序固定
    formattedData.sort((a, b) => {
        if (b.value !== a.value) {
            return b.value - a.value; // 按 value 降序
        }
        return a.name.localeCompare(b.name, 'zh-CN'); // 按 name 升序（中文排序）
    });

    hasValidData.value = formattedData.length > 0;
    return formattedData;
};

// 初始化或更新词云
const initWordCloud = () => {
    // 获取容器 DOM 元素
    const container = wordCloudRef.value;
    if (!container) {
        console.warn('MindMap: 容器未找到');
        return;
    }

    // 验证和处理数据
    const wordCloudData = validateAndProcessData(props.data);

    if (!hasValidData.value) {
        // 如果没有有效数据，销毁已有实例（如果存在）
        if (chartInstance) {
            chartInstance.dispose();
            chartInstance = null;
        }
        renderedDataHash = '';
        return;
    }

    // 生成当前数据的哈希值
    const currentDataHash = generateDataHash(props.data);

    // 如果数据相同且已经渲染过，则不重新渲染（保持原有布局）
    if (currentDataHash === renderedDataHash && chartInstance) {
        return;
    }

    // 如果实例不存在，则初始化
    if (!chartInstance) {
        chartInstance = echarts.init(container);
    }

    // 更新已渲染的数据哈希
    renderedDataHash = currentDataHash;

    // 词云配置项
    const option = {
        // 标题（可选）
        title: {
            text: '',
            left: 'center',
            textStyle: { fontSize: 20, fontWeight: 'bold' },
        },
        // 提示框（可选）
        tooltip: {
            trigger: 'item',
            formatter: '{b}: {c}', // 显示关键词和权重
        },
        // 词云系列配置
        series: [
            {
                type: 'wordCloud', // 类型为词云
                gridSize: 10, // 词之间的间距（减小间距让词更集中，布局更稳定）
                sizeRange: [14, 60], // 词的大小范围（px）
                rotationRange: [-0, 0], // 词的旋转角度范围
                shape: 'rectangle', // 词云形状（circle/rectangle/ellipse 等）

                drawOutOfBound: false, // 是否允许词超出画布
                textStyle: {
                    // 词的颜色基于文本内容生成，确保相同文本总是相同颜色
                    color: function (params) {
                        // ECharts 词云的 color 函数参数是数据项本身
                        const text = params?.name || params?.data?.name || '';
                        return generateStableColor(text);
                    },
                    fontFamily: 'sans-serif',
                    fontWeight: 'bold',
                },
                emphasis: {
                    // 鼠标 hover 样式
                    textStyle: {
                        shadowBlur: 10,
                        shadowColor: '#333',
                    },
                },
                data: wordCloudData, // 词云数据（已排序，确保顺序固定）
            },
        ],
    };

    // 设置配置项并渲染
    chartInstance.setOption(option, true);
};

// 监听数据变化
watch(
    () => props.data,
    newData => {
        // 生成新数据的哈希值
        const newDataHash = generateDataHash(newData);

        // 如果数据内容没有真正变化，则不重新渲染
        if (newDataHash === lastDataHash && chartInstance) {
            return;
        }

        // 更新数据哈希值
        lastDataHash = newDataHash;

        if (chartInstance || wordCloudRef.value) {
            nextTick(() => {
                initWordCloud();
            });
        }
    },
    { deep: true, immediate: false }
);

// 监听窗口大小变化，自适应词云
const resizeHandler = () => {
    if (chartInstance) {
        chartInstance.resize();
    }
};

// 生命周期：组件挂载时初始化
onMounted(() => {
    // 初始化数据哈希值
    lastDataHash = generateDataHash(props.data);
    nextTick(() => {
        initWordCloud();
    });
    window.addEventListener('resize', resizeHandler);
});

// 生命周期：组件卸载时销毁实例
onUnmounted(() => {
    window.removeEventListener('resize', resizeHandler);
    if (chartInstance) {
        chartInstance.dispose(); // 销毁 ECharts 实例，释放资源
        chartInstance = null;
    }
    // 重置数据哈希值
    lastDataHash = '';
    renderedDataHash = '';
});
</script>

<style scoped>
/* 可选：给容器加边框或背景 */
.word-cloud {
    border: 1px solid #eee;
    border-radius: 8px;
    background-color: #f9f9f9;
    position: relative;
}

.empty-tip {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 100%;
    height: 100%;
    min-height: 400px;
}
</style>
