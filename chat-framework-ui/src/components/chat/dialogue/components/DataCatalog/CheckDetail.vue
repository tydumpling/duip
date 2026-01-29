<template>
    <div class="check-detail">
        <!-- 页面标题和说明 - 仅在单条数据时显示 -->
        <div v-if="isSingleItem" class="header-tip">
            {{ getDataTypeText() }}
            点击【查看详情】按钮可获取更多相关信息
        </div>
        <div v-else class="header-tip">
            {{ getDataTypeText() }}以下为最新的{{
                checkDetailList.length
            }}条数据，点击【查看详情】按钮可以获取多维度信息，如需查看全部,
            <span class="link-text" @click="handleNavigateToCatalog">点击跳转链接</span>
            进入后台管理页面。
        </div>

        <!-- 数据列表 -->
        <div class="data-list" :class="{ 'multiple-items': !isSingleItem }">
            <div v-for="(item, index) in checkDetailList" :key="index" class="data-item">
                <div class="item-content">
                    <div class="item-header">
                        <h3 class="item-title" @click="handleViewDetail(item)">{{ item.taskName || item.name }}</h3>
                        <!-- <el-button type="primary" size="small" @click="handleViewDetail(item)">查看详情</el-button> -->
                    </div>

                    <div class="item-info">
                        <div v-for="field in fieldConfig" :key="field.key" class="field-item">
                            <span v-if="field.label && field.label.trim()" class="field-label">{{ field.label }}:</span>
                            <el-tag
                                v-if="field.getTagType"
                                :type="field.getTagType(item[field.key], item)"
                                effect="dark"
                                class="ml-1"
                            >
                                {{ getFieldDisplayValue(item, field) }}
                            </el-tag>

                            <span v-else class="field-label">{{ getFieldDisplayValue(item, field) }}</span>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <div v-if="false" class="pagination-wrapper">
            <el-pagination
                v-model:current-page="pagination.currentPage"
                v-model:page-size="pagination.pageSize"
                :page-sizes="[10, 20, 50, 100]"
                :total="pagination.total"
                layout="total, sizes, prev, pager, next, jumper"
                @size-change="handleSizeChange"
                @current-change="handleCurrentChange"
            />
        </div>
    </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue';
import { useEditButtonManager } from '@/components/chat/dialogue/components/DataCatalog/useEditButtonManager';
import dayjs from 'dayjs';
import {
    getTaskStatusText,
    getCatalogStatusText,
    getCatalogTypeText,
    getSourceDatabaseText,
    getDepartmentList,
    getSourceDatabaseList,
    getServiceTypeText,
} from '@/components/chat/dialogue/store/enumList.js';
import {
    currentMessageId,
    checkDetailListMap,
    updateCheckDetailList,
} from '@/components/chat/dialogue/components/DataCatalog/righStore';
import { selectDatabaseApi } from '@/api/chat/dialogue/data-catalog-util-api';

/**
 * 获取状态标签类型
 * @param {String} state - 状态字符串
 * @returns {String} 标签类型
 */
const getStateTagType = state => {
    if (!state) return 'info';

    if (state.includes('success')) {
        return 'success';
    } else if (state.includes('failure')) {
        return 'danger';
    } else if (state.includes('running')) {
        return 'warning';
    }

    return 'info';
};
defineOptions({
    name: 'CheckDetail',
});
const props = defineProps({
    data: {
        type: Object,
        default: () => ({}),
    },
});

// 响应式数据
const fieldConfig = ref([]);
// 使用 computed 从 Map 中获取当前消息对应的列表数据，实现响应式关联
const checkDetailList = computed(() => {
    const messageId = props.data?.messageId;
    if (!messageId) return [];
    return checkDetailListMap.value.get(messageId) || [];
});
// 分页配置
const pagination = reactive({
    currentPage: 1,
    pageSize: 10,
    total: 0,
});
const transfTime = time => {
    return dayjs(time).format('YYYY-MM-DD HH:mm:ss');
};

/**
 * @description 根据部门ID获取部门名称
 * @param {String} deptId 部门ID
 * @param {Array} departmentList 部门列表（树形结构）
 * @returns {String} 部门名称
 */
