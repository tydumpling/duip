<template>
    <p class="class-title">目录基本信息配置</p>

    <editBaseInfo :showActions="false" :formValue="draftData" :readonly="internalReadonly" />
    <p class="class-title">资源类别配置工具</p>

    <editCategory
        :showActions="false"
        :data="draftData"
        :config="{ title: '查看目录' }"
        :readonly="internalReadonly"
        @tableFieldsUpdated="handleTableFieldsUpdated"
        @confirm="handleCategoryUpdate"
        @catalogTypeChanged="handleCatalogTypeChanged"
    />
    <div v-if="isStructuredData" class="indicator-info-section">
        <div class="indicator-header">
            <p class="class-title">指标信息</p>
            <el-button
                v-if="!internalReadonly"
                type="primary"
                size="small"
                @click="handleIntelligentFill"
                class="intelligent-fill-btn"
            >
                智能填充
            </el-button>
        </div>
        <el-table
            v-if="resItems.length"
            :data="paginatedTableRows"
            border
            stripe
            class="indicator-table"
            :header-cell-style="{ background: '#f5f7fa', color: '#606266' }"
        >
            <el-table-column type="index" label="#" width="50" align="center" />
            <el-table-column prop="desc" label="注释" align="center" min-width="120">
                <template #default="{ row }">
                    <div v-if="row.isAiGenerated" class="ai-generated-tag">
                        <span class="text-blue-500 text-sm">该字段由AI生成补充</span>
                    </div>
                    <span v-else-if="row.desc && row.desc !== '-'" class="ai-generated-text">{{ row.desc }}</span>
                    <span v-else>-</span>
                </template>
            </el-table-column>
            <el-table-column prop="name" label="名称" align="center" min-width="100" />

            <el-table-column prop="itemEngName" label="英文名称" align="center" min-width="100" />
            <el-table-column prop="dataLength" label="长度" align="center" width="80" />
            <el-table-column prop="dataFormat" label="数据格式" align="center" min-width="120"></el-table-column>
            <el-table-column prop="sensitiveLevel" label="涉敏等级" align="center" width="100">
                <template #default="{ row }">
                    {{ getFieldMapText('dataLevel', row.sensitiveLevel) }}
                </template>
            </el-table-column>
            <el-table-column prop="shareType" label="共享类型" align="center" width="100">
                <template #default="{ row }">
                    {{ getFieldMapText('shareType', row.shareType) }}
                </template>
            </el-table-column>

            <el-table-column prop="openType" label="是否开放" align="center" width="100">
                <template #default="{ row }">
                    {{ Number(row.isPk) === 1 ? '是' : '否' }}
                </template>
            </el-table-column>
            <el-table-column prop="isPk" label="是否主键" align="center" width="100">
                <template #default="{ row }">
                    {{ Number(row.isPk) === 1 ? '是' : '否' }}
                </template>
            </el-table-column>
        </el-table>
        <div v-else class="no-data">
            <span>暂无字段</span>
        </div>

        <!-- 分页组件 -->
        <div v-if="resItems && resItems.length" class="pagination-wrapper">
            <el-pagination
                v-model:current-page="currentPage"
                v-model:page-size="pageSize"
                :page-sizes="[5, 10]"
                :total="totalItems"
                layout="total, sizes, prev, pager, next, jumper"
                @size-change="handleSizeChange"
                @current-change="handleCurrentChange"
            />
        </div>
    </div>
    <!-- 操作按钮 -->
    <ActionButtons :show="!internalReadonly" :buttons="actionButtonsConfig" @button-click="handleButtonClick" />
</template>

<script setup name="RightPreview">
import { ref, computed, watch } from 'vue';
import editCategory from './editCategory.vue';
import editBaseInfo from '@/components/chat/dialogue/components/DataCatalog/editBaseInfo.vue';
import ActionButtons from '@/components/chat/dialogue/common/ActionButtons.vue';
import {
    previewData,
    checkDetailListMap,
    form,
    editCategoryForm,
    updatePreviewData,
    currentMessageId,
    updateCheckDetailList,
} from '@/components/chat/dialogue/components/DataCatalog/righStore';
import { useEditButtonManager } from '@/components/chat/dialogue/components/DataCatalog/useEditButtonManager';
// 使用编辑按钮管理器
const editButtonManager = useEditButtonManager();
const resItems = computed(() => {
    return props.data.resItems;
});
const props = defineProps({
    data: {
        type: Object,
        default: () => ({}),
    },
    /** 是否为只读模式（预览模式） */
    readonly: {
        type: Boolean,
        default: true,
    },
});
// 使用草稿态数据，避免未点击“确定”就影响左侧列表
const draftData = ref({});
// 分页相关状态
const currentPage = ref(1);
const pageSize = ref(10);
// 深拷贝到草稿，防止直接引用导致未保存即生效
watch(
    () => props.data,
    () => {
        try {
            // 这里使用 JSON 深拷贝，数据为普通对象即可满足
            draftData.value = JSON.parse(JSON.stringify(props.data || {}));
        } catch (e) {
            // 回退到浅拷贝以保证不崩溃
            draftData.value = { ...(props.data || {}) };
        }
    },
    {
        immediate: true,
        deep: true,
    }
);
// 内部管理的只读状态
const internalReadonly = ref(props.readonly);

