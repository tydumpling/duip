<template>
    <div class="edit-task-container">
        <el-form :model="formDataRef" label-width="100px" class="task-form" label-position="left">
            <!-- 任务名称 -->
            <el-form-item label="任务名称:" required>
                <el-input
                    v-model="formDataRef.taskName"
                    placeholder="请输入任务名称"
                    class="full-width-input"
                ></el-input>
            </el-form-item>

            <!-- 数据源 -->
            <el-form-item label="来源数据源:" required>
                <el-select
                    v-model="formDataRef.sourceDatabase"
                    @change="getSourceTableList"
                    placeholder="请选择"
                    style="width: 100%"
                >
                    <el-option
                        v-for="item in sourceDatabaseList"
                        :key="item.id"
                        :label="item.name"
                        :value="item.id"
                        :show-overflow-tooltip="true"
                    ></el-option>
                </el-select>
            </el-form-item>

            <!-- 目标数据库 -->
            <el-form-item label="目标数据源:" required>
                <el-select
                    v-model="formDataRef.targetDatabase"
                    @change="getTargetTableList"
                    placeholder="请选择"
                    style="width: 100%"
                >
                    <el-option
                        v-for="item in targetDatabaseList"
                        :key="item.id"
                        :label="item.name"
                        :value="item.id"
                        :show-overflow-tooltip="true"
                    ></el-option>
                </el-select>
            </el-form-item>

            <!-- 待采集的表 -->
            <div class="section-block">
                <div class="section-title">
                    <span>待采集的表</span>
                    <el-button type="primary" plain size="small" class="add-button" @click="showSourceTableDialog">
                        修改
                    </el-button>
                </div>

                <div class="table-search">
                    <el-input placeholder="搜索表" v-model="tableSearch" prefix-icon="Search"></el-input>
                </div>

                <div class="tables-list">
                    <div class="table-item" v-for="table in selectedTables" :key="table.id">
                        <div class="table-name">
                            <span class="doc-icon"></span>
                            <el-tooltip
                                :content="table.name"
                                placement="top"
                                :disabled="!table.name || table.name.length <= 30"
                                popper-class="custom-tooltip"
                            >
                                <span class="table-name-text">{{ table.name }}</span>
                            </el-tooltip>
                        </div>
                        <div class="table-actions">
                            <el-button type="text" class="action-btn preview" @click="handlePreview(table.id)">
                                预览
                            </el-button>
                            <el-button type="text" class="action-btn delete" @click="removeTable(table.id)">
                                删除
                            </el-button>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 采集配置 -->
            <div class="section-block">
                <div class="section-title">
                    <span>采集配置</span>
                </div>

                <!-- 采集方式 -->
                <el-form-item label="采集方式:" required>
                    <div class="radio-group">
                        <el-radio
                            v-model="formDataRef.collectType"
                            v-for="option in formDataRef.collectTypeOptions"
                            :key="option.dictKey"
                            :label="option.dictKey"
                            @change="changeSwapType"
                            class="radio-item"
                        >
                            {{ option.dictValue }}
                        </el-radio>
                    </div>
                </el-form-item>

                <!-- 目标表 -->
                <el-form-item label="目标表:" required>
                    <el-select
                        v-model="formDataRef.targetTable"
                        @change="compareWarning"
                        placeholder="请选择"
                        style="width: 100%"
                    >
                        <el-option
                            v-for="item in targetTableList"
                            :key="item.id"
                            :label="item.name"
                            :value="item.id"
                            :show-overflow-tooltip="true"
                        ></el-option>
                    </el-select>
                </el-form-item>

                <!-- 增量模式下显示的字段 -->
                <template v-if="formDataRef.collectType === '2'">
                    <!-- 增量机制 -->
                    <el-form-item label="增量机制:" required>
                        <el-select
                            v-model="formDataRef.incrementType"
                            placeholder="按标识增量"
                            @change="changeIncrementType"
                            class="full-width-input"
                        >
                            <el-option
                                v-for="option in formDataRef.incrementTypeOptions"
                                :key="option.dictKey"
                                :label="option.dictValue"
                                :value="option.dictKey"
                            ></el-option>
                        </el-select>
                    </el-form-item>

                    <!-- 源表标识字段 -->
                    <el-form-item label="源表标识字段:">
                        <el-select
                            v-model="formDataRef.sourceIncrementField"
                            @change="changeSourceIncrementField"
                            placeholder="请选择"
                            class="full-width-input"
                        >
                            <el-option
                                v-for="option in sourceTableColumn"
                                :key="option.name"
                                :label="option.comment ? option.comment : option.name"
                                :value="option.name"
                            ></el-option>
                        </el-select>
                    </el-form-item>
                </template>

                <!-- 待采集标识 -->
                <el-form-item v-if="isShowAggMark" label="待采集标识:">
                    <el-input v-model="formDataRef.pendingMark" class="full-width-input"></el-input>
                </el-form-item>

                <!-- 已采集标识 -->
                <el-form-item v-if="isShowAggMark" label="已采集标识:">
                    <el-input v-model="formDataRef.completedMark" class="full-width-input"></el-input>
                </el-form-item>
            </div>
        </el-form>

        <!-- 操作按钮 -->
        <ActionButtons :buttons="actionButtons" @button-click="handleButtonClick" />

        <!-- 源表选择弹窗 -->
        <el-dialog v-model="sourceTableDialogVisible" title="源表选择" width="80%" :close-on-click-modal="false">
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
                            <el-radio v-for="item in filteredSourceTables" :key="item.id" :value="item.id">
                                <el-tooltip
                                    :content="item.name"
                                    placement="top"
                                    :disabled="!item.name || item.name.length <= 30"
                                    popper-class="custom-tooltip"
                                >
                                    <span class="radio-table-name">{{ item.name }}</span>
                                </el-tooltip>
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
    </div>
