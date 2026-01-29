<template>
    <div class="right-ask-databaogao" v-if="!isShowDetail">
        <div class="databaogao-container">
            <!-- 左侧缩略图部分 -->
            <ReportThumbnails
                :thumbnails="thumbnailList"
                :current-index="currentIndex"
                @thumbnail-click="handleThumbnailClick"
            />

            <!-- 右侧报告内容部分 -->
            <div class="report-container">
                <!-- 报告内容 -->
                <div class="report-content">
                    <ReportItems :items="currentReport.items" @item-click="handleItemClick" />
                </div>
            </div>
        </div>
    </div>
    <TablePreview
        :fileUrl="data.result.linkResult"
        :fileName="data.result.fileName"
        :fileType="data.result.fileType"
        v-else
    />
</template>

<script setup>
import { computed } from 'vue';
import { useReportsData } from '../composables/useReportsData';
import ReportThumbnails from './ReportThumbnails.vue';
import ReportItems from './ReportItems.vue';
import { isShowDetail } from '@/components/chat/dialogue/components/DataAsk/zbStore';
import TablePreview from '@/components/chat/dialogue/common/TablePreview.vue';
defineOptions({
    name: 'RightAskDatabaogao',
});

// 定义props
const props = defineProps({
    data: {
        type: Object,
        default: () => ({}),
    },
});

const { currentIndex, thumbnailList, currentReport, setCurrentIndex } = useReportsData(props.data);

// 处理缩略图点击事件
const handleThumbnailClick = index => {
    setCurrentIndex(index);
};

// 处理项目点击事件
const handleItemClick = item => {
    // 可以在这里添加额外的逻辑，比如统计点击次数等
    console.log('项目被点击:', item);
};

// 默认的MarkDown内容（基于图片内容）
const defaultMarkdownContent = `<div style="text-align: center;  padding: 10px; margin: 10px 0;">
<h1 style="margin: 0;">项目运行简报</h1>
<h2 style="margin: 5px 0 0 0;">核心服务指标分析</h2>
</div>

### (一)类目一部门项目情况指标

工信局新开工重点项目数为23个，教育局新开工重点项目数为1个，规自局续建项目数为33个。`;

// 计算MarkDown内容
const markdownContent = computed(() => {
    // 如果data.markdown有数据，使用传入的数据
    if (props.data?.markdown && props.data.markdown.trim()) {
        return props.data.markdown;
    }
    // 否则使用默认内容
    return defaultMarkdownContent;
});
</script>

<style scoped lang="scss">
.right-ask-databaogao {
    display: flex;
    height: 100%;
    width: 100%;

    .databaogao-container {
        display: flex;
        width: 100%;
        height: 100%;
        background-color: #f5f7fa;
        border-radius: 8px;
        overflow: hidden;

        // 右侧报告内容样式
        .report-container {
            flex: 1;
            padding: 20px;
            overflow-y: auto;

            .report-content {
                width: 100%;
            }
        }
    }
}

// 响应式调整
@media screen and (max-width: 768px) {
    .right-ask-databaogao {
        .databaogao-container {
            flex-direction: column;
        }
    }
}
</style>