const getDeptNameById = (deptId, departmentList = []) => {
    if (!deptId) return '未知部门';

    // 递归查找部门，处理树形结构
    const findDeptInTree = (deptList, targetId) => {
        for (const dept of deptList) {
            // 检查当前部门
            if (dept.id === targetId || dept.id === String(targetId)) {
                return dept;
            }
            // 递归查找子部门
            if (dept.children && dept.children.length > 0) {
                const found = findDeptInTree(dept.children, targetId);
                if (found) return found;
            }
        }
        return null;
    };

    const department = findDeptInTree(departmentList, deptId);
    const result = department ? department.deptName : deptId;

    return result;
};

/**
 * @description 获取字段显示值，支持转换函数
 * @param {Object} item 数据项
 * @param {Object} field 字段配置
 * @returns {String} 显示值
 */
const getFieldDisplayValue = (item, field) => {
    const rawValue = item[field.key];

    // 如果有转换函数，使用转换函数
    if (field.transform && typeof field.transform === 'function') {
        return field.transform(rawValue, item);
    }

    // 否则返回原始值
    return rawValue;
};

/**
 * @description 获取数据类型文本
 * @returns {String} 数据类型文本
 */
const getDataTypeText = () => {
    const resultType = props.data?.result?.extraText;

    return resultType;
};

const departmentList = ref([]);
const databaseList = ref([]);
/**
 * @description 获取数据源列表（与service.vue使用相同的API）
 */
const getDataSourceList = async () => {
    try {
        const res = await selectDatabaseApi();
        if (res.data && res.data.data) {
            databaseList.value = res.data.data;
        }
    } catch (error) {
        console.error('获取数据源列表失败:', error);
        // 如果失败，使用备用方法
        databaseList.value = await getSourceDatabaseList();
    }
};

/**
 * @description 初始化数据列表
 */
