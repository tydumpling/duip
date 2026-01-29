<template>
    <div class="execution-records" :class="{ compact: props.compact }">
        <!-- 操作按钮 -->
        <div class="action-section">
            <el-button type="danger" :disabled="selectedRows.length === 0" @click="handleBatchDelete">
                <el-icon><Delete /></el-icon>
                删除
            </el-button>
        </div>

        <!-- 数据表格 -->
        <el-table v-loading="loading" :data="tableData" @selection-change="handleSelectionChange" style="width: 100%">
            <el-table-column type="selection" width="55" />
            <el-table-column prop="index" label="序号" width="80" />
            <el-table-column prop="startTime" label="开始时间" width="180" />
            <el-table-column prop="endTime" label="完成时间" width="180" />
            <el-table-column prop="duration" label="执行时长" width="120" />
            <el-table-column prop="stateType" label="执行结果" width="120">
                <template #default="{ row }">
                    <el-tag :type="getStateTagType(row.state)">
                        {{ getStateDisplayText(row.state) }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column prop="executionMethod" label="执行方式" width="120" />
            <el-table-column label="操作" width="150">
                <template #default="{ row }">
                    <el-button type="primary" link @click="handleViewLog(row)">日志</el-button>
                    <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
                </template>
            </el-table-column>
        </el-table>

        <!-- 分页 -->
        <div class="pagination-section">
            <el-pagination
                v-model:current-page="pagination.pageNo"
                v-model:page-size="pagination.pageSize"
                :page-sizes="[5, 10, 20]"
                :total="pagination.total"
                layout="total, sizes, prev, pager, next, jumper"
                @size-change="handleSizeChange"
                @current-change="handleCurrentChange"
            />
        </div>

        <!-- 日志查看对话框 -->
        <el-dialog v-model="logDialogVisible" title="执行日志" width="80%" :before-close="handleLogDialogClose">
            <div class="log-content">
                <pre>{{ logContent }}</pre>
            </div>
        </el-dialog>
    </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted, onUnmounted, computed } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Delete } from '@element-plus/icons-vue';
import { reply } from '@/api/chat/dialogue/index.js';
import { currentViewItem, currentMessageId, checkDetailListMap, updateCheckDetailList } from '../DataCatalog/righStore';
import { updateMessage } from '@/api/chat/dialogue/index.js';
import { useSessionStore } from '@/components/chat/dialogue/store/modules/session';
defineOptions({
    name: 'ExecutionRecords',
});

// 组件属性
const props = defineProps({
    /**
     * 是否显示页面标题
     */
    showHeader: {
        type: Boolean,
        default: true,
    },
    /**
     * 是否紧凑模式（嵌入模式）
     */
    compact: {
        type: Boolean,
        default: false,
    },
});

// 响应式数据
const loading = ref(false);
const tableData = ref([]);
const selectedRows = ref([]);
const logDialogVisible = ref(false);
const logContent = ref('');
const dateRange = ref([]);

// 自动刷新相关
const refreshTimer = ref(null);
const refreshInterval = 3000; // 刷新间隔：3秒

// 筛选表单
const filterForm = reactive({
    stateType: '',
    startDate: '',
    endDate: '',
});

// 分页信息
const pagination = reactive({
    pageNo: 1,
    pageSize: 5,
    total: 0,
});

/**
 * 获取状态类型
 * @param {String} state - 状态字符串
 * @returns {String} 状态类型
 */
const getStateType = state => {
    if (!state) return 'UNKNOWN';

    // 处理 WorkflowExecutionStatus 格式的状态
    if (typeof state === 'string') {
        // 成功状态 - 匹配 code=5 或包含 success
        if (state.includes('success')) {
            return 'SUCCESS';
        }
        // 失败状态 - 匹配 code=6 或包含 failure
        if (state.includes('failure')) {
            return 'FAILURE';
        }
    }

    return 'UNKNOWN';
};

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
const getState = state => {
    if (!state) return '';

    if (state.includes('success')) {
        return 'success';
    } else if (state.includes('failure')) {
        return 'failure';
    } else if (state.includes('running')) {
        return 'running';
    }

    return '';
};
/**
 * 获取状态显示文本
 * @param {String} state - 状态字符串
 * @returns {String} 显示文本
 */