</template>

<script setup name="editCjrw">
import { computed, onMounted, ref, watch } from 'vue';
import { getColumns, getTables, selectDictByDB as selectDataBaseDict } from '@/api/chat/dialogue/data-cpn-util-api';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';
import { updateToolConfigInfo } from '@/components/chat/dialogue/components/DataCollection/cjStore.js';
import ActionButtons from '@/components/chat/dialogue/common/ActionButtons.vue';
import { ElMessage } from 'element-plus';
import { useDialogueHandler } from '@/components/chat/dialogue/hooks/useDialogueHandler.js';

const { handleActionReply } = useDialogueHandler();
/**
 * 在组件挂载完成后触发componentMounted事件
 */
onMounted(() => {
    getDictList();

    // getSourceTableList();
    // getTargetTableList();
    if (formDataRef.value.incrementType === '2') {
        isShowAggMark.value = true;
    } else {
        isShowAggMark.value = false;
    }
});
const props = defineProps({
    formData: {
        type: Array,
        default: () => {},
    },
    confirmCallback: {
        type: Function,
        default: () => {},
    },
});
// 这样声明会将父组件传递的formData赋值给editedFormData，并且保持响应性。
// const editedFormData = ref(props.formData);
const editedFormData = ref();
// 表单数据
const formDataRef = ref({
    relatedRequirement: '为企业查找可申报政策',
    taskName: '',
    priority: '高',
    executionMode: '定时执行',
    cronExpression: '0201-02562',
    sourceDatabase: '',
    targetDatabase: '',
    collectType: 'all',
    collectTypeOptions: [],

    targetTable: '',
    incrementType: '',
    incrementTypeIsShow: '',
    incrementTypeOptions: [],
    sourceIncrementField: '',
    sourceIncrementFieldIsShow: '',
    pendingMark: '',
    pendingMarkIsShow: '',
    completedMark: '',
    completedMarkIsShow: '',
});

// 表搜索
const tableSearch = ref('');

// 已选择的表（主页面显示）
const selectedTables = ref([]);

// 源表选择弹窗相关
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
const isShowAggMark = ref(false);

// 表结构比较相关
const showStructureWarning = ref(false);
const sourceTableColumns = ref([]);
const targetTableColumns = ref([]);
const isStructureSame = ref(true); // 表结构是否一致

