<script setup name="cj1">
/**
 * 数据表采集表单组件
 * 用于配置数据表的采集信息
 */
import { ref, watch, onMounted, onUnmounted, useTemplateRef, nextTick } from 'vue';
import { ElMessage } from 'element-plus';
import { selectDictByDB as selectDataBaseDict, getTables, getColumns } from '@/api/chat/dialogue/data-cpn-util-api';
import { getDictionary } from '@/api/system/dict.js';
import { isDisabled, form, senderValue, showHeaderFlog } from '@/components/chat/dialogue/store/input.js';
import { reply, createTable } from '@/api/chat/dialogue/index.js';
import { useSessionStore } from '@/components/chat/dialogue/store/modules/session.js';
import { useUserStore } from '@/components/chat/dialogue/store/modules/user';
import { useDialogInput } from '@/components/chat/dialogue/hooks/useDialogInput.js';

const userStore = useUserStore();
const sessionStore = useSessionStore();
const { buildPromptMessage } = useDialogInput();
/**
 * 组件事件
 */
const emit = defineEmits(['getFormData']);

const formRef = useTemplateRef('formRef');

/**
 * 表单数据的本地副本
 * @type {<Object>}
 */
const formData = ref({
    // 源数据
    sourceDataSource: form.sourceDataSource || '',
    sourceDatabase: form.sourceDatabase || '',
    sourceTable: form.sourceTable || '',
    // 采集配置
    aggregationType: form.aggregationType || '全量',
    incrementMechanism: form.incrementMechanism || '',
    sourceIdentifier: form.sourceIdentifier || '',
    pendingIdentifier: form.pendingIdentifier || '',
    aggregatedIdentifier: form.aggregatedIdentifier || '',
    // 目标数据
    targetDataSource: form.targetDataSource || '',
    targetDatabase: form.targetDatabase || '',
    targetTable: form.targetTable || '',
    // 新增表名
    newTableName: form.newTableName || '',
});

/**
 * 表单验证规则
 */
const formRules = {
    sourceDatabase: [{ required: true, message: '请选择源数据源', trigger: 'change' }],
    sourceTable: [{ required: true, message: '请选择源数据表', trigger: 'change' }],
    aggregationType: [{ required: true, message: '请选择采集方式', trigger: 'change' }],
    incrementMechanism: [
        {
            required: true,
            message: '请选择增量机制',
            trigger: 'change',
            validator: (rule, value, callback) => {
                if (formData.value.aggregationType === '增量' && !value) {
                    callback(new Error('请选择增量机制'));
                } else {
                    callback();
                }
            },
        },
    ],
    targetDatabase: [{ required: true, message: '请选择目标数据源', trigger: 'change' }],
    targetTable: [{ required: true, message: '请选择目标数据表', trigger: 'change' }],
    pendingIdentifier: [
        {
            required: true,
            message: '请输入待采集标识',
            trigger: 'blur',
            validator: (rule, value, callback) => {
                if (
                    formData.value.aggregationType === '增量' &&
                    formData.value.incrementMechanism === '按标识增量' &&
                    !value
                ) {
                    callback(new Error('请输入待采集标识'));
                } else {
                    callback();
                }
            },
        },
    ],
    aggregatedIdentifier: [
        {
            required: true,
            message: '请输入已采集标识',
            trigger: 'blur',
            validator: (rule, value, callback) => {
                if (
                    formData.value.aggregationType === '增量' &&
                    formData.value.incrementMechanism === '按标识增量' &&
                    !value
                ) {
                    callback(new Error('请输入已采集标识'));
                } else {
                    callback();
                }
            },
        },
    ],
    newTableName: [
        {
            required: true,
            message: '请填写新建表名',
            trigger: 'blur',
            validator: (rule, value, callback) => {
                if (showStructureWarning.value && !value) {
                    callback(new Error('请填写新建表名'));
                } else {
                    callback();
                }
            },
        },
    ],
};