const getStateDisplayText = state => {
    if (!state) return '未知';

    if (state.includes('success')) {
        return '成功';
    } else if (state.includes('failure')) {
        return '失败';
    } else if (state.includes('running')) {
        return '运行中';
    }

    return '未知';
};

/**
 * 检查是否有运行中的任务
 * @returns {Boolean} 是否有运行中的任务
 */
const hasRunningTasks = computed(() => {
    return tableData.value.some(item => {
        const state = item.state || '';
        return state.includes('running');
    });
});
const currentState = ref(null);
/**
 * 获取执行记录列表
 */
const fetchExecutionRecords = async () => {
    loading.value = true;
    try {
        // 检查是否有planUnid
        const planUnid = currentViewItem.value?.devPlanPlanUnid || currentViewItem.value?.planUnid;

        const data = {
            actionCode: 'queryTaskPage',
            params: {
                devPlanPlanUnid: planUnid,
                pageNo: pagination.pageNo,
                pageSize: pagination.pageSize,
                // 筛选条件
                stateType: filterForm.stateType || undefined,
                startDate: filterForm.startDate || undefined,
                endDate: filterForm.endDate || undefined,
            },
        };

        const response = await reply(data);
        if (response.data && response.code === 200) {
            const result = response.data;
            // 修复数据路径映射
            const records = result.page?.totalList || result.records || [];
            const total = result.page?.total || result.total || 0;

            tableData.value = records.map((item, index) => ({
                ...item,
                index: (pagination.pageNo - 1) * pagination.pageSize + index + 1,
                // 映射字段名以匹配表格显示
                startTime: item.startTime,
                endTime: item.endTime,
                duration: item.duration,
                stateType: getStateType(item.state),
                executionMethod: item.commandType || '未知',
            }));
            currentState.value = tableData.value[0]?.state;
            pagination.total = total;

            // 根据任务状态决定是否继续自动刷新
            updateAutoRefresh();

            // 更新问询界面中对应任务的状态
            updateCheckDetailTaskState();
            // 刷新执行记录后，更新消息（调用 updateMessageApi）
            if (currentMessageId.value && currentViewItem.value) {
                await updateMessageApi();
            }
        }
    } catch (error) {
        console.error('获取执行记录失败:', error);
    } finally {
        loading.value = false;
    }
};

/**
 * @description 刷新问询界面的任务列表数据（更新任务状态）
 */
const refreshCheckDetailList = async () => {
    // 获取当前消息ID
    const messageId = currentMessageId.value;
    if (!messageId) return;

    // 检查是否存在对应的列表数据
    if (!checkDetailListMap.value.has(messageId)) return;

    const checkDetailList = checkDetailListMap.value.get(messageId);
    if (!checkDetailList || checkDetailList.length === 0) return;

    // 获取当前任务的 planUnid
    const planUnid = currentViewItem.value?.devPlanPlanUnid || currentViewItem.value?.planUnid;
    if (!planUnid) return;

    try {
        // 查询该任务的最新执行记录状态
        const queryData = {
            actionCode: 'queryTaskPage',
            params: {
                devPlanPlanUnid: planUnid,
                pageNo: 1,
                pageSize: 1, // 只查询最新的一条
            },
        };

        const response = await reply(queryData);
        if (response.code === 200 && response.data) {
            const result = response.data;
            const records = result.page?.totalList || result.records || [];

            // 获取最新的执行记录状态
            const latestState = records.length > 0 ? records[0].state : null;

            // 更新 checkDetailListMap 中对应任务的状态
            const taskId = currentViewItem.value?.id;
            if (taskId && latestState !== null) {
                const updatedList = checkDetailList.map(item => {
                    if (item.id === taskId || item.planUnid === planUnid) {
                        return {
                            ...item,
                            state: latestState,
                        };
                    }
                    return item;
                });

                updateCheckDetailList(messageId, updatedList);
            }
        }
    } catch (error) {
        console.error('刷新问询界面数据失败:', error);
    }
};