watch(
    () => props.readonly,
    newVal => {
        internalReadonly.value = newVal;
    },
    { immediate: true }
);
/**
 * @description 数据格式映射
 * @param {string} dbType 数据库字段类型
 */
// 未使用的映射函数移除以消除告警
/**
 * @description 数据格式映射
 * @param {string} dbType 数据库字段类型
 */
/**
 * @description 根据字段名和value返回对应的映射文本
 * @param {string} field 字段名
 * @param {string|number} value 字段值
 * @returns {string} 映射文本
 */
const getFieldMapText = (field, value) => {
    const maps = {
        dataLevel: {
            1: '一级(公开)',
            2: '二级(内部)',
            3: '三级(保密)',
            4: '四级(机密)',
        },
        shareWay: {
            1: '接口',
            2: '邮件或介质',
            3: '文件',
        },
        shareScope: {
            1: '省际间共享',
            2: '部门间共享',
        },
        shareType: {
            1: '有条件共享',
            2: '无条件共享',
            3: '不共享',
        },
        // 可根据需要继续扩展其他字段的映射
    };
    const map = maps[field] || {};
    // 兼容数字和字符串类型的key
    const key = typeof value === 'number' ? value : String(value);
    return map[key] || value || '-';
};

/**
 * @description 判断是否为结构化数据
 * @returns {boolean} 是否为结构化数据
 */
const isStructuredData = computed(() => {
    // 根据目录类型判断，1表示结构化数据
    return draftData.value?.catalogType === 1;
});

/**
 * @description 指标信息表格行数据
 */
const tableRows = computed(() => {
    return resItems.value.map(item => ({
        ...item,
        openType: item.openType || '-',
        // openCondition: item.openCondition || '-',
        isPk: item.primaryKey || item.isPk || '-',
        isAiGenerated: item.remarks === 'gen_name_by_ai', // 判断是否为AI生成
    }));
});

/**
 * @description 总数据条数
 */
const totalItems = computed(() => {
    return Array.isArray(resItems.value) ? resItems.value.length : 0;
});

/**
 * @description 分页后的表格数据
 */
const paginatedTableRows = computed(() => {
    const start = (currentPage.value - 1) * pageSize.value;
    const end = start + pageSize.value;
    return tableRows.value.slice(start, end);
});

/**
 * @description 处理每页条数变化
 */
const handleSizeChange = val => {
    pageSize.value = val;
    currentPage.value = 1; // 重置到第一页
};

/**
 * @description 处理当前页变化
 */
const handleCurrentChange = val => {
    currentPage.value = val;
};

/**
 * @description 操作按钮配置
 */
const actionButtonsConfig = computed(() => [
    {
        key: 'cancel',
        text: '取消',
        type: 'default',
        size: 'default',
        disabled: false,
    },
    {
        key: 'confirm',
        text: '确定',
        type: 'primary',
        size: 'default',
        disabled: false,
    },
]);

/**
 * @description 处理按钮点击事件
 * @param {Object} button - 按钮配置对象
 */
const handleButtonClick = button => {
    if (button.key === 'cancel') {
        handleCancel();
    } else if (button.key === 'confirm') {
        handleConfirm();
    }
};

/**
 * @description 处理智能填充
 */
const handleIntelligentFill = () => {
    // TODO: 实现智能填充逻辑
    console.log('智能填充功能待实现');
    // 这里可以调用AI接口来智能填充字段信息
};

/**
 * @description 处理表字段更新
 * @param {Array} resItems 表字段信息数组
 */
const handleTableFieldsUpdated = resItems => {
    // 仅更新草稿数据
    draftData.value.resItems = resItems;
};

/**
 * @description 处理资源类别配置更新
 * @param {Object} categoryData 资源类别配置数据
 */
const handleCategoryUpdate = categoryData => {
    console.log('接收到资源类别配置更新:', categoryData);
    // 仅更新草稿数据
    draftData.value = {
        ...draftData.value,
        ...categoryData,
    };
};

/**
 * @description 处理目录类型变化
 * @param {Number} catalogType 目录类型
 */
const handleCatalogTypeChanged = catalogType => {
    console.log('接收到目录类型变化:', catalogType);
    // 仅更新草稿数据
    draftData.value.catalogType = catalogType;
};

/**
 * @description 处理确定按钮
 */