watch(
    () => props.formData,
    () => {
        let tableId = '';
        let tableName = '';
        selectedTables.value = [];
        let hasTaskName = false;

        props.formData.forEach(item => {
            editedFormData.value = props.formData.map(item => ({ ...item, index: item.index }));
            if (item.id === 'taskName') {
                // 读取任务名称
                formDataRef.value.taskName = item.value || '';
                hasTaskName = true;
            } else if (item.id === 'sourceTable') {
                formDataRef.value.sourceTable = item.tableName;
                formDataRef.value.sourceDatabase = item.database;
                tableId = item.tableName;
                tableName = item.value;
                selectedTables.value = [{ id: tableId, name: tableName }];
            } else if (item.id === 'targetTable') {
                formDataRef.value.targetTable = item.tableName;
                formDataRef.value.targetDatabase = item.database;
            } else if (item.id === 'collectType') {
                formDataRef.value.collectType = item.value;
                formDataRef.value.collectTypeOptions = item.options;
            } else if (item.id === 'incrementType') {
                formDataRef.value.incrementType = item.value;
                formDataRef.value.incrementTypeOptions = item.options;
            } else if (item.id === 'sourceIncrementField') {
                formDataRef.value.sourceIncrementField = item.value;
                formDataRef.value.sourceIncrementFieldIsShow = item.isShow;
            } else if (item.id === 'pendingMark') {
                formDataRef.value.pendingMark = item.value;
                formDataRef.value.pendingMarkIsShow = item.isShow;
            } else if (item.id === 'completedMark') {
                formDataRef.value.completedMark = item.value;
                formDataRef.value.completedMarkIsShow = item.isShow;
            }
        });
        //TODO 属性显隐暂时未解决
        console.log('formDataRef', formDataRef.value);
    },
    {
        deep: true,
        immediate: true,
    }
);

// 过滤后的源表
const filteredSourceTables = computed(() => {
    if (!sourceTableSearch.value) return sourceTableList.value;
    return sourceTableList.value.filter(table =>
        table.name.toLowerCase().includes(sourceTableSearch.value.toLowerCase())
    );
});

// 显示源表选择弹窗
const showSourceTableDialog = () => {
    // 打开弹窗时，初始化弹窗中的已选择表为主界面中已有的表
    checkedSourceTables.value = JSON.parse(JSON.stringify(selectedTables.value))[0]?.id;
    sourceTableDialogVisible.value = true;
    // 清空选中状态
    // checkedSourceTables.value = [];
    // checkedSelectedTables.value = [];
};

// 确认选择表格，将弹窗中的已选择表添加到主界面
const confirmSelectTables = async () => {
    // 更新主界面中的表列表
    selectedTables.value = [sourceTableList.value.find(item => item.id === checkedSourceTables.value)];
    editedFormData.value = editedFormData.value.map(item => {
        if (item.id === 'sourceTable') {
            return { ...item, tableName: selectedTables.value[0]?.id, value: selectedTables.value[0]?.name };
        } else return item;
    });
    // 关闭弹窗
    sourceTableDialogVisible.value = false;
    formDataRef.value.sourceIncrementField = '';
    sourceTableColumn.value = [];
    // 重置表结构检查状态
    showStructureWarning.value = false;
    isStructureSame.value = true;
    sourceTableColumns.value = [];
    targetTableColumns.value = [];
    getColumnList();
    // 获取源表字段信息（用于后续表结构比较）
    await getSourceTableColumns();
};

const handleSourceTableChange = val => {
    console.log('handleSourceTableChange:', val);
};

// 删除主界面中的表
const removeTable = id => {
    selectedTables.value = selectedTables.value.filter(table => table.id !== id);
};

// 定义方法
function getDictList() {
    //入口数据库
    selectDataBaseDict({ dbType: '1', state: 1 }).then(res => {
        let data = res.data.data;
        sourceDatabaseList.value = data;
        getSourceTableList();
    });
    //数仓数据库
    selectDataBaseDict({ dbType: '2', state: 1 }).then(res => {
        let data = res.data.data;
        targetDatabaseList.value = data;
        getTargetTableList();
    });
}