/**
 * @description 更新问询界面中对应任务的状态（基于当前执行记录列表）
 */
const updateCheckDetailTaskState = () => {
    // 获取当前消息ID
    const messageId = currentMessageId.value;
    if (!messageId) return;

    // 检查是否存在对应的列表数据
    if (!checkDetailListMap.value.has(messageId)) return;

    const checkDetailList = checkDetailListMap.value.get(messageId);
    if (!checkDetailList || checkDetailList.length === 0) return;

    // 获取当前任务的 planUnid
    const planUnid = currentViewItem.value?.devPlanPlanUnid || currentViewItem.value?.planUnid;
    if (!planUnid) return;

    // 从执行记录列表中获取最新状态（按时间排序，取最新的）
    if (tableData.value.length > 0) {
        // 按开始时间排序，获取最新的执行记录
        const sortedRecords = [...tableData.value].sort((a, b) => {
            const timeA = new Date(a.startTime || 0).getTime();
            const timeB = new Date(b.startTime || 0).getTime();
            return timeB - timeA;
        });

        const latestState = sortedRecords[0]?.state || null;

        if (latestState !== null) {
            // 更新 checkDetailListMap 中对应任务的状态
            const taskId = currentViewItem.value?.id;
            const updatedList = checkDetailList.map(item => {
                if (item.id === taskId || item.planUnid === planUnid) {
                    return {
                        ...item,
                        state: latestState,
                        planUnid: planUnid,
                    };
                }
                return item;
            });

            updateCheckDetailList(messageId, updatedList);
        }
    } else {
        // 如果没有执行记录，将状态设置为空或默认值
        const taskId = currentViewItem.value?.id;
        const updatedList = checkDetailList.map(item => {
            if (item.id === taskId || item.planUnid === planUnid) {
                return {
                    ...item,
                    state: '', // 或设置为其他默认值
                };
            }
            return item;
        });

        updateCheckDetailList(messageId, updatedList);
    }
};

/**
 * 获取任务实例日志
 * @param {Object} row - 任务实例数据
 */
const getTaskInstanceLog = async row => {
    try {
        console.log('getTaskInstanceLog', row);
        const data = {
            actionCode: 'taskInstanceLog',
            params: {
                id: row.id,
                limit: '1000',
                devPlanPlanUnid: currentViewItem.value.planUnid,
            },
        };

        const response = await reply(data);
        console.log('getTaskInstanceLog', response);
        if (response.code === 200) {
            return response.data.logVOR;
        } else {
            ElMessage.error(response.data?.message || '获取日志失败');
            return '';
        }
    } catch (error) {
        ElMessage.error('获取日志失败');
        console.error('获取日志失败:', error);
        return '';
    }
};

/**
 * 删除任务实例
 * @param {Object} row - 任务实例数据
 */
const deleteTask = async row => {
    console.log('deleteTask', row);
    try {
        const data = {
            actionCode: 'deleteTaskById',
            params: {
                id: row.id,
                devPlanPlanUnid: currentViewItem.value.planUnid,
            },
        };

        const response = await reply(data);
        if (response.data && response.code === 200) {
            ElMessage.success('删除成功');
            await fetchExecutionRecords();
            // 刷新问询界面数据
            await refreshCheckDetailList();
        } else {
            ElMessage.error(response.data?.message || '删除失败');
        }
    } catch (error) {
        ElMessage.error('删除失败');
    }
};

/**
 * 处理表格选择变化
 * @param {Array} selection - 选中的行
 */
const handleSelectionChange = selection => {
    selectedRows.value = selection;
};

/**
 * 查看日志
 * @param {Object} row - 行数据
 */
const handleViewLog = async row => {
    logDialogVisible.value = true;
    logContent.value = '加载中...';
    const log = await getTaskInstanceLog(row);
    logContent.value = log;
};

/**
 * 删除单条记录
 * @param {Object} row - 行数据
 */
