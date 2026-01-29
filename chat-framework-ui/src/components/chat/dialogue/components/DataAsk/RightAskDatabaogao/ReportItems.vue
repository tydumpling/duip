<template>
    <div class="report-items">
        <div v-for="(item, index) in items" :key="index" class="report-item-wrapper">
            <div class="report-item" @click="onItemClick(item)">
                <div class="item-icon">
                    <el-icon><Document /></el-icon>
                </div>
                <div class="item-content">
                    <div class="item-title">{{ item.title }}</div>
                    <div class="item-value" :class="{ 'value-up': item.trend > 0, 'value-down': item.trend < 0 }">
                        {{ item.value }}
                        <span v-if="item.unit" class="item-unit">{{ item.unit }}</span>
                        <span v-if="item.trend !== undefined" class="item-trend">
                            <el-icon v-if="item.trend > 0"><CaretTop /></el-icon>
                            <el-icon v-else-if="item.trend < 0"><CaretBottom /></el-icon>
                            {{ Math.abs(item.trend) }}%
                        </span>
                    </div>
                </div>
                <div class="item-expand">
                    <el-icon v-if="item.expandable">
                        <ArrowDown v-if="!item.expanded" />
                        <ArrowUp v-else />
                    </el-icon>
                </div>
            </div>

            <!-- 详情展开区域 - 在点击的项目下方展开 -->
            <div v-if="item.expanded" class="expanded-details">
                <div class="details-header">
                    <div class="details-title">{{ item.title }} - 详细信息</div>
                    <el-button type="text" @click="onCloseDetails(item)">
                        <el-icon>
                            <Close />
                        </el-icon>
                    </el-button>
                </div>
                <div class="details-content">
                    <common-RightEditTablePreview
                        v-if="item.detailsType === 'table'"
                        :showChart="item.showChart"
                        :data="getItemData(item)"
                        :showEdit="false"
                    />
                    <div v-else-if="item.detailsType === 'chart'" class="chart-container">
                        <!-- 这里可以放置其他内容如图表组件 -->
                        <div class="chart-placeholder">其他内容展示区域</div>
                    </div>
                    <div v-else class="default-details">暂无详细信息</div>
                </div>
            </div>
        </div>
    </div>
</template>

<script setup>
import { Document, CaretTop, CaretBottom, ArrowDown, ArrowUp, Close } from '@element-plus/icons-vue';

defineOptions({
    name: 'ReportItems',
});

const props = defineProps({
    items: {
        type: Array,
        required: true,
    },
});

const emit = defineEmits(['item-click']);

// 处理项目点击事件
const onItemClick = item => {
    if (item.expandable) {
        // 先关闭其他已展开的项目
        props.items.forEach(otherItem => {
            if (otherItem !== item && otherItem.expanded) {
                otherItem.expanded = false;
            }
        });

        // 切换当前项目的展开状态
        item.expanded = !item.expanded;
    }
    emit('item-click', item);
};

// 关闭详情
const onCloseDetails = item => {
    item.expanded = false;
};

// 获取项目数据
const getItemData = item => {
    return [item];
};
</script>

<style scoped lang="scss">
.report-items {
    .report-item-wrapper {
        margin-bottom: 10px;
    }

    .report-item {
        display: flex;
        align-items: center;
        padding: 15px;
        background-color: #fff;
        border-radius: 6px;
        box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
        cursor: pointer;
        transition: all 0.3s;

        &:hover {
            background-color: #f5f7fa;
            transform: translateY(-2px);
            box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
        }

        .item-icon {
            margin-right: 15px;
            color: #409eff;
            font-size: 20px;
        }

        .item-content {
            flex: 1;

            .item-title {
                font-size: 14px;
                color: #606266;
                margin-bottom: 5px;
            }

            .item-value {
                font-size: 18px;
                font-weight: 600;
                color: #303133;
                display: flex;
                align-items: center;

                &.value-up {
                    color: #67c23a;
                }

                &.value-down {
                    color: #f56c6c;
                }

                .item-unit {
                    font-size: 14px;
                    margin-left: 4px;
                    color: #909399;
                }

                .item-trend {
                    margin-left: 10px;
                    font-size: 14px;
                    display: flex;
                    align-items: center;
                }
            }
        }

        .item-expand {
            margin-left: 10px;
            color: #909399;
        }
    }

    // 详情展开区域样式
    .expanded-details {
        margin-top: 10px;
        background-color: white;
        border-radius: 8px;
        box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
        overflow: hidden;
        animation: slideDown 0.3s ease-out;

        .details-header {
            display: flex;
            justify-content: space-between;
            align-items: center;
            padding: 15px;
            background-color: #f5f7fa;
            border-bottom: 1px solid #e0e0e0;

            .details-title {
                font-size: 16px;
                font-weight: 600;
                color: #303133;
            }
        }

        .details-content {
            .chart-container {
                height: 300px;
                display: flex;
                align-items: center;
                justify-content: center;

                .chart-placeholder {
                    color: #909399;
                    font-size: 16px;
                    text-align: center;
                    padding: 40px;
                    border: 1px dashed #dcdfe6;
                    border-radius: 4px;
                    width: 100%;
                }
            }

            .default-details {
                text-align: center;
                padding: 30px;
                color: #909399;
            }
        }
    }
}

// 展开动画
@keyframes slideDown {
    from {
        opacity: 0;
        transform: translateY(-10px);
    }
    to {
        opacity: 1;
        transform: translateY(0);
    }
}
</style>