// 获取源表列表
function getSourceTableList(update) {
    const sourceDatabase = sourceDatabaseList.value.find(option => option.id === formDataRef.value.sourceDatabase);
    selectedSourceDatabase.value = sourceDatabase;
    editedFormData.value = editedFormData.value.map(item => {
        if (item.id === 'sourceTable') {
            return { ...item, database: sourceDatabase?.id };
        } else return item;
    });
    if (sourceDatabase && sourceDatabase.id) {
        getTables(sourceDatabase.id).then(res => {
            const result = res.data;
            if (result.success) {
                originSourceTableList.value = result.data;
                sourceTableList.value = [];
                result.data.forEach(val => {
                    sourceTableList.value.push({
                        id: val.name,
                        name: val.comment + '(' + val.name + ')',
                    });
                });
                // 如果已有选中的表，更新其显示名称
                if (!update && selectedTables.value.length > 0 && selectedTables.value[0].id) {
                    const tableId = selectedTables.value[0].id;
                    const foundTable = originSourceTableList.value.find(t => t.name === tableId);
                    if (foundTable) {
                        selectedTables.value = [
                            {
                                id: foundTable.name,
                                name: foundTable.comment + '(' + foundTable.name + ')',
                            },
                        ];
                        checkedSourceTables.value = foundTable.name;
                        getColumnList();
                    }
                }
                if (update) {
                    checkedSourceTables.value = '';
                    formDataRef.value.sourceIncrementField = '';
                    selectedTables.value = [];
                    sourceTableColumn.value = [];
                }
            }
        });
    }
}

// 获取目标表列表
function getTargetTableList(update) {
    const targetDatabase = targetDatabaseList.value.find(option => option.id === formDataRef.value.targetDatabase);
    if (targetDatabase && targetDatabase.id) {
        getTables(targetDatabase.id).then(res => {
            const result = res.data;
            if (result.success) {
                originTargetTableList.value = result.data;
                targetTableList.value = [];
                result.data.forEach(val => {
                    targetTableList.value.push({
                        id: val.name,
                        name: val.comment + '(' + val.name + ')',
                    });
                });
                if (update) {
                    formDataRef.value.targetTable = '';
                }
            }
        });
    }
}

// 获取右侧面板状态管理
const { setRightPanel, hideRightPanel } = useRightPanelStore();
const rightPanelTitle = ref('');
/**
 * 处理预览源表按钮点击事件
 * @param {Object} item - 配置项
 */
const handlePreview = item => {
    let data = {
        actionCode: 'tablePreview',
        // msg: '确认指标基本信息',
        // dialogueId: props.data.dialogueId,
        params: {
            tableName: item,
            databaseId: selectedSourceDatabase.value.id,
        },
        callBack: previewTable,
    };
    handleActionReply(data);
};