const handleDelete = async row => {
    console.log(currentState.value, '123');
    if (getState(currentState.value) === 'running') {
        ElMessage.error('任务正在执行中，请等待执行完毕后再删除');
        return;
    }
    try {
        await ElMessageBox.confirm(`确定要删除这条执行记录吗？`, '确认删除', {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning',
        });
        await deleteTask(row);
    } catch (error) {
        // 用户取消删除
    }
};

/**
 * 批量删除
 */
const handleBatchDelete = async () => {
    if (selectedRows.value.length === 0) {
        ElMessage.warning('请选择要删除的记录');
        return;
    }

    if (selectedRows.value.length !== 0) {
        if (getState(currentState.value) === 'running') {
            ElMessage.error('请先停止正在执行的任务');
            return;
        }
    }

    try {
        await ElMessageBox.confirm(`确定要删除选中的 ${selectedRows.value.length} 条执行记录吗？`, '确认删除', {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning',
        });
        console.log('selectedRows.value', selectedRows.value);
        // 批量删除 - 使用逗号分隔的ID字符串
        const ids = selectedRows.value.map(row => row.id).join(',');

        const data = {
            actionCode: 'deleteTaskById',
            params: {
                id: ids,
                devPlanPlanUnid: currentViewItem.value.planUnid,
            },
        };

        console.log('批量删除参数:', data);

        const response = await reply(data);
        if (response.code === 200) {
            ElMessage.success('批量删除成功');
            fetchExecutionRecords();
            // 刷新问询界面数据
            refreshCheckDetailList();
        } else {
            ElMessage.error(response.data?.message);
        }

        selectedRows.value = [];
    } catch (error) {}
};

/**
 * 处理页面大小变化
 * @param {Number} size - 页面大小
 */
const handleSizeChange = size => {
    pagination.pageSize = size;
    pagination.pageNo = 1;
    fetchExecutionRecords();
};

/**
 * 处理当前页变化
 * @param {Number} page - 当前页
 */
const handleCurrentChange = page => {
    pagination.pageNo = page;
    fetchExecutionRecords();
};

/**
 * 关闭日志对话框
 */
const handleLogDialogClose = () => {
    logDialogVisible.value = false;
    logContent.value = '';
};

/**
 * 启动自动刷新
 */
const startAutoRefresh = () => {
    // 如果已经有定时器，先清除
    stopAutoRefresh();

    // 创建新的定时器
    refreshTimer.value = setInterval(async () => {
        // 只有在有运行中的任务时才刷新
        if (hasRunningTasks.value) {
            await fetchExecutionRecords();
        } else {
            // 如果没有运行中的任务，停止自动刷新
            stopAutoRefresh();
        }
    }, refreshInterval);
};

/**
 * 停止自动刷新
 */
const stopAutoRefresh = () => {
    if (refreshTimer.value) {
        clearInterval(refreshTimer.value);
        refreshTimer.value = null;
    }
};
const updateMessageApi = async () => {
    const currentDialogueId = useSessionStore().dialogueId;
    if (!currentMessageId.value || !currentDialogueId) return;

    const data = {
        messageId: currentMessageId.value,
        actionCode: 'CheckDetail',
        params: {
            data: {
                ...currentViewItem.value,
                state: getState(currentState.value),
                taskTableConfig: currentViewItem.value.tableConfigList[0] ?? {},
            },
        },
    };

    try {
        const response = await updateMessage(data);
    } catch (error) {
        console.error('updateMessageApi 失败', error);
    }
};
/**
 * 更新自动刷新状态
 * 根据当前是否有运行中的任务来决定是否继续自动刷新
 */
const updateAutoRefresh = () => {
    if (hasRunningTasks.value) {
        // 如果有运行中的任务，启动或继续自动刷新
        if (!refreshTimer.value) {
            startAutoRefresh();
        }
    } else {
        // 如果没有运行中的任务，停止自动刷新
        stopAutoRefresh();
    }
};

