<template>
    <div class="preview-task-container" :class="{ readonly: internalReadonly }">
        <el-form :model="formDataRef" label-width="100px" class="task-form" label-position="left">
            <!-- 数据源配置组件 -->
            <DataSourceConfig
                v-model="formDataRef"
                :readonly="internalReadonly"
                :source-database-list="sourceDatabaseList"
                :target-database-list="targetDatabaseList"
            />

            <!-- 待采集的表 -->
            <div class="section-block">
                <div class="section-title">
                    <span>待采集的表</span>
                    <el-button
                        v-if="!internalReadonly"
                        type="primary"
                        plain
                        size="small"
                        class="add-button"
                        @click="showSourceTableDialog"
                    >
                        修改
                    </el-button>
                </div>

                <div class="table-search" v-if="!internalReadonly">
                    <el-input placeholder="搜索表" v-model="tableSearch" prefix-icon="Search"></el-input>
                </div>
                <!-- 源表选择弹窗 -->
                <el-dialog
                    v-model="sourceTableDialogVisible"
                    title="源表选择"
                    width="80%"
                    :close-on-click-modal="false"
                >
                    <div class="dialog-content">
                        <!-- 左侧待选择表 -->
                        <div class="source-tables">
                            <div class="search-box">
                                <el-input
                                    placeholder="请输入表名称"
                                    prefix-icon="Search"
                                    v-model="sourceTableSearch"
                                ></el-input>
                            </div>
                            <div class="table-list">
                                <el-radio-group v-model="checkedSourceTables" @change="handleSourceTableChange">
                                    <el-radio v-for="item in filteredSourceTables" :key="item.id" :label="item.id">
                                        {{ item.name }}
                                    </el-radio>
                                </el-radio-group>
                            </div>
                            <div class="pagination">
                                <el-button icon="ArrowLeft" circle></el-button>
                                <el-button icon="ArrowRight" circle></el-button>
                            </div>
                        </div>
                    </div>
                    <template #footer>
                        <span class="dialog-footer">
                            <el-button @click="sourceTableDialogVisible = false">取消</el-button>
                            <el-button type="primary" @click="confirmSelectTables">确定</el-button>
                        </span>
                    </template>
                </el-dialog>
                <div class="tables-list">
                    <div v-if="selectedTables.length === 0" class="empty-tables">
                        <span class="empty-text">暂无数据表信息</span>
                    </div>
                    <div
                        class="table-item"
                        v-for="table in selectedTables"
                        :key="table.id"
                        :class="{ 'table-disabled': !isTableEditable(table.id) }"
                    >
                        <div class="table-name">
                            <span class="doc-icon"></span>
                            <span>{{ table.name }}</span>
                        </div>
                        <div class="table-actions">
                            <el-button
                                type="text"
                                class="action-btn preview"
                                :disabled="!isTableEditable(table.id)"
                                @click="handlePreview(table.id)"
                            >
                                预览
                            </el-button>
                            <el-button
                                v-if="!internalReadonly"
                                type="text"
                                class="action-btn delete"
                                @click="removeTable(table.id)"
                            >
                                删除
                            </el-button>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 任务配置组件 -->
            <TaskConfigForm
                v-model="formDataRef"
                :readonly="internalReadonly"
                :target-table-list="targetTableList"
                :source-table-column="sourceTableColumn"
            />
            <!-- 执行记录区域 -->
            <div class="section-block execution-records-section">
                <div class="section-title">
                    <span>执行记录</span>
                </div>
                <div class="execution-records-container">
                    <ExecutionRecords ref="executionRecordsRef" :show-header="false" :compact="true" />
                </div>
            </div>
            <!-- 操作按钮 -->
            <ActionButtons :show="showActionButtons" :buttons="actionButtons" @button-click="handleActionButtonClick" />
        </el-form>
    </div>
</template>