function backFn() {
    setRightPanel('editCjrw', {
        title: '编辑采集任务',
        formData: editedFormData.value ?? props.formData,
        confirmCallback: props.confirmCallback,
        // 不设置iconSlot，这样返回后不会显示编辑按钮
    });
}
const previewTable = result => {
    if (!result.data || result.data.columns.length === 0) {
        ElMessage.error('当前数据表无字段');
        return;
    }
    let tableRow = result.data.columns;
    let tableData = result.data.rowData;
    // 可以实现预览源表数据的逻辑
    setRightPanel('policiesYwb', {
        title: rightPanelTitle.value,
        rowData: {
            tableRow: tableRow,
            tableData: tableData,
        },
        icons: [
            {
                name: 'fanhui',
                tooltip: '返回',
                handler: backFn,
            },
        ],
    });
};
function getCnText(data, Condition1, Condition2) {
    const list = data.find(option => option[Condition1] === Condition2);
    // name: val.comment + '(' + val.name + ')',

    return list.name;
}
// 修改确认逻辑，只有在点击确认按钮时才更新editedFormData
const confirm = async () => {
    // 检查表结构是否一致
    if (selectedTables.value && selectedTables.value.length > 0 && formDataRef.value.targetTable) {
        // 如果源表字段信息还未获取，先获取源表字段
        if (sourceTableColumns.value.length === 0) {
            await getSourceTableColumns();
        }

        // 如果已经检查过且结构不一致，直接阻止提交
        if (showStructureWarning.value || !isStructureSame.value) {
            ElMessage.warning('目标表和源表结构不一样，无法确认修改');
            return;
        }

        // 再次检查表结构（确保数据是最新的）
        try {
            const targetDatabase = targetDatabaseList.value.find(
                option => option.id === formDataRef.value.targetDatabase
            );
            const targetTable = originTargetTableList.value.find(item => item.name === formDataRef.value.targetTable);

            if (targetDatabase && targetTable) {
                // 如果源表字段信息还未获取，先获取源表字段
                if (sourceTableColumns.value.length === 0) {
                    await getSourceTableColumns();
                }

                // 获取目标表字段信息
                const targetColumnsRes = await getColumns(targetDatabase.id, targetTable.name);

                if (targetColumnsRes.data.success) {
                    targetTableColumns.value = targetColumnsRes.data.data.map(val => ({
                        name: val.name,
                        comment: val.comment,
                        type: val.type,
                    }));

                    // 比较表结构
                    const structureSame = compareTableStructure(sourceTableColumns.value, targetTableColumns.value);

                    if (!structureSame) {
                        ElMessage.error('目标表和源表结构不一样，无法确认修改');
                        showStructureWarning.value = true;
                        isStructureSame.value = false;
                        return;
                    }
                }
            }
        } catch (error) {
            console.error('检查表结构时出错:', error);
            ElMessage.error('检查表结构失败，无法确认修改');
            return;
        }
    }

    // 创建一个深拷贝，避免直接修改
    const updatedFormData = JSON.parse(JSON.stringify(editedFormData.value));
    let updatedFormDataObj = {};

    // 确保 taskName 项存在
    let taskNameItem = updatedFormData.find(item => item.id === 'taskName');
    if (!taskNameItem) {
        // 如果不存在，添加 taskName 项
        taskNameItem = {
            id: 'taskName',
            type: 'input',
            label: '任务名称',
            value: formDataRef.value.taskName,
            isShow: true,
            colspan: 5,
        };
        updatedFormData.unshift(taskNameItem); // 添加到数组开头
    }

    updatedFormData.forEach(item => {
        if (item.id === 'taskName') {
            // 更新任务名称
            item.value = formDataRef.value.taskName;
        } else if (item.id === 'sourceTable') {
            item.database = formDataRef.value.sourceDatabase;
            if (selectedTables.value.length > 0) {
                item.value = selectedTables.value[0].name;
                item.tableName = selectedTables.value[0].id;
                updatedFormDataObj.sourceTableObj = originSourceTableList.value.find(
                    item => item.name === selectedTables.value[0].id
                );
                if (!updatedFormDataObj.sourceTableObj) {
                    // alert('源表不存在，请重新选择');
                    // ElMessageBox.confirm(`目标表不存在，请重新选择`, '提示', {
                    //     confirmButtonText: '确定',
                    //     cancelButtonText: '取消',
                    //     type: 'warning',
                    //     draggable: true,
                    // });
                    ElMessage({ message: '源表不存在，请重新选择', type: 'warning' });
                }
            } else {
                ElMessage.error('请选择源表');
            }
        } else if (item.id === 'targetTable') {
            if (!formDataRef.value.targetTable) {
                ElMessage.error('请选择目标表');
                return;
            }
            item.tableName = formDataRef.value.targetTable;
            item.database = formDataRef.value.targetDatabase;
            const targetTable = targetTableList.value.find(option => option.id === formDataRef.value.targetTable);
            item.value = targetTable ? targetTable.name : '';
            item.tableName = targetTable ? targetTable.id : '';
            updatedFormDataObj.targetTableObj = originTargetTableList.value.find(
                item => item.name === formDataRef.value.targetTable
            );
            if (!updatedFormDataObj.targetTableObj) {
                // ElMessageBox.confirm(`目标表不存在，请重新选择`, '提示', {
                //     confirmButtonText: '确定',
                //     cancelButtonText: '取消',
                //     type: 'warning',
                //     draggable: true,
                // });
                ElMessage({ message: '目标表不存在，请重新选择', type: 'warning' });
            }
        } else if (item.id === 'collectType') {
            item.value = formDataRef.value.collectType;
            updatedFormDataObj.swapType = formDataRef.value.collectType;
        } else if (item.id === 'incrementType') {
            item.value = formDataRef.value.incrementType;
            item.isShow = formDataRef.value.incrementTypeIsShow;
        } else if (item.id === 'sourceIncrementField') {
            item.value = formDataRef.value.sourceIncrementField;
            item.isShow = formDataRef.value.sourceIncrementFieldIsShow;
        } else if (item.id === 'pendingMark') {
            item.value = formDataRef.value.pendingMark;
            item.isShow = formDataRef.value.pendingMarkIsShow;
        } else if (item.id === 'completedMark') {
            item.value = formDataRef.value.completedMark;
            item.isShow = formDataRef.value.completedMarkIsShow;
        }
    });
    updatedFormDataObj.taskName = formDataRef.value.taskName;
    // 将更新后的数据传递给父组件
    props.confirmCallback(updatedFormData, updatedFormDataObj);
    // getCnText()
    // const targetDatabase = targetDatabaseList.value.find(option => option.id === formDataRef.value.targetDatabase);

    const newInfoData = [
        { label: '任务名称', value: formDataRef.value.taskName || '' },
        { label: '来源数据源', value: getCnText(sourceDatabaseList.value, 'id', formDataRef.value.sourceDatabase) },
        {
            label: '待采集数据表',
            value: `${updatedFormDataObj.sourceTableObj.comment}(${updatedFormDataObj.sourceTableObj.name})`,
        },
        { label: '目标数据源', value: getCnText(targetDatabaseList.value, 'id', formDataRef.value.targetDatabase) },
        {
            label: '目标数据表',
            value: `${updatedFormDataObj.targetTableObj.comment}(${updatedFormDataObj.targetTableObj.name})`,
        },
    ];
    // 调用封装方法更新（保留响应式）
    updateToolConfigInfo(newInfoData);

    hideRightPanel();
};

