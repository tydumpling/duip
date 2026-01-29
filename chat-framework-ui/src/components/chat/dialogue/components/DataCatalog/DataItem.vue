<template>
    <div class="data-item">
        <div class="item-content">
            <div class="item-header">
                <h3 class="item-title clickable" @click="$emit('view-detail', item)">{{ item.title }}</h3>
            </div>

            <div class="item-info">
                <span class="label">数据类型：</span>
                <el-tag size="small" class="data-type-tag">{{ item.dataType || '结构化数据' }}</el-tag>
                <div class="info-group">
                    <span class="value">部门：</span>
                    <span class="value-text">{{ item.department }}</span>
                </div>
                <span class="timestamp">创建时间：{{ item.createTime }}</span>
            </div>
        </div>
    </div>
</template>

<script setup>
defineOptions({
    name: 'DataItem',
});

/**
 * @description 组件属性
 */
const props = defineProps({
    /** @description 数据项 */
    item: {
        type: Object,
        required: true,
        default: () => ({}),
    },
});

/**
 * @description 组件事件
 */
defineEmits(['view-detail']);

/**
 * @description 获取状态标签类型
 * @param {string} status 状态值
 * @returns {string} 标签类型
 */
const getStatusType = status => {
    const statusMap = {
        待审核: 'warning',
        已发布: 'success',
        审核中: 'info',
        已驳回: 'danger',
    };
    return statusMap[status] || 'info';
};

/**
 * @description 获取结果标签类型
 * @param {string} result 结果值
 * @returns {string} 标签类型
 */
const getResultType = result => {
    const resultMap = {
        成功: 'success',
        失败: 'error',
        处理中: 'warning',
    };
    return resultMap[result] || 'info';
};
</script>

<style scoped lang="scss">
.data-item {
    background: #fff;
    border-radius: 6px;
    padding: 16px 20px;
    border: 1px solid #e4e7ed;
    transition: border-color 0.3s ease;

    &:hover {
        border-color: #c0c4cc;
    }

    .item-content {
        .item-header {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 16px;

            .item-title {
                font-size: 18px;
                color: #303133;
                margin: 0;
                font-weight: 500;
            }
        }

        .item-info {
            display: flex;
            justify-content: space-between;
            align-items: center;
            gap: 12px;

            .info-group {
                display: flex;
                align-items: center;
                gap: 4px;
            }

            .label,
            .value {
                color: #606266;
                font-size: 14px;
            }

            .timestamp {
                color: #909399;
                font-size: 12px;
                margin-left: auto;
            }
        }
    }
}

// 响应式设计
@media (max-width: 768px) {
    .data-item {
        .item-content {
            .item-header {
                flex-direction: column;
                align-items: flex-start;
                gap: 12px;

                .item-title {
                    font-size: 16px;
                }
            }

            .item-info {
                flex-direction: column;
                align-items: flex-start;
                gap: 8px;

                .timestamp {
                    margin-left: 0;
                }
            }
        }
    }
}
</style>