const initDataList = async () => {
    const resultType = props.data.result.type;
    // 如果是service类型，使用与service.vue相同的数据源API
    if (resultType === 'service') {
        await getDataSourceList();
    } else {
        databaseList.value = await getSourceDatabaseList();
    }
    departmentList.value = await getDepartmentList();
    console.log('databaseList:', databaseList.value);
    console.log('departmentList:', departmentList.value);
    if (resultType === 'aggregation') {
        // 采集信息查询 - 根据aggregation参数实体配置字段
        fieldConfig.value = [
            {
                label: '源数据库',
                key: 'sourceDatabaseUnid',
                status: 3,
                transform: value => getSourceDatabaseText(value, databaseList.value),
                // primary 蓝色 success 绿色 warning 橙色 danger 红色 info 灰色
                getTagType: () => {
                    return 'warning';
                },
            },
            {
                label: '最近一次执行结果',
                key: 'state',
                status: 1,
                transform: value => getTaskStatusText(value),
                getTagType: value => getStateTagType(value),
            },
            {
                label: '创建时间',
                key: 'createTime',
                status: 3,
                transform: value => transfTime(value),
            },
        ];

        // 处理采集任务数据
        const rawData = props.data.result.result || [];

        const list = rawData.map(item => {
            return {
                ...item,
                name: item.taskName,
                // 保留原始值，让转换函数处理显示
                createTime: item.createTime,
                sourceDatabaseUnid: item.sourceDatabaseUnid,
            };
        });
        // 使用 updateCheckDetailList 函数更新 Map，确保响应式更新
        const messageId = props.data.messageId;
        if (messageId) {
            updateCheckDetailList(messageId, list);
        }
    } else if (resultType === 'catalog') {
        // 目录信息查询 - 根据catalog参数实体配置字段
        fieldConfig.value = [
            {
                label: '数据类型',
                key: 'catalogType',
                transform: value => getCatalogTypeText(value),
                getTagType: value => {
                    // 根据数据类型设置标签颜色
                    const typeMap = {
                        1: 'success', // 结构化数据 - 绿色
                        2: 'warning', // 非结构化数据 - 橙色
                        3: 'info', // 接口数据 - 蓝色
                    };
                    return typeMap[value] || 'info';
                },
            },
            {
                label: '部门',
                key: 'deptId',
                transform: value => getDeptNameById(value, departmentList.value),
                getTagType: () => {
                    // 部门信息使用橙色标签
                    return 'warning';
                },
            },
            {
                label: '目录状态',
                key: 'catalogStatus',
                transform: value => getCatalogStatusText(value),
                getTagType: value => {
                    // 根据目录状态设置标签颜色
                    const statusMap = {
                        0: 'info', // 草稿
                        1: 'warning', // 待审核
                        2: 'warning', // 待发布
                        3: 'danger', // 审核回退
                        4: 'danger', // 发布回退
                        5: 'success', // 已发布
                        6: 'info', // 下线
                        7: 'info', // 已变更
                        8: 'success', // 已编制
                    };
                    return statusMap[value] || 'info';
                },
            },
            {
                label: '创建时间',
                key: 'createTime',
                transform: value => transfTime(value),
            },
        ];

        // 处理目录数据
        const rawData = props.data.result.result || [];
        console.log('原始目录数据:', rawData);
        console.log('原始数据条数:', rawData.length);
        const list = rawData.map(item => ({
            ...item,
            // 保留原始值，让转换函数处理显示
            catalogStatus: item.catalogStatus,
            catalogType: item.catalogType,
            deptId: item.deptId,
            resType: item.resType,
            shareType: item.shareType,
            createTime: item.createTime,
        }));
        // 使用 updateCheckDetailList 函数更新 Map，确保响应式更新
        const messageId = props.data.messageId;
        if (messageId) {
            updateCheckDetailList(messageId, list);
        }
    } else if (resultType === 'service') {
        // 服务信息查询 - 根据service参数实体配置字段
        fieldConfig.value = [
            {
                label: '请求类型',
                key: 'methodType',
                status: 1,
                transform: (value, item) => {
                    const genMethod = item.genMethod;
                    const methodType = genMethod?.methodType || value;
                    return getServiceTypeText(methodType) || '-';
                },
                getTagType: (value, item) => {
                    const genMethod = item.genMethod;
                    const methodType = genMethod?.methodType || value;
                    // 根据请求类型设置标签颜色
                    const typeMap = {
                        1: 'success', // GET - 绿色
                        2: 'info', // POST - 灰色
                    };
                    return typeMap[methodType] || 'info';
                },
            },
            {
                label: '数据源',
                key: 'genDatasource',
                status: 2,
                transform: (value, item) => {
                    const genMethod = item.genMethod;
                    const datasourceId = genMethod?.genDatasource || value;
                    return getSourceDatabaseText(datasourceId, databaseList.value);
                },
                // primary 蓝色 success 绿色 warning 橙色 danger 红色 info 灰色
                getTagType: () => {
                    return 'warning';
                },
            },
            {
                label: '创建时间',
                key: 'createTime',
                status: 4,
                transform: value => transfTime(value),
            },
            {
                label: '请求地址',
                key: 'url',
                status: 3,
                transform: value => {
                    return value || '-';
                },
            },
        ];

        // 处理服务数据
        const rawData = props.data.result.result || [];
        console.log('rawData', rawData);
        const list = rawData.map(item => {
            const context = item.context || '';
            const genMethod = item.genMethods?.[0] || {};
            return {
                ...item,
                url: `http://10.232.206.24:20014/api/data-component-service/rest/${context}/${genMethod?.name || ''}`,
                genMethod: genMethod,
            };
        });
        // 使用 updateCheckDetailList 函数更新 Map，确保响应式更新
        const messageId = props.data.messageId;
        if (messageId) {
            updateCheckDetailList(messageId, list);
        }
    }

    // 使用 computed 后，需要从 Map 中获取数据来计算 total
    const messageId = props.data.messageId;
    if (messageId) {
        const listData = checkDetailListMap.value.get(messageId) || [];
        pagination.total = listData.length;
    }
};

// 使用编辑按钮管理器
const editButtonManager = useEditButtonManager();

/**
 * @description 处理查看详情
 */
const handleViewDetail = item => {
    // 设置当前的messageid用于更新历史记录
    currentMessageId.value = props.data.messageId;

    // 根据数据类型决定显示哪个详情页面
    const resultType = props.data?.result?.type;
    console.log('item', item);

    // 使用统一的查看详情处理
    editButtonManager.handleViewDetail(item, resultType);
};

/**
 * @description 处理导航到管理页面
 */