// 获取源表列表
function getColumnList() {
    const sourceDatabase = sourceDatabaseList.value.find(option => option.id === selectedSourceDatabase.value.id);
    getColumns(sourceDatabase.id, checkedSourceTables.value).then(res => {
        const result = res.data;
        if (result.success) {
            result.data.forEach(val => {
                sourceTableColumn.value.push({
                    name: val.name,
                    comment: val.comment,
                });
            });
        }
    });
}

/**
 * 获取源表字段信息（用于表结构比较）
 */
async function getSourceTableColumns() {
    try {
        if (
            !selectedSourceDatabase.value ||
            !selectedSourceDatabase.value.id ||
            !selectedTables.value ||
            selectedTables.value.length === 0
        ) {
            return;
        }

        const sourceColumnsRes = await getColumns(selectedSourceDatabase.value.id, selectedTables.value[0].id);

        if (sourceColumnsRes.data.success) {
            sourceTableColumns.value = sourceColumnsRes.data.data.map(val => ({
                name: val.name,
                comment: val.comment,
                type: val.type,
            }));
        } else {
            ElMessage.error('获取源表字段信息失败');
        }
    } catch (error) {
        console.error('获取源表字段时出错:', error);
        ElMessage.error('获取源表字段失败');
    }
}

/**
 * 比较两个表的结构是否相同
 * @param {Array} sourceColumns 源表字段列表
 * @param {Array} targetColumns 目标表字段列表
 * @returns {boolean} 结构是否相同
 */
function compareTableStructure(sourceColumns, targetColumns) {
    console.log('源表字段:', sourceColumns);
    console.log('目标表字段:', targetColumns);

    // 如果字段数量不同，结构肯定不同
    if (sourceColumns.length < targetColumns.length) {
        console.log('字段数量不同:', sourceColumns.length, 'vs', targetColumns.length);
        return false;
    }

    // 创建字段名和类型的映射
    const sourceMap = new Map();
    const targetMap = new Map();

    sourceColumns.forEach(col => {
        sourceMap.set(col.name.toLowerCase(), {
            type: col.type,
            comment: col.comment,
        });
    });

    targetColumns.forEach(col => {
        targetMap.set(col.name.toLowerCase(), {
            type: col.type,
            comment: col.comment,
        });
    });

    // 比较每个字段的名称和类型
    for (const [fieldName, fieldInfo] of sourceMap) {
        if (!targetMap.has(fieldName)) {
            console.log('目标表缺少字段:', fieldName);
            return false;
        }

        const targetFieldInfo = targetMap.get(fieldName);
        if (targetFieldInfo.type !== fieldInfo.type) {
            console.log('字段类型不匹配:', fieldName, fieldInfo.type, 'vs', targetFieldInfo.type);
            return false;
        }
    }

    return true;
}