const sourceDatabaseList = ref([]);
const targetDatabaseList = ref([]);
const sourceTableList = ref([]);
const targetTableList = ref([]);
const sourceIdentifierList = ref([]);
const incrementTypeList = ref([]);

// 表结构比较相关
const showStructureWarning = ref(false);
const sourceTableColumns = ref([]);
const targetTableColumns = ref([]);

/**
 * @description 统一监听表单相关字段变化，优化依赖收集与重置逻辑
 */
watch(
    formData,
    (newVal, oldVal) => {
        // 监听采集方式变化，重置相关字段
        if (oldVal.aggregationType !== newVal.aggregationType) {
            if (newVal.aggregationType !== '增量') {
                formData.value.incrementMechanism = '';
                formData.value.sourceIdentifier = '';
                formData.value.pendingIdentifier = '';
                formData.value.aggregatedIdentifier = '';
            }
        }
        // 监听增量机制变化，重置相关字段
        if (oldVal.incrementMechanism !== newVal.incrementMechanism) {
            if (newVal.incrementMechanism !== '按标识增量') {
                formData.value.pendingIdentifier = '';
                formData.value.aggregatedIdentifier = '';
            }
        }
        getFormData();

        handleSubmit();
    },
    { deep: true }
);

/**
 * 在组件挂载完成后触发componentMounted事件
 */
onMounted(() => {
    getDictList();
    handleSubmit();
    senderValue.value = buildPromptMessage();
});
onUnmounted(() => {
    isDisabled.value = false;
});

/**
 * 提交表单
 */
async function handleSubmit() {
    try {
        await formRef.value.validate();

        // 如果存在表结构警告，不允许提交
        if (showStructureWarning.value) {
            isDisabled.value = true;
            return;
        }

        // ElMessage.success('表单提交成功');
        // 添加提交逻辑
        isDisabled.value = false;
    } catch (error) {
        // ElMessage.error('请检查表单填写是否缺少必填项');
        isDisabled.value = true;
    }
}

/**
 * 向父组件发送表单数据
 * 转换为父组件期望的格式
 */
const getFormData = () => {
    // 确保所有字段都有值，避免undefined
    const convertedData = {
        sourceDataSourceName: formData.value.sourceDataSourceName || '',
        sourceDataSourceId: formData.value.sourceDataSourceId || '',
        sourceDatabase: formData.value.sourceDatabase || '',
        sourceTable: formData.value.sourceTable || '',
        aggregationType: formData.value.aggregationType || '全量',
        incrementMechanism: formData.value.incrementMechanism || '',
        sourceIdentifier: formData.value.sourceIdentifier || '',
        pendingIdentifier: formData.value.pendingIdentifier || '',
        aggregatedIdentifier: formData.value.aggregatedIdentifier || '',
        targetDataSourceName: formData.value.targetDataSourceName || '',
        targetDataSourceId: formData.value.targetDataSourceId || '',
        targetDatabase: formData.value.targetDatabase || '',
        targetTable: formData.value.targetTable || '',
        newTableName: formData.value.newTableName || '',
    };

    Object.assign(form, {
        sourceDataSourceName: convertedData.sourceDataSourceName,
        sourceDatabase: convertedData.sourceDatabase,
        sourceTable: convertedData.sourceTable,
        aggregationType: convertedData.aggregationType,
        incrementMechanism: convertedData.incrementMechanism,
        sourceIdentifier: convertedData.sourceIdentifier,
        pendingIdentifier: convertedData.pendingIdentifier,
        aggregatedIdentifier: convertedData.aggregatedIdentifier,
        targetDataSource: convertedData.targetDataSourceName, // 字段名映射
        targetDatabase: convertedData.targetDatabase,
        targetTable: convertedData.targetTable,
    });

    // 更新提示词 - 使用 nextTick 确保响应式更新完成后再生成提示词
    if (showHeaderFlog.value) {
        nextTick(() => {
            const promptMessage = buildPromptMessage();
            senderValue.value = promptMessage;
        });
    }

    // 立即触发事件，通知父组件更新
    emit('getFormData', convertedData);

    return convertedData;
};