const handleNavigateToCatalog = () => {
    const resultType = props.data?.result?.type;

    let targetUrl = '';

    if (resultType === 'aggregation') {
        // aggregation类型跳转到采集任务管理页面
        targetUrl = 'http://10.232.206.24:8527/dialogue-manage/#/aggregation/aggregationTask/index';
    } else if (resultType === 'catalog') {
        // catalog类型跳转到目录管理页面
        targetUrl = 'http://10.232.206.24:8527/dialogue-manage/#/catalog/catalog/catalogManage';
    } else if (resultType === 'fw' || resultType === 'service') {
        // fw或service类型跳转到服务管理页面
        targetUrl = 'http://10.232.206.24:8527/dialogue-manage/#/service/serviceManage/serviceGenerate';
    } else {
        // 默认跳转到目录管理页面
        targetUrl = 'http://10.232.206.24:8527/dialogue-manage/#/catalog/catalog/catalogManage';
    }

    // 跳转到目标页面
    // window.location.href = targetUrl;
    window.open(targetUrl, '_blank');
};

/**
 * @description 处理分页大小变化
 * @param {Number} size 页面大小
 */
const handleSizeChange = size => {
    pagination.pageSize = size;
    pagination.currentPage = 1;
};

/**
 * @description 处理当前页变化
 * @param {Number} page 当前页
 */
const handleCurrentChange = page => {
    pagination.currentPage = page;
};

watch(
    () => props.data,
    () => {
        initDataList();
    },
    { immediate: true }
);

// 判断是否为单条数据
const isSingleItem = computed(() => checkDetailList.value.length === 1);
</script>

<style scoped lang="scss">
.check-detail {
    padding: 0 10px;
    background: #ffffff;

    .header-section {
        margin-bottom: 20px;

        .page-title {
            font-size: 24px;
            color: #303133;
            margin-bottom: 16px;
            font-weight: 600;
        }

        .description {
            background: #fff;
            padding: 16px;
            border-radius: 8px;
            border-left: 4px solid #409eff;

            .tip-text {
                margin: 0;
                color: #606266;
                line-height: 1.6;
                display: flex;
                align-items: flex-start;
                gap: 8px;

                i {
                    color: #409eff;
                    margin-top: 2px;
                    font-size: 16px;
                }

                .link-text {
                    color: #409eff;
                    cursor: pointer;
                    text-decoration: underline;

                    &:hover {
                        color: #337ecc;
                    }
                }
            }
        }
    }

    .header-tip {
        padding: 16px;
        // border-radius: 6px;
        color: #606266;
        line-height: 1.6;

        .link-text {
            color: #409eff;
            cursor: pointer;
            text-decoration: underline;

            &:hover {
                color: #337ecc;
            }
        }
    }
    .debug-controls {
        margin: 16px 0;
        padding: 12px;
        background: #f0f9ff;
        border: 1px solid #409eff;
        border-radius: 6px;
        display: flex;
        gap: 12px;
        align-items: center;

        &:before {
            content: '🔧';
            margin-right: 8px;
        }
    }

    .data-list {
        display: flex;
        flex-direction: column;
        gap: 12px;

        // 多条数据时的样式调整
        &.multiple-items {
            margin-top: 0px;
        }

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
                        cursor: pointer;
                        color: #409eff;
                        text-decoration: underline;
                        &:hover {
                            color: #337ecc;
                        }
                    }
                }

                .item-info {
                    display: flex;
                    flex-wrap: wrap;
                    gap: 16px;
                    margin-top: 12px;
                    align-items: center;

                    .field-item {
                        display: flex;
                        align-items: center;
                        gap: 8px;
                        padding: 4px 0;
                        white-space: nowrap;

                        .field-label {
                            color: #606266;
                            font-size: 14px;
                            font-weight: 500;
                            flex-shrink: 0;
                        }
                    }
                }
            }
        }
    }

    .pagination-wrapper {
        display: flex;
        justify-content: center;
        margin-top: 32px;
        padding: 20px;
        background: #fff;
        border-radius: 8px;
    }
}

// 响应式设计
@media (max-width: 768px) {
    .check-detail {
        padding: 12px;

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
            }
        }
    }
}
</style>