/**
 * 检查表结构是否一致
 * 当目标表选择变化时触发
 */
async function compareWarning(val) {
    // 重置警告状态
    showStructureWarning.value = false;
    isStructureSame.value = true;

    // 如果源表或目标表未选择，则不进行比较
    if (!selectedTables.value || selectedTables.value.length === 0 || !formDataRef.value.targetTable) {
        return;
    }

    // 如果源表字段信息还未获取，先获取源表字段
    if (sourceTableColumns.value.length === 0) {
        await getSourceTableColumns();
    }

    try {
        // 获取目标表结构
        const targetDatabase = targetDatabaseList.value.find(option => option.id === formDataRef.value.targetDatabase);
        const targetTable = originTargetTableList.value.find(item => item.name === formDataRef.value.targetTable);

        if (!targetDatabase || !targetTable) {
            ElMessage.warning('未找到目标数据源或目标表信息');
            return;
        }

        // 调用API获取目标表字段信息
        const targetColumnsRes = await getColumns(targetDatabase.id, targetTable.name);

        if (targetColumnsRes.data.success) {
            targetTableColumns.value = targetColumnsRes.data.data.map(val => ({
                name: val.name,
                comment: val.comment,
                type: val.type,
            }));

            // 比较表结构
            const structureSame = compareTableStructure(sourceTableColumns.value, targetTableColumns.value);

            isStructureSame.value = structureSame;

            if (!structureSame) {
                showStructureWarning.value = true;
                ElMessage.warning('检测到目标表和源表结构不一样，无法确认修改');
            } else {
                showStructureWarning.value = false;
            }
        } else {
            ElMessage.error('获取目标表字段信息失败');
        }
    } catch (error) {
        console.error('检查表结构时出错:', error);
        ElMessage.error('检查表结构失败');
    }
}

// 修改汇聚方式变更处理函数，不再直接更新editedFormData
const changeSwapType = val => {
    formDataRef.value.collectType = val;

    // 根据采集方式更新表单数据显示状态
    if (val === '2') {
        formDataRef.value.incrementTypeIsShow = true;
        if (formDataRef.value.incrementType === '2') {
            formDataRef.value.sourceIncrementFieldIsShow = true;
            formDataRef.value.pendingMarkIsShow = true;
            formDataRef.value.completedMarkIsShow = true;
            isShowAggMark.value = true;
        } else {
            formDataRef.value.sourceIncrementFieldIsShow = true;
            formDataRef.value.pendingMarkIsShow = false;
            formDataRef.value.completedMarkIsShow = false;
            isShowAggMark.value = false;
        }
    } else {
        formDataRef.value.incrementTypeIsShow = false;
        formDataRef.value.sourceIncrementFieldIsShow = false;
        formDataRef.value.pendingMarkIsShow = false;
        formDataRef.value.completedMarkIsShow = false;
        isShowAggMark.value = false;
    }
};

// 修改增量类型变更处理函数，不再直接更新editedFormData
const changeIncrementType = val => {
    formDataRef.value.incrementType = val;
    formDataRef.value.sourceIncrementField = '';

    // 根据增量类型更新显示状态
    if (val === '2') {
        formDataRef.value.sourceIncrementFieldIsShow = true;
        formDataRef.value.pendingMarkIsShow = true;
        formDataRef.value.completedMarkIsShow = true;
        isShowAggMark.value = true;
    } else {
        formDataRef.value.sourceIncrementFieldIsShow = true;
        formDataRef.value.pendingMarkIsShow = false;
        formDataRef.value.completedMarkIsShow = false;
        isShowAggMark.value = false;
    }
};