// 定义方法
async function getDictList() {
    //入口数据库
    selectDataBaseDict({ dbType: '1', state: 1 }).then(res => {
        let data = res.data.data;
        sourceDatabaseList.value = data;
    });
    //数仓数据库
    selectDataBaseDict({ dbType: '2', state: 1 }).then(res => {
        let data = res.data.data;
        targetDatabaseList.value = data;
    });
    incrementTypeList.value = await getDictionary({ code: 'incremental_mechanism' }).then(res => {
        let data = res.data.data;
        return data;
    });
}

// 获取源表列表
function getSourceTableList() {
    const sourceDatabase = sourceDatabaseList.value.find(option => option.name === formData.value.sourceDatabase);
    getTables(sourceDatabase.id).then(res => {
        const result = res.data;
        if (result.success) {
            sourceTableList.value = [];
            result.data.forEach(val => {
                sourceTableList.value.push({
                    name: val.name,
                    comment: val.comment,
                });
            });
        }
    });
}
const targetDataInfo = ref({});
// 获取目标表列表
async function getTargetTableList() {
    const targetDatabase = targetDatabaseList.value.find(option => option.name === formData.value.targetDatabase);
    console.log('目标表列表', targetDatabase);
    targetDataInfo.value = {
        id: targetDatabase.id,
    };

    try {
        const res = await getTables(targetDatabase.id);
        const result = res.data;
        if (result.success) {
            targetTableList.value = [];
            result.data.forEach(val => {
                targetTableList.value.push({
                    name: val.name,
                    comment: val.comment,
                });
            });
            console.log('目标表列表更新完成:', targetTableList.value);
        }
    } catch (error) {
        console.error('获取目标表列表失败:', error);
    }
}
const sourceDataInfo = ref({});
// 获取源表字段列表
function getColumnList() {
    console.log('getColumnList');
    const sourceDatabase = sourceDatabaseList.value.find(option => option.name === formData.value.sourceDatabase);
    const sourceTable = sourceTableList.value.find(option => option.comment === formData.value.sourceTable);
    sourceDataInfo.value = {
        id: sourceDatabase.id,
        name: sourceTable.name,
    };
    console.log(sourceDatabase);
    console.log(sourceTable);
    console.log(sourceDataInfo.value);
    getColumns(sourceDatabase.id, sourceTable.name).then(res => {
        const result = res.data;
        if (result.success) {
            sourceTableColumns.value = [];
            sourceIdentifierList.value = [];
            result.data.forEach(val => {
                sourceTableColumns.value.push({
                    name: val.name,
                    comment: val.comment,
                    type: val.type,
                });
                sourceIdentifierList.value.push({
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
        const sourceDatabase = sourceDatabaseList.value.find(option => option.name === formData.value.sourceDatabase);
        const sourceTable = sourceTableList.value.find(option => option.comment === formData.value.sourceTable);

        if (!sourceDatabase || !sourceTable) {
            ElMessage.warning('未找到源数据源或源表信息');
            return;
        }

        const sourceColumnsRes = await getColumns(sourceDatabase.id, sourceTable.name);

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
 * 检查表结构是否一致
 * 当目标表选择变化时触发
 */
async function checkTableStructure() {
    // 重置警告状态
    showStructureWarning.value = false;
    formData.value.newTableName = '';

    // 重置isDisabled状态
    isDisabled.value = false;

    // 如果源表或目标表未选择，则不进行比较
    if (!formData.value.sourceTable || !formData.value.targetTable) {
        return;
    }

    // 如果源表字段信息还未获取，先获取源表字段
    if (sourceTableColumns.value.length === 0) {
        await getSourceTableColumns();
    }

    try {
        // 获取目标表结构
        const targetDatabase = targetDatabaseList.value.find(option => option.name === formData.value.targetDatabase);
        const targetTable = targetTableList.value.find(option => option.comment === formData.value.targetTable);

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
            const isStructureSame = compareTableStructure(sourceTableColumns.value, targetTableColumns.value);

            if (!isStructureSame) {
                showStructureWarning.value = true;
                isDisabled.value = true; // 表结构不一致时禁用表单提交
                ElMessage.warning('检测到目标表和源表结构不一样，请填写新增表');
            } else {
                // ElMessage.success('表结构一致，可以正常采集');
            }
        } else {
            ElMessage.error('获取目标表字段信息失败');
        }
    } catch (error) {
        console.error('检查表结构时出错:', error);
        ElMessage.error('检查表结构失败');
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

    // console.log('表结构一致');
    return true;
}

/**
 * 验证新建表名
 */
function validateNewTableName() {
    const tableName = formData.value.newTableName;
    if (tableName && !/^[a-z][a-z0-9_]*$/.test(tableName)) {
        ElMessage.warning('表名只能包含小写字母、数字和下划线，且必须以小写字母开头');
    }
}

/**
 * 确认新建表名
 */
async function confirmNewTable() {
    if (!formData.value.newTableName) {
        ElMessage.warning('请填写新建表名');
        return;
    }

    // 验证表名格式
    if (!/^[a-z][a-z0-9_]*$/.test(formData.value.newTableName)) {
        ElMessage.error('表名只能包含小写字母、数字和下划线，且必须以小写字母开头');
        return;
    }

    // 检查表名是否已存在
    const existingTable = targetTableList.value.find(
        table => table.comment === formData.value.newTableName || table.name === formData.value.newTableName
    );

    if (existingTable) {
        ElMessage.error('表名已存在，请使用其他名称');
        return;
    }

    try {
        // 源库、源表、目标库、新表 id跟表名
        // const data = {
        //     actionCode: 'createTable',
        //     dialogueId: sessionStore.dialogueId,
        //     messageId: sessionStore.messageId,
        //     msg: '创建表',
        //     userId: userStore.userId,
        //     params: {
        //         sourceTable: sourceDataInfo.value.name,
        //         sourceDatabaseUnid: sourceDataInfo.value.id,
        //         targetDatabaseUnid: targetDataInfo.value.id,
        //         newTable: formData.value.newTableName,
        //     },
        // };
        const params = {
            sourceTable: sourceDataInfo.value.name,
            sourceDatabaseUnid: sourceDataInfo.value.id,
            targetDatabaseUnid: targetDataInfo.value.id,
            customTargetTable: formData.value.newTableName,
        };

        const { data: res } = await createTable(params);

        if (res.success) {
            ElMessage.success(`新表 "${formData.value.newTableName}" 创建成功！`);

            // 重新获取目标表列表
            await getTargetTableList();

            // 从更新后的目标表列表中找到新创建的表
            const newTable = targetTableList.value.find(table => table.name === formData.value.newTableName);
            console.log('newTable', targetTableList.value, newTable, 'searching for:', formData.value.newTableName);
            if (newTable) {
                // 使用找到的表对象的comment作为目标表
                formData.value.targetTable = newTable.comment;
            } else {
                // 如果没找到，使用表名作为备选
                formData.value.targetTable = formData.value.newTableName;
            }

            // 隐藏结构警告
            showStructureWarning.value = false;

            // 重置isDisabled状态，允许表单提交
            isDisabled.value = false;

            // 清空新建表名
            formData.value.newTableName = '';
        } else {
            ElMessage.error(res.message || '创建表失败，请重试');
        }
    } catch (error) {
        console.error('创建表时出错:', error);
        ElMessage.error('创建表失败，请检查网络连接后重试');
    }
}
</script>
<template>
    <el-form ref="formRef" :model="formData" :rules="formRules" class="my_form_edit" label-width="100px">
        <div class="customer_write_form_box">
            <div class="customer_write_form_box_block">
                <div class="label-flex">待采集</div>
                <el-row>
                    <el-col :span="8">
                        <el-form-item label="数据源:" prop="sourceDatabase" required>
                            <el-select
                                v-model="formData.sourceDatabase"
                                @change="getSourceTableList"
                                placeholder="请选择"
                                style="width: 100%"
                                clearable
                            >
                                <el-option
                                    v-for="item in sourceDatabaseList"
                                    :key="item.id"
                                    :label="item.name"
                                    :value="item.name"
                                ></el-option>
                            </el-select>
                        </el-form-item>
                    </el-col>

                    <el-col :span="8">
                        <el-form-item label="数据表:" prop="sourceTable" required>
                            <el-select
                                v-model="formData.sourceTable"
                                @change="getColumnList()"
                                placeholder="请选择"
                                clearable
                            >
                                <el-option
                                    v-for="item in sourceTableList"
                                    :key="item.id"
                                    :label="item.comment"
                                    :value="item.comment"
                                ></el-option>
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>

                <el-row>
                    <el-col :span="8">
                        <el-form-item label="采集方式:" prop="aggregationType" required>
                            <el-select
                                v-model="formData.aggregationType"
                                placeholder="请选择"
                                style="width: 100%"
                                clearable
                            >
                                <el-option label="全量" value="全量"></el-option>
                                <el-option label="增量" value="增量"></el-option>
                            </el-select>
                        </el-form-item>
                    </el-col>
                    <el-col :span="8" v-if="formData.aggregationType && formData.aggregationType === '增量'">
                        <el-form-item label="增量机制:" prop="incrementMechanism" required>
                            <el-select
                                v-model="formData.incrementMechanism"
                                placeholder="请选择"
                                style="width: 100%"
                                clearable
                            >
                                <el-option
                                    v-for="item in incrementTypeList"
                                    :key="item.id"
                                    :label="item.dictValue"
                                    :value="item.dictValue"
                                >
                                    {{ item.dictValue }}
                                </el-option>
                            </el-select>
                        </el-form-item>
                    </el-col>
                    <el-col
                        :span="8"
                        v-if="
                            formData.aggregationType &&
                            formData.aggregationType === '增量' &&
                            formData.incrementMechanism
                        "
                    >
                        <el-form-item label="源表标识:" prop="sourceIdentifier">
                            <el-select v-model="formData.sourceIdentifier" placeholder="请选择" clearable>
                                <el-option
                                    v-for="item in sourceIdentifierList"
                                    :key="item.name"
                                    :label="item.comment ? item.comment : item.name"
                                    :value="item.name"
                                ></el-option>
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>

                <el-row
                    v-if="
                        formData.aggregationType &&
                        formData.aggregationType === '增量' &&
                        formData.incrementMechanism &&
                        formData.incrementMechanism === '按标识增量'
                    "
                >
                    <el-col :span="8">
                        <el-form-item label="待采集标识:" prop="pendingIdentifier">
                            <el-input v-model="formData.pendingIdentifier" placeholder="标识" clearable></el-input>
                        </el-form-item>
                    </el-col>
                    <el-col :span="8">
                        <el-form-item label="已采集标识:" prop="aggregatedIdentifier">
                            <el-input v-model="formData.aggregatedIdentifier" placeholder="标识" clearable></el-input>
                        </el-form-item>
                    </el-col>
                    <el-col :span="8"></el-col>
                </el-row>
            </div>
            <div class="customer_write_form_box_block">
                <div class="label-flex">目标采集</div>
                <el-row>
                    <el-col :span="8">
                        <el-form-item label="数据源:" prop="targetDatabase" required>
                            <el-select
                                v-model="formData.targetDatabase"
                                @change="getTargetTableList"
                                placeholder="请选择"
                                style="width: 100%"
                                clearable
                            >
                                <el-option
                                    v-for="item in targetDatabaseList"
                                    :key="item.id"
                                    :label="item.name"
                                    :value="item.name"
                                ></el-option>
                            </el-select>
                        </el-form-item>
                    </el-col>

                    <el-col :span="8">
                        <el-form-item label="数据表:" prop="targetTable" required>
                            <el-select
                                v-model="formData.targetTable"
                                @change="checkTableStructure"
                                placeholder="请选择"
                                style="width: 100%"
                                clearable
                            >
                                <el-option
                                    v-for="item in targetTableList"
                                    :key="item.id"
                                    :label="item.comment"
                                    :value="item.comment"
                                ></el-option>
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>

                <!-- 表结构差异提示和新增表名字段 -->
                <el-row v-if="showStructureWarning">
                    <el-col :span="24">
                        <div class="structure-warning">
                            <el-alert
                                title="检测到目标表和源表结构不一样，请填写新增表"
                                type="warning"
                                :closable="false"
                                show-icon
                            >
                                <template #default>
                                    <div class="structure-details">
                                        <p>
                                            <strong>源表字段数量：</strong>
                                            {{ sourceTableColumns.length }}
                                        </p>
                                        <p>
                                            <strong>目标表字段数量：</strong>
                                            {{ targetTableColumns.length }}
                                        </p>
                                    </div>
                                </template>
                            </el-alert>
                        </div>
                    </el-col>
                </el-row>

                <el-row v-if="showStructureWarning" class="new_table_row">
                    <el-col :span="8">
                        <el-form-item label="新建表名:" prop="newTableName" required class="new-table-form-item">
                            <el-input
                                v-model="formData.newTableName"
                                placeholder="请输入新建表名"
                                clearable
                                @input="validateNewTableName"
                            />
                        </el-form-item>
                    </el-col>
                    <el-col :span="8">
                        <div class="button-container ml-2">
                            <el-button type="primary" @click="confirmNewTable" :disabled="!formData.newTableName">
                                确认创建新表
                            </el-button>
                        </div>
                    </el-col>
                    <!-- <el-col :span="8">
                        <div class="button-container">
                            <el-button @click="showStructureWarning = false">取消</el-button>
                        </div>
                    </el-col> -->
                </el-row>
            </div>
        </div>
    </el-form>
</template>

<style scoped lang="scss">
.my_form_edit {
    font-size: 14px;
    margin-top: 10px;
    border-top: 1px solid #eaeaea;
    .label-flex {
        font-size: 16px;
        font-weight: 500;
        color: #333333;
        line-height: 24px;
        text-align: left;
        font-style: normal;
        margin-bottom: 10px;
    }

    .form-actions {
        display: flex;
        justify-content: center;
        gap: 12px;
        margin-top: 24px;
    }
    .new_table_row {
        width: 100%;

        .el-col {
            display: flex;
            align-items: center;
        }

        .new-table-form-item {
            margin-bottom: 0;
            width: 100%;

            :deep(.el-form-item__label) {
                line-height: 1;
                white-space: nowrap;
                padding-bottom: 0;
                margin-bottom: 0;
            }

            :deep(.el-form-item__content) {
                margin-left: 0 !important;
                display: flex;
                align-items: center;
            }
        }

        .button-container {
            display: flex;
            align-items: center;
            height: 40px; // 与 el-input 高度保持一致
            padding-top: 0;
        }
    }
    .structure-warning {
        margin: 16px 0;

        .el-alert {
            border-radius: 6px;
        }

        .structure-details {
            margin-top: 8px;

            p {
                margin: 4px 0;
                font-size: 13px;
                line-height: 1.4;

                strong {
                    color: #409eff;
                }
            }
        }
    }
}
</style>