<script setup>
import ExecutionRecords from '@/components/chat/dialogue/components/DataCollection/ExecutionRecords.vue';
import ActionButtons from '@/components/chat/dialogue/common/ActionButtons.vue';

import { computed, onMounted, ref, watch } from 'vue';
import { getColumns, getTables, selectDictByDB as selectDataBaseDict } from '@/api/chat/dialogue/data-cpn-util-api';
import { getDictionary } from '@/api/system/dict';
import { ElMessage } from 'element-plus';
import TaskConfigForm from './TaskConfigForm.vue';
import DataSourceConfig from './DataSourceConfig.vue';
import {
    previewData,
    checkDetailListMap,
    updatePreviewData,
    currentMessageId,
    updateCheckDetailList,
    currentViewItem,
} from '@/components/chat/dialogue/components/DataCatalog/righStore';
import { useEditButtonManager } from '@/components/chat/dialogue/components/DataCatalog/useEditButtonManager';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';

defineOptions({
    name: 'Previewcj',
});

import { replySync } from '@/api/chat/dialogue/index.js';

// 使用编辑按钮管理器
const editButtonManager = useEditButtonManager();
const { setRightPanel } = useRightPanelStore();

/**
 * 组件属性定义
 */
const props = defineProps({
    /**
     * 采集任务数据
     */
    data: {
        type: Object,
        default: () => ({}),
    },
    /**
     * 是否只读模式
     */
    readonly: {
        type: Boolean,
        default: true,
    },
});

/**
 * 组件事件定义
 */
// const emit = defineEmits(['update', 'cancel']);

// 表单数据
const formDataRef = ref({});

// 表搜索
const tableSearch = ref('');
const selectedTables = ref([]);
const sourceTableDialogVisible = ref(false);
const checkedSourceTables = ref('');
const sourceTableSearch = ref('');
const sourceDatabaseList = ref([]);
const targetDatabaseList = ref([]);
const originSourceTableList = ref([]);
const sourceTableList = ref([]);
const originTargetTableList = ref([]);
const targetTableList = ref([]);
const selectedSourceDatabase = ref({});
const sourceTableColumn = ref([]);
// 内部管理的只读状态，统一管理编辑/只读状态
const internalReadonly = ref(props.readonly);

// 执行记录组件引用
const executionRecordsRef = ref(null);

// 监听外部 readonly 变化
watch(
    () => props.readonly,
    newVal => {
        internalReadonly.value = newVal;
    },
    { immediate: true }
);

/**
 * 是否显示操作按钮
 * 只有在非只读模式时才显示
 */
const showActionButtons = computed(() => !internalReadonly.value);

/**
 * @description 操作按钮配置
 */