// 监听 currentViewItem 变化，当有值时获取数据
watch(
    () => currentViewItem.value,
    newValue => {
        if (newValue) {
            fetchExecutionRecords();
        } else {
            // 如果没有数据，停止自动刷新
            stopAutoRefresh();
        }
    },
    { immediate: true, deep: true }
);

// 监听任务状态变化，自动更新刷新状态
watch(
    () => hasRunningTasks.value,
    hasRunning => {
        if (hasRunning) {
            // 如果有运行中的任务，启动自动刷新
            startAutoRefresh();
        } else {
            // 如果没有运行中的任务，停止自动刷新
            stopAutoRefresh();
        }
    }
);

// 组件挂载时，如果有运行中的任务，启动自动刷新
onMounted(() => {
    // 初始加载后，检查是否有运行中的任务
    if (currentViewItem.value && tableData.value.length > 0) {
        updateAutoRefresh();
    }
});

// 组件卸载时，清理定时器
onUnmounted(() => {
    stopAutoRefresh();
});

// 暴露方法供父组件调用
defineExpose({
    fetchExecutionRecords,
    startAutoRefresh,
    stopAutoRefresh,
});
</script>

<style scoped lang="scss">
.execution-records {
    background: #f8f9fa;
    min-height: 100vh;
    padding: 0;

    // 紧凑模式样式
    &.compact {
        background: transparent;
        min-height: auto;
        padding: 0;

        .filter-section {
            padding: 16px;
            margin-bottom: 16px;
        }

        .action-section {
            margin-bottom: 12px;
        }

        .pagination-section {
            margin-top: 16px;
        }
    }

    .filter-section {
        background: #fff;
        padding: 16px 20px;
        border-radius: 8px;
        margin-bottom: 16px;
        box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
        border: 1px solid #e9ecef;

        .filter-row {
            display: flex;
            align-items: center;
            gap: 16px;
            flex-wrap: wrap;

            .filter-item {
                display: flex;
                align-items: center;
                gap: 8px;

                .filter-label {
                    font-size: 13px;
                    color: #495057;
                    font-weight: 600;
                    white-space: nowrap;
                    min-width: 60px;
                }

                .filter-select {
                    width: 140px;
                    height: 32px;
                }

                .filter-date {
                    width: 280px;
                    height: 32px;
                }
            }

            .filter-buttons {
                display: flex;
                align-items: center;
                gap: 8px;
                margin-left: auto;

                .el-button {
                    height: 32px;
                    padding: 6px 16px;
                    font-size: 13px;
                    font-weight: 500;
                    border-radius: 6px;
                    min-width: 70px;
                    transition: all 0.2s ease;

                    &.el-button--primary {
                        background: #007bff;
                        border-color: #007bff;

                        &:hover {
                            background: #0056b3;
                            border-color: #0056b3;
                        }
                    }

                    &:not(.el-button--primary) {
                        background: #fff;
                        border-color: #dee2e6;
                        color: #6c757d;

                        &:hover {
                            background: #f8f9fa;
                            border-color: #adb5bd;
                        }
                    }
                }
            }
        }
    }

    .action-section {
        margin-bottom: 16px;
        display: flex;
        align-items: center;

        .el-button {
            height: 32px;
            padding: 6px 16px;
            font-size: 13px;
            font-weight: 500;
            border-radius: 6px;
            transition: all 0.2s ease;

            &.el-button--danger {
                background: #dc3545;
                border-color: #dc3545;

                &:hover:not(:disabled) {
                    background: #c82333;
                    border-color: #bd2130;
                }

                &:disabled {
                    background: #f8f9fa;
                    border-color: #dee2e6;
                    color: #6c757d;
                    cursor: not-allowed;
                }
            }
        }
    }

    .table-container {
        background: #fff;
        border-radius: 8px;
        overflow: hidden;
        box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
        border: 1px solid #e9ecef;
        margin-bottom: 16px;

        :deep(.el-table) {
            border: none;

            .el-table__header {
                background: #f8f9fa;

                th {
                    background: #f8f9fa !important;
                    color: #495057;
                    font-weight: 600;
                    font-size: 13px;
                    border-bottom: 2px solid #dee2e6;
                    padding: 12px 8px;
                }
            }

            .el-table__body {
                tr {
                    transition: background-color 0.2s ease;

                    &:hover {
                        background-color: #f8f9fa;
                    }

                    td {
                        border-bottom: 1px solid #f1f3f4;
                        padding: 12px 8px;
                        color: #495057;
                        font-size: 13px;
                    }
                }
            }

            .el-table__empty-block {
                background: #fff;
                padding: 40px 0;

                .el-table__empty-text {
                    color: #6c757d;
                    font-size: 14px;
                }
            }
        }
    }

    .pagination-section {
        background: #fff;
        padding: 16px 20px;
        border-radius: 8px;
        box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
        border: 1px solid #e9ecef;
        display: flex;
        justify-content: center;

        :deep(.el-pagination) {
            .el-pagination__total,
            .el-pagination__sizes,
            .el-pagination__jump {
                color: #495057;
                font-weight: 500;
                font-size: 13px;
            }

            .btn-next,
            .btn-prev {
                background: #fff;
                border: 1px solid #dee2e6;
                color: #495057;
                border-radius: 4px;
                height: 32px;
                width: 32px;
                transition: all 0.2s ease;

                &:hover:not(.disabled) {
                    color: #007bff;
                    border-color: #007bff;
                }

                &.disabled {
                    color: #adb5bd;
                    cursor: not-allowed;
                }
            }

            .el-pager li {
                background: #fff;
                border: 1px solid #dee2e6;
                color: #495057;
                border-radius: 4px;
                margin: 0 2px;
                height: 32px;
                min-width: 32px;
                transition: all 0.2s ease;

                &:hover {
                    color: #007bff;
                    border-color: #007bff;
                }

                &.is-active {
                    background: #007bff;
                    color: #fff;
                    border-color: #007bff;
                }
            }

            .el-pagination__sizes {
                .el-select {
                    .el-input__inner {
                        height: 32px;
                        border-radius: 4px;
                        border-color: #dee2e6;
                    }
                }
            }

            .el-pagination__jump {
                .el-input__inner {
                    height: 32px;
                    border-radius: 4px;
                    border-color: #dee2e6;
                }
            }
        }
    }

    .log-content {
        max-height: 400px;
        overflow-y: auto;
        background: #f8f9fa;
        padding: 20px;
        border-radius: 6px;
        border: 1px solid #e9ecef;

        pre {
            margin: 0;
            white-space: pre-wrap;
            word-wrap: break-word;
            font-family: 'SF Mono', 'Monaco', 'Inconsolata', 'Roboto Mono', monospace;
            font-size: 12px;
            line-height: 1.6;
            color: #495057;
        }
    }

    // 表格操作按钮样式优化
    :deep(.el-table) {
        .el-button--text {
            padding: 4px 8px;
            font-size: 12px;
            border-radius: 4px;
            font-weight: 500;
            transition: all 0.2s ease;

            &.el-button--primary {
                color: #007bff;

                &:hover {
                    background: #e3f2fd;
                    color: #0056b3;
                }
            }

            &.el-button--danger {
                color: #dc3545;

                &:hover {
                    background: #f8d7da;
                    color: #c82333;
                }
            }
        }
    }

    // 标签样式优化
    :deep(.el-tag) {
        border-radius: 4px;
        font-weight: 500;
        font-size: 12px;
        padding: 4px 8px;
        border: none;

        &.el-tag--success {
            background: #d4edda;
            color: #155724;
        }

        &.el-tag--danger {
            background: #f8d7da;
            color: #721c24;
        }

        &.el-tag--warning {
            background: #fff3cd;
            color: #856404;
        }

        &.el-tag--info {
            background: #d1ecf1;
            color: #0c5460;
        }
    }

    // 响应式设计
    @media (max-width: 768px) {
        .filter-section {
            .filter-row {
                flex-direction: column;
                align-items: stretch;
                gap: 12px;

                .filter-item {
                    justify-content: space-between;
                }

                .filter-buttons {
                    margin-left: 0;
                    justify-content: center;
                }
            }
        }
    }
}
</style>