// 修改源表字段变更处理函数，不再直接更新editedFormData
const changeSourceIncrementField = val => {
    formDataRef.value.sourceIncrementField = val;
    //如果增量机制为按时间增量，则不用展示待采集标识和已采集标识字段
    if (formDataRef.value.incrementType === '2') {
        isShowAggMark.value = true;
    } else {
        isShowAggMark.value = false;
    }
};

/**
 * @description 验证表单必填项
 * @returns {Object} 返回验证结果和提示信息
 */
const validateForm = () => {
    const errors = [];

    // 验证任务名称
    if (!formDataRef.value.taskName || formDataRef.value.taskName.trim() === '') {
        errors.push('任务名称');
    }

    // 验证来源数据源
    if (!formDataRef.value.sourceDatabase) {
        errors.push('来源数据源');
    }

    // 验证目标数据源
    if (!formDataRef.value.targetDatabase) {
        errors.push('目标数据源');
    }

    // 验证待采集的表
    if (!selectedTables.value || selectedTables.value.length === 0) {
        errors.push('待采集的表');
    }

    // 验证采集方式
    if (!formDataRef.value.collectType) {
        errors.push('采集方式');
    }

    // 验证目标表
    if (!formDataRef.value.targetTable) {
        errors.push('目标表');
    }

    // 如果是增量模式，验证增量相关字段
    if (formDataRef.value.collectType === '2') {
        // 验证增量机制
        if (!formDataRef.value.incrementType) {
            errors.push('增量机制');
        }

        // 如果增量机制是按标识增量，验证相关字段
        if (formDataRef.value.incrementType === '2') {
            if (!formDataRef.value.sourceIncrementField) {
                errors.push('源表标识字段');
            }
            if (!formDataRef.value.pendingMark || formDataRef.value.pendingMark.trim() === '') {
                errors.push('待采集标识');
            }
            if (!formDataRef.value.completedMark || formDataRef.value.completedMark.trim() === '') {
                errors.push('已采集标识');
            }
        }
    }

    return {
        isValid: errors.length === 0,
        message: errors.length > 0 ? `请填写以下必填项：${errors.join('、')}` : '',
    };
};

/**
 * @description 表单验证结果
 */
const formValidation = computed(() => validateForm());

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
        disabled: !formValidation.value.isValid,
        tooltip: !formValidation.value.isValid ? formValidation.value.message : '',
    },
]);

/**
 * @description 处理按钮点击事件
 * @param {Object} button - 按钮配置对象
 */
const handleButtonClick = button => {
    if (button.key === 'cancel') {
        hideRightPanel();
    } else if (button.key === 'confirm') {
        if (!formValidation.value.isValid) {
            ElMessage.warning(formValidation.value.message);
            return;
        }
        confirm();
    }
};
</script>

<style scoped lang="scss">
.edit-task-container {
    padding: 20px;
    background-color: #f5f7fa;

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

        .input-with-select {
            width: calc(100% - 120px);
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

        .table-search {
            margin-bottom: 15px;

            .el-input {
                width: 100%;
            }
        }

        .tables-list {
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
                    flex: 1;
                    min-width: 0;

                    .table-name-text {
                        display: inline-block;
                        max-width: 300px;
                        overflow: hidden;
                        text-overflow: ellipsis;
                        white-space: nowrap;
                    }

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
            }
        }

        .table-summary {
            text-align: right;
            color: #909399;
            font-size: 12px;
            margin-top: 10px;
        }

        .radio-group {
            display: flex;
            align-items: center;

            .radio-item {
                margin-right: 20px;
            }
        }
    }

    .form-actions {
        display: flex;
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

            .radio-table-name {
                display: inline-block;
                max-width: 300px;
                overflow: hidden;
                text-overflow: ellipsis;
                white-space: nowrap;
            }
        }

        .pagination {
            display: flex;
            justify-content: center;
            margin-top: 10px;
        }
    }

    .transfer-actions {
        display: flex;
        flex-direction: column;
        justify-content: center;
        align-items: center;
        padding: 0 10px;

        .el-button {
            margin: 5px 0;
        }
    }
}
</style>