const actionButtons = computed(() => [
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
 * 过滤后的源表
 */
const filteredSourceTables = computed(() => {
    if (!sourceTableSearch.value) return sourceTableList.value;
    return sourceTableList.value.filter(table =>
        table.name.toLowerCase().includes(sourceTableSearch.value.toLowerCase())
    );
});

/**
 * 判断表是否可编辑（是否在可修改的源表列表中）
 * @param {string} tableId - 表的ID
 * @returns {boolean} 如果表在sourceTableList中则返回true，否则返回false
 */
const isTableEditable = tableId => {
    if (!tableId || !sourceTableList.value || sourceTableList.value.length === 0) {
        return false;
    }
    return sourceTableList.value.some(table => table.id === tableId);
};

/**
 * 同步 tableConfigList 中的表信息到 selectedTables
 * 确保始终显示 tableConfigList 中的表，即使不在可修改列表中
 */
const syncTableFromTaskConfig = () => {
    const config = getTaskTableConfig(props.data);

    if (!config?.sourceTableName) return;

    const tableId = config.sourceTableName;
    // 尝试在可修改列表中找到表，获取完整显示名称
    const foundTable = originSourceTableList.value.find(t => t.name === tableId);
    if (foundTable) {
        // 如果表在可修改列表中，使用完整的显示名称
        selectedTables.value = [
            {
                id: foundTable.name,
                name: foundTable.comment ? `${foundTable.comment}(${foundTable.name})` : foundTable.name,
            },
        ];
    } else if (selectedTables.value.length === 0 || selectedTables.value[0].id !== tableId) {
        // 如果表不在可修改列表中，仍然显示，但使用表名作为显示名称
        selectedTables.value = [
            {
                id: tableId,
                name: tableId,
            },
        ];
    }
};

/**
 * 获取 tableConfigList 配置对象
 * 支持数组格式和对象格式
 * 同时支持 taskTableConfig 和 tableConfigList 两种字段名
 * @param {Object} item - 数据项对象
 * @returns {Object} 配置对象
 */
const getTaskTableConfig = item => {
    if (!item) return {};
    // 优先使用 taskTableConfig，如果没有则使用 tableConfigList
    const tableConfig = item.taskTableConfig || item.tableConfigList;
    if (!tableConfig) return {};
    // 如果是数组，取第一个元素
    if (Array.isArray(tableConfig)) {
        return tableConfig[0] || {};
    }
    // 如果是对象，直接返回
    if (typeof tableConfig === 'object') {
        return tableConfig;
    }
    return {};
};

/**
 * 数据转换：将 item 数据转换为表单数据
 */
const transformItemToFormData = item => {
    const config = getTaskTableConfig(item);

    // 处理采集方式的值转换
    // 优先使用 tableConfigList 中的 swapType 字段
    let swapType = config.swapType || item.swapType || '1';

    // // 如果 swapType 是字符串形式，转换为数字
    // if (swapType === 'all' || swapType === 'full') {
    //     swapType = '1';
    // } else if (swapType === 'increment' || swapType === 'incremental') {
    //     swapType = '2';
    // }

    return {
        taskName: item.taskName || '',
        sourceDatabase: item.sourceDatabaseUnid || '',
        targetDatabase: item.targetDatabaseUnid || '',
        swapType: swapType,
        targetTable: config.targetTableName || '',
        // 添加 incrementType 字段转换
        incrementType: config.incrementType || item.incrementType || '',
        sourceIncrementField: config.sourceIncrementField || item.sourceIncrementField || '',
        pendingMark: item.pendingMark || '',
        completedMark: item.completedMark || '',
    };
};

/**
 * 获取字典数据（带默认值）
 * @param {string} code - 字典代码
 * @param {Array} defaultOptions - 默认选项
 * @returns {Promise<Array>} 字典选项数组
 */
const fetchDictionary = async (code, defaultOptions) => {
    try {
        const res = await getDictionary({ code });
        if (res.data && res.data.length > 0) {
            return res.data.map(item => ({
                dictKey: item.dictKey,
                dictValue: item.dictValue,
            }));
        }
    } catch (error) {
        // 静默处理错误，使用默认值
    }
    return defaultOptions;
};

/**
 * 获取数据库字典
 * @param {string} dbType - 数据库类型
 * @returns {Promise<Array>} 数据库列表
 */
const fetchDatabaseDict = async dbType => {
    try {
        const res = await selectDataBaseDict({ dbType, state: 1 });
        return res.data.data || [];
    } catch (error) {
        return [];
    }
};

/**
 * 获取字典列表
 */
const getDictList = async () => {
    // 并行获取所有字典数据
    const [sourceDbList, targetDbList, collectTypeOpts, incrementTypeOpts] = await Promise.all([
        fetchDatabaseDict('1'),
        fetchDatabaseDict('2'),
        fetchDictionary('aggregationWay', [
            { dictKey: '1', dictValue: '全量' },
            { dictKey: '2', dictValue: '增量' },
        ]),
        fetchDictionary('incremental_mechanism', [
            { dictKey: '1', dictValue: '按时间增量' },
            { dictKey: '2', dictValue: '按标识增量' },
        ]),
    ]);

    sourceDatabaseList.value = sourceDbList;
    targetDatabaseList.value = targetDbList;

    // 确保在数据库列表加载完成后再获取表列表
    if (formDataRef.value.sourceDatabase) {
        getSourceTableList();
    }
    if (formDataRef.value.targetDatabase) {
        getTargetTableList();
    }
};

/**
 * 转换表数据格式
 * @param {Array} tables - 原始表数据
 * @returns {Array} 转换后的表数据
 */
const transformTableData = tables => {
    return tables.map(val => ({
        id: val.name,
        name: val.comment ? `${val.comment}(${val.name})` : val.name,
    }));
};

/**
 * 获取表列表（通用方法）
 * @param {string} databaseId - 数据库ID
 * @param {string} type - 类型：'source' | 'target'
 */
const fetchTableList = async (databaseId, type) => {
    if (!databaseId) return;

    try {
        const res = await getTables(databaseId);
        const result = res.data;
        if (result.success) {
            const transformedTables = transformTableData(result.data);
            if (type === 'source') {
                originSourceTableList.value = result.data;
                sourceTableList.value = transformedTables;
                syncTableFromTaskConfig();
                getColumnList();
            } else {
                originTargetTableList.value = result.data;
                targetTableList.value = transformedTables;
            }
        }
    } catch (error) {
        // 静默处理错误
    }
};

/**
 * 获取源表列表
 */
const getSourceTableList = () => {
    const sourceDatabase = sourceDatabaseList.value.find(option => option.id === formDataRef.value.sourceDatabase);
    if (sourceDatabase) {
        selectedSourceDatabase.value = sourceDatabase;
        fetchTableList(sourceDatabase.id, 'source');
    }
};

/**
 * 获取目标表列表
 */
const getTargetTableList = () => {
    const targetDatabase = targetDatabaseList.value.find(option => option.id === formDataRef.value.targetDatabase);
    if (targetDatabase) {
        fetchTableList(targetDatabase.id, 'target');
    }
};

/**
 * 获取源表字段列表
 */
const getColumnList = async () => {
    const sourceDatabase = sourceDatabaseList.value.find(option => option.id === formDataRef.value.sourceDatabase);
    if (!sourceDatabase || selectedTables.value.length === 0) return;

    try {
        const res = await getColumns(sourceDatabase.id, selectedTables.value[0].id);
        const result = res.data;
        if (result.success) {
            sourceTableColumn.value = result.data.map(val => ({
                name: val.name,
                comment: val.comment,
            }));
        }
    } catch (error) {
        // 静默处理错误
    }
};

/**
 * 处理预览源表按钮点击事件
 */
const handlePreview = async item => {
    // 确保在只读模式下也能正确获取数据源信息
    if (!selectedSourceDatabase.value.id && formDataRef.value.sourceDatabase) {
        const sourceDatabase = sourceDatabaseList.value.find(option => option.id === formDataRef.value.sourceDatabase);
        selectedSourceDatabase.value = sourceDatabase || {};
    }
    const data = {
        actionCode: 'tablePreview',
        params: {
            tableName: item,
            databaseId: selectedSourceDatabase.value.id,
        },
    };

    // 使用 replySync 来正确处理回调
    try {
        const res = await replySync(data);
        if (res.data.code === 200) {
            previewTable(res.data);
        } else {
            ElMessage.error('预览失败: ' + (res.data.message || '未知错误'));
        }
    } catch (error) {
        ElMessage.error('预览失败: ' + (error.message || '未知错误'));
    }
};

/**
 * 预览表数据
 */
const previewTable = result => {
    if (!result.data || result.data.columns.length === 0) {
        ElMessage.error('当前数据表无字段');
        return;
    }
    let tableRow = result.data.columns;
    let tableData = result.data.rowData;

    // 打开数据预览面板
    setRightPanel('policiesYwb', {
        title: '数据表预览',
        rowData: {
            tableRow: tableRow,
            tableData: tableData,
        },
        icons: [
            {
                name: 'fanhui',
                tooltip: '返回',
                handler: backToTask,
            },
        ],
    });
};

/**
 * 返回任务编辑页面
 */
const backToTask = () => {
    // 使用编辑按钮管理器创建面板配置，第三个参数为false表示不显示编辑按钮
    const panelConfig = editButtonManager.createPanelConfig(props.data, internalReadonly.value, false, 'aggregation');
    setRightPanel('Previewcj', panelConfig);
};

/**
 * 监听来源数据源变更，触发源表列表更新
 */
watch(
    () => formDataRef.value.sourceDatabase,
    () => {
        if (formDataRef.value.sourceDatabase) {
            getSourceTableList();
        }
    }
);

/**
 * 监听目标数据源变更，触发目标表列表更新
 */
watch(
    () => formDataRef.value.targetDatabase,
    () => {
        if (formDataRef.value.targetDatabase) {
            getTargetTableList();
        }
    }
);

/**
 * 显示源表选择弹窗
 */
const showSourceTableDialog = () => {
    checkedSourceTables.value = selectedTables.value[0]?.id || '';
    sourceTableDialogVisible.value = true;
};

/**
 * 确认选择表格
 */
const confirmSelectTables = () => {
    if (checkedSourceTables.value) {
        selectedTables.value = [sourceTableList.value.find(item => item.id === checkedSourceTables.value)];
        getColumnList();
    }
    sourceTableDialogVisible.value = false;
};

/**
 * 删除表
 */
const removeTable = id => {
    selectedTables.value = selectedTables.value.filter(table => table.id !== id);
};

/**
 * @description 处理操作按钮点击事件
 * @param {Object} button - 按钮配置对象
 */
const handleActionButtonClick = button => {
    if (button.key === 'cancel') {
        handleCancel();
    } else if (button.key === 'confirm') {
        handleConfirm();
    }
};

/**
 * 处理取消
 */
const handleCancel = () => {
    // 恢复原始目标表列表
    targetTableList.value = [...originTargetTableList.value];

    // 切换回只读模式
    internalReadonly.value = true;

    // 使用编辑按钮管理器的取消处理
    editButtonManager.handleCancel('aggregation');
};

/**
 * 表单验证规则
 */
const validationRules = [
    { field: 'taskName', message: '请输入任务名称' },
    { field: 'sourceDatabase', message: '请选择来源数据源' },
    { field: 'targetDatabase', message: '请选择目标数据源' },
    { field: 'targetTable', message: '请选择目标表' },
];

/**
 * 验证表单
 * @returns {boolean} 验证是否通过
 */
const validateForm = () => {
    for (const rule of validationRules) {
        if (!formDataRef.value[rule.field]) {
            ElMessage.error(rule.message);
            return false;
        }
    }
    if (selectedTables.value.length === 0) {
        ElMessage.error('请选择源表');
        return false;
    }
    return true;
};

/**
 * 处理确认保存
 */
const handleConfirm = async () => {
    // 验证必填字段
    if (!validateForm()) {
        return;
    }
    console.log('updateData', props.data, formDataRef.value);

    // 构建更新数据，保持查询时的任务对象结构
    const updateData = {
        ...props.data,
        taskName: formDataRef.value.taskName,
        name: formDataRef.value.taskName,
        sourceDatabaseUnid: formDataRef.value.sourceDatabase,
        targetDatabaseUnid: formDataRef.value.targetDatabase,
        // 保持原有的字段结构
        taskTableConfig: [
            {
                ...getTaskTableConfig(props.data),
                sourceTableName: selectedTables.value[0]?.id,
                targetTableName: formDataRef.value.targetTable,
                swapType: formDataRef.value.swapType, // 采集方式映射到 swapType
                incrementType: formDataRef.value.incrementType,
                sourceIncrementField: formDataRef.value.sourceIncrementField,
                // 保持其他原有字段
                taskUnid: props.data.id,
                isConfig: 1,
            },
        ],
    };
    console.log('updateData', updateData);
    console.log('previewData.value', previewData.value);
    // 调用 API 保存
    previewData.value = updateData;
    // @description 通过 currentMessageId 找到对应的列表数据并更新
    console.log('previewData.value', currentMessageId.value, checkDetailListMap.value.has(currentMessageId.value));

    if (currentMessageId.value && checkDetailListMap.value.has(currentMessageId.value)) {
        const checkDetailList = checkDetailListMap.value.get(currentMessageId.value);
        const index = checkDetailList.findIndex(item => item.id === updateData.id);
        if (index !== -1) {
            const updatedList = checkDetailList.map(item => {
                if (item.id === updateData.id) {
                    return updateData;
                }
                return item;
            });
            updateCheckDetailList(currentMessageId.value, updatedList);
        }
    }

    const options = {
        actionCode: 'submitTaskVo',
        messageId: currentMessageId.value,
        msg: '创建表',
        params: { collectTaskVo: { tableConfigList: updateData.taskTableConfig, ...updateData } },
    };
    const { collectTaskVo } = await updatePreviewData(options);

    // 刷新执行记录（立即 + 重试，避免后端异步写入导致列表未及时更新）
    if (executionRecordsRef.value && executionRecordsRef.value.fetchExecutionRecords) {
        executionRecordsRef.value.fetchExecutionRecords();
        // 简单重试机制
        const retryTimes = 8; // 额外重试次数
        const intervalMs = 1000; // 间隔
        let tried = 0;
        const timer = setInterval(() => {
            tried += 1;
            if (executionRecordsRef.value && executionRecordsRef.value.fetchExecutionRecords) {
                executionRecordsRef.value.fetchExecutionRecords();
            }
            if (tried >= retryTimes) {
                clearInterval(timer);
            }
        }, intervalMs);
    }
    console.log('data', collectTaskVo);
    currentViewItem.value = collectTaskVo;

    // 确认后切换回只读模式
    internalReadonly.value = true;

    // 重新设置右侧面板，使用更新后的数据，显示编辑按钮
    const panelConfig = editButtonManager.createPanelConfig(updateData, true, true, 'aggregation');
    setRightPanel('Previewcj', panelConfig);
};

/**
 * 初始化表单数据
 * @param {Object} data - 任务数据
 */
const initFormData = data => {
    if (!data || Object.keys(data).length === 0) return;

    formDataRef.value = transformItemToFormData(data);

    // 设置已选择的表（先设置id，等getSourceTableList完成后会更新为完整格式）
    const config = getTaskTableConfig(data);
    if (config?.sourceTableName) {
        selectedTables.value = [
            {
                id: config.sourceTableName,
                name: config.sourceTableName, // 临时使用英文名，getSourceTableList完成后会更新
            },
        ];
    } else {
        selectedTables.value = [];
    }

    // 异步加载字典数据
    getDictList();
};

/**
 * 监听数据变化
 */
watch(
    () => props.data,
    newData => {
        initFormData(newData);
    },
    { immediate: true, deep: true }
);
</script>

<style scoped lang="scss">
.preview-task-container {
    padding: 20px;
    background-color: #f5f7fa;

    &.readonly {
        .el-input,
        .el-select {
            pointer-events: none;
        }
        .el-button {
            display: none;
        }
        // 预览按钮在只读模式下仍然可见
        .action-btn.preview {
            display: inline-block !important;
        }
    }

    .task-form {
        width: 100%;

        :deep(.el-form-item) {
            margin-bottom: 18px;

            .el-form-item__label {
                color: #606266;
                font-weight: normal;

                &::before {
                    color: #ef6820;
                }
            }

            .el-form-item__content {
                position: relative;

                .icon-edit {
                    position: absolute;
                    right: 0;
                    top: 0;
                    height: 32px;
                    color: #909399;
                }

                .el-select,
                .el-date-picker {
                    width: 100%;
                }
            }
        }

        .full-width-input {
            width: 100%;
        }
    }

    .section-block {
        background-color: #fff;
        border-radius: 4px;
        padding: 15px;
        margin-bottom: 20px;
        box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);

        .section-title {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 15px;
            font-weight: bold;

            .add-button {
                padding: 5px 10px;
                font-size: 12px;
            }
        }

        // 执行记录区域特殊样式
        &.execution-records-section {
            .execution-records-container {
                // 重置 ExecutionRecords 组件的样式，使其适应嵌入环境
                :deep(.execution-records) {
                    padding: 0;
                    background: transparent;
                    min-height: auto;

                    .page-header {
                        display: none; // 隐藏页面标题，因为已经有 section-title
                    }

                    .filter-section {
                        margin-bottom: 16px;
                        padding: 16px;
                        background: #f8f9fa;
                        border-radius: 6px;
                        border: 1px solid #e9ecef;
                    }

                    .action-bar {
                        margin-bottom: 12px;
                    }

                    .table-container {
                        border-radius: 6px;
                        overflow: hidden;
                    }

                    .pagination-container {
                        margin-top: 16px;
                        padding: 16px;
                        background: #f8f9fa;
                        border-radius: 6px;
                        border: 1px solid #e9ecef;
                    }
                }
            }
        }

        .table-search {
            margin-bottom: 15px;

            .el-input {
                width: 100%;
            }
        }

        .tables-list {
            .empty-tables {
                padding: 20px;
                text-align: center;
                color: #909399;
                font-size: 14px;

                .empty-text {
                    display: inline-block;
                }
            }

            .table-item {
                display: flex;
                justify-content: space-between;
                align-items: center;
                padding: 10px 0;
                border-bottom: 1px solid #ebeef5;

                .table-name {
                    display: flex;
                    align-items: center;
                    color: #1570ef;

                    .doc-icon {
                        display: inline-block;
                        width: 16px;
                        height: 16px;
                        margin-right: 6px;
                        background-color: #e6f1fc;
                        border-radius: 3px;
                        position: relative;

                        &:before {
                            content: '';
                            position: absolute;
                            width: 10px;
                            height: 2px;
                            background-color: #1570ef;
                            top: 7px;
                            left: 3px;
                        }
                    }
                }

                .table-actions {
                    display: flex;
                    .action-btn {
                        margin-left: 10px;
                        padding: 0;

                        &.config {
                            color: #16b364;
                        }

                        &.preview {
                            color: #1570ef;
                        }

                        &.delete {
                            color: #ef6820;
                        }
                    }
                }

                // 不可编辑的表项样式
                &.table-disabled {
                    opacity: 0.6;

                    .table-name {
                        color: #909399;

                        .doc-icon {
                            background-color: #f5f7fa;

                            &:before {
                                background-color: #909399;
                            }
                        }
                    }

                    .table-actions {
                        .action-btn {
                            &.preview {
                                color: #c0c4cc;
                                cursor: not-allowed;
                            }
                        }
                    }
                }
            }
        }
    }

    :deep(.action-buttons) {
        justify-content: center;
        margin-top: 30px;

        .el-button {
            padding: 10px 20px;
            min-width: 100px;
        }
    }
}

.dialog-content {
    display: flex;
    align-items: stretch;

    .source-tables,
    .selected-tables {
        flex: 1;
        border: 1px solid #ebeef5;
        border-radius: 4px;
        padding: 10px;
        margin: 0 10px;

        .table-section-header {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 10px;

            .count {
                color: #909399;
                font-size: 12px;
            }
        }

        .search-box {
            margin-bottom: 10px;
        }

        .table-list {
            height: 280px;
            overflow-y: auto;
            border: 1px solid #ebeef5;
            padding: 10px;
            display: flex;
            flex-direction: column;

            .el-checkbox {
                margin-bottom: 10px;
            }
        }

        .pagination {
            display: flex;
            justify-content: center;
            margin-top: 10px;
        }
    }
}
</style>