const handleConfirm = () => {
    // 构建更新数据，保持查询时的目录对象结构
    const updateData = {
        ...draftData.value,
        ...form,
        ...editCategoryForm,
    };

    // 更新预览数据
    previewData.value = updateData;

    // 通过 currentMessageId 找到对应的列表数据并更新
    if (currentMessageId.value && checkDetailListMap.value.has(currentMessageId.value)) {
        const checkDetailList = checkDetailListMap.value.get(currentMessageId.value);
        const catalogIndex = checkDetailList.findIndex(item => item.id === updateData.id);

        if (catalogIndex !== -1) {
            const updatedList = checkDetailList.map(item => {
                if (item.id === updateData.id) {
                    const updatedItem = {
                        ...item,
                        ...updateData,
                        // 确保name字段与catalogName保持同步，用于左侧列表显示
                        name: updateData.catalogName || updateData.name || item.name,
                        // 确保deptId字段同步更新，用于左侧列表部门显示
                        deptId: updateData.deptId || item.deptId,
                    };
                    return updatedItem;
                }
                return item;
            });
            // 使用 updateCheckDetailList 函数更新 Map，确保响应式更新
            updateCheckDetailList(currentMessageId.value, updatedList);
            console.log('updatedList', updatedList);
        }
    }
    const options = {
        actionCode: 'catalogUpdateAction',
        messageId: currentMessageId.value,
        params: { catalog: updateData },
    };
    updatePreviewData(options);
    // 切换回只读模式
    internalReadonly.value = true;

    // 重新设置右侧面板，显示编辑按钮
    editButtonManager.handleCancel('catalog');
};

/**
 * @description 处理取消按钮
 */
const handleCancel = () => {
    // 恢复原始数据
    // 丢弃草稿，恢复为传入的数据
    try {
        draftData.value = JSON.parse(JSON.stringify(props.data || {}));
    } catch (e) {
        draftData.value = { ...(props.data || {}) };
    }

    // 使用编辑按钮管理器的取消处理
    editButtonManager.handleCancel('catalog');
};
</script>
<style scoped lang="scss">
.form-actions {
    display: flex;
    justify-content: center;
    margin-top: 30px;

    .el-button {
        padding: 10px 20px;
        min-width: 100px;
    }
}
.class-title {
    font-size: 16px;
    font-weight: 600;
    color: #409eff;
    margin-bottom: 15px;
    padding-left: 10px;
}
.indicator-info-section {
    margin-top: 20px;

    .indicator-header {
        display: flex;
        align-items: center;
        margin-bottom: 15px;

        .class-title {
            margin-bottom: 0;
        }

        .intelligent-fill-btn {
            border-radius: 6px;
            padding: 8px 16px;
            font-size: 12px;
            margin-left: 20px;
        }
    }

    .indicator-table {
        margin-bottom: 20px;

        :deep(.el-table__header) {
            background-color: #f5f7fa;

            th {
                background-color: #f5f7fa !important;
                color: #606266;
                font-weight: 600;
            }
        }

        :deep(.el-table__body) {
            tr:hover {
                background-color: #f5f7fa;
            }
        }

        .el-tag {
            border-radius: 4px;
            font-size: 12px;
        }

        .row-label-cell {
            font-weight: 600;
            color: #606266;
            background-color: #f8f9fa;
            padding: 8px 12px;
            border-radius: 4px;
        }

        .data-cell {
            display: flex;
            flex-direction: column;
            align-items: center;
            gap: 4px;
            padding: 4px;

            .cell-content {
                display: flex;
                align-items: center;
                justify-content: center;
                width: 100%;
            }

            .ai-tag {
                font-size: 10px;
                height: 16px;
                line-height: 14px;
                padding: 0 4px;
                border-radius: 8px;
                background-color: #fef0e6;
                border-color: #faad14;
                color: #fa8c16;
                margin-top: 2px;
            }
        }
    }

    .pagination-wrapper {
        display: flex;
        justify-content: flex-end;
        margin-top: 16px;

        :deep(.el-pagination) {
            .el-pagination__total,
            .el-pagination__sizes,
            .el-pagination__jump {
                color: #606266;
            }

            .btn-next,
            .btn-prev {
                background-color: #fff;
                border: 1px solid #dcdfe6;
                color: #606266;

                &:hover {
                    color: #409eff;
                }

                &.disabled {
                    color: #c0c4cc;
                    cursor: not-allowed;
                }
            }

            .el-pager li {
                background-color: #fff;
                border: 1px solid #dcdfe6;
                color: #606266;

                &:hover {
                    color: #409eff;
                }

                &.is-active {
                    background-color: #409eff;
                    color: #fff;
                    border-color: #409eff;
                }
            }
        }
    }

    .no-data {
        display: flex;
        justify-content: center;
        align-items: center;
        height: 100px;
        color: #909399;
        font-size: 14px;
    }

    .ai-generated-text {
        color: #409eff;
        text-decoration: underline;
        cursor: pointer;
    }

    .ai-generated-tag {
        display: flex;
        justify-content: center;
        align-items: center;

        .el-tag {
            border-radius: 4px;
            font-size: 12px;
            padding: 2px 8px;
            border: 1px solid #faad14;
            background-color: #fef0e6;
            color: #fa8c16;
        }
    }
}
</style>
