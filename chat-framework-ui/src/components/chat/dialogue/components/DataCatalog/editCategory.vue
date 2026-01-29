<template>
    <div class="edit-category-container">
        <div class="form-container">
            <el-form
                :model="formData"
                label-position="right"
                :label-width="config.labelWidth || '91px'"
                class="custom-form"
            >
                <div class="form-row" v-for="(row, rowIndex) in formLayout" :key="rowIndex">
                    <template v-for="field in row" :key="field.key">
                        <el-form-item
                            v-if="!field.hidden"
                            :label="(field.label || getDefaultLabel(field.key)) + '：'"
                            :required="field.required !== false"
                            :class="{ 'empty-item': field.empty }"
                        >
                            <!-- 选择框 -->
                            <el-select
                                v-if="field.type === 'select'"
                                v-model="formData[field.key]"
                                :placeholder="field.placeholder || `请选择${field.label || getDefaultLabel(field.key)}`"
                                :disabled="readonly || field.disabled"
                                class="custom-select"
                            >
                                <el-option
                                    v-for="option in getOptions(field.key)"
                                    :key="option.value"
                                    :label="option.label"
                                    :value="option.value"
                                ></el-option>
                            </el-select>

                            <!-- 输入框 -->
                            <el-input
                                v-else-if="field.type === 'input'"
                                v-model="formData[field.key]"
                                :disabled="readonly || field.disabled"
                                :placeholder="field.placeholder || `请输入${field.label || getDefaultLabel(field.key)}`"
                                class="custom-input"
                            ></el-input>

                            <!-- 日期范围 -->
                            <div v-else-if="field.type === 'dateRange'" class="time-range-container">
                                <el-date-picker
                                    v-model="formData.startTime"
                                    type="date"
                                    :placeholder="field.startPlaceholder || '开始日期'"
                                    :disabled="readonly"
                                    class="custom-date-picker"
                                    value-format="YYYY-MM-DD"
                                ></el-date-picker>
                                <span class="time-separator">-</span>
                                <el-date-picker
                                    v-model="formData.endTime"
                                    type="date"
                                    :placeholder="field.endPlaceholder || '结束日期'"
                                    :disabled="readonly"
                                    class="custom-date-picker"
                                    value-format="YYYY-MM-DD"
                                ></el-date-picker>
                            </div>

                            <!-- 空白项 -->
                            <div v-else-if="field.empty"></div>
                        </el-form-item>
                    </template>
                </div>
            </el-form>

            <div class="form-actions" v-if="showActions">
                <el-button class="cancel-btn" @click="handleCancel">{{ config.cancelText || '取消' }}</el-button>
                <el-button type="primary" class="confirm-btn" @click="handleConfirm">
                    {{ config.confirmText || '确定' }}
                </el-button>
            </div>
        </div>
    </div>
</template>

<script setup name="editCategory">
import { ref, reactive, onMounted, computed, watch, nextTick } from 'vue';
import { ElMessage } from 'element-plus';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';
import { getDictionary } from '@/api/system/dict';
import {
    listTableBySource,
    selectAppSystem,
    selectDatabaseApi,
    selectDatabaseDetail,
    selectFileSystemList,
} from '@/api/chat/dialogue/data-catalog-util-api';
import { selectServiceList } from '@/api/chat/dialogue/data-service-util-api';
import { listFieldById } from '@/api/chat/dialogue/data-catalog-util-api';
import { editCategoryForm as formData, resItems } from '@/components/chat/dialogue/components/DataCatalog/righStore';

defineOptions({
    name: 'EditCategory',
});

const emit = defineEmits(['handleHide', 'confirm', 'tableFieldsUpdated', 'catalogTypeChanged']);

const props = defineProps({
    /**
     * 资源数据
     */
    data: {
        type: Object,
        default: () => ({}),
    },
    showActions: {
        type: Boolean,
        default: true,
    },
    /** 是否为只读模式 */
    readonly: {
        type: Boolean,
        default: false,
    },
    /**
     * 自定义配置
     */
    config: {
        type: Object,
        default: () => ({
            title: '修改资源类别信息',
            labelWidth: '91px',
            cancelText: '取消',
            confirmText: '确定',
            options: {},
        }),
    },
    /**
     * 字段布局配置
     */
    formConfig: {
        type: Array,
        default: null,
    },
});

// 获取右侧面板状态
const { updatePanelTitle, triggerComponentEvent } = useRightPanelStore();

/**
 * 初始化表单数据
 * @description 根据传入的数据初始化表单字段，直接使用entity字段名
 */
const initFormData = () => {
    const entity = props.data;
    if (!entity || Object.keys(entity).length === 0) return;

    // 直接使用entity字段名，无需映射
    const fields = [
        'catalogType',
        'sourceSystemId',
        'sourceDatabaseId',
        'sourceFileServerId',
        'sourceFolderPath',
        'serviceId',
        // 'sourceSchema',
        'sourceTableName',
        'dataRange',
        'dataLevel',
        'timeRange',
    ];

    // 批量设置字段值
    fields.forEach(field => {
        if (entity[field] !== undefined && entity[field] !== null) {
            formData[field] = entity[field];
        }
    });

    // 处理时间范围
    if (entity.timeRange && Array.isArray(entity.timeRange)) {
        formData.startTime = entity.timeRange[0];
        formData.endTime = entity.timeRange[1];
    }

    // 设置默认值配置
    if (props.config && props.config.defaultValues) {
        Object.entries(props.config.defaultValues).forEach(([key, value]) => {
            if (formData[key] === undefined || formData[key] === '') {
                formData[key] = value;
            }
        });
    }

    // 根据catalogType初始化表单布局
    if (formData.catalogType !== undefined && formData.catalogType !== null) {
        defaultFormLayout.value = getFormLayoutByCategory(formData.catalogType);
    }
};

/**
 * 处理数据库选择变化
 * @description 当选择数据库时，更新模式名称和表名选项，保留已有的表名（如果存在）
 */
const handleDatabaseChange = async databaseId => {
    if (!databaseId || databaseId === '数据库名称') return;

    try {
        const res = await selectDatabaseDetail({ id: databaseId });
        if (!res.data.data) return;

        const { type, dbName, username } = res.data.data;
        const schemaName = type === 0 ? dbName : username;

        formData.sourceSchema = type === 0 ? '' : username;
        defaultFormLayout.value[1][1].disabled = true;

        // 保存当前已有的表名（如果存在）
        const currentTableName = formData.sourceTableName;

        // 获取表名选项
        const tableRes = await listTableBySource({
            id: databaseId,
            schemaName: schemaName,
        });

        if (tableRes.data.data && tableRes.data.data.length > 0) {
            // 更新表名选项，格式为 "表名:注释" 或只显示表名
            defaultOptions.sourceTableName = tableRes.data.data.map(item => ({
                label: item.tableComment ? `${item.tableName}:${item.tableComment}` : item.tableName,
                value: item.tableName,
            }));

            // 检查当前表名是否在新的表列表中
            const tableExists = tableRes.data.data.some(item => item.tableName === currentTableName);

            if (currentTableName && tableExists) {
                // 如果已有表名且在新列表中，保持原有表名
                formData.sourceTableName = currentTableName;
            } else {
                // 如果没有表名或表名不在新列表中，选择第一个表
                const firstTable = tableRes.data.data[0];
                formData.sourceTableName = firstTable.tableName;
            }
        } else {
            // 如果没有表数据，清空表名选择
            formData.sourceTableName = '';
            defaultOptions.sourceTableName = [];
        }
    } catch (error) {
        console.error('获取数据库详情失败:', error);
    }
};

/**
 * 处理表名选择变化
 * @description 当选择表名时，获取表字段信息并更新到resItems
 */
const handleTableNameChange = async params => {
    try {
        // 获取表字段信息
        const columnsRes = await listFieldById(params);
        console.log('columnsRes', columnsRes);
        resItems.value = columnsRes.data.data;
    } catch (error) {
        ElMessage.error(error);
    }
};

/**
 * 获取表单布局配置
 * @description 根据目录类型返回对应的表单布局
 */
const getFormLayoutByCategory = categoryType => {
    const baseLayout = [
        { key: 'catalogType', label: '目录分类', type: 'select', required: true, isShow: true },
        // { key: 'sourceSystemId', label: '应用系统', type: 'select', required: true, isShow: true },
    ];

    switch (categoryType) {
        case 2: // 文件服务器
            return [
                baseLayout,
                [
                    { key: 'sourceFileServerId', label: '文件服务器', type: 'select', required: true, isShow: true },
                    { key: 'sourceFolderPath', label: '文件夹路径', type: 'input', required: false, isShow: true },
                ],
            ];
        case 3: // 接口服务
            return [
                baseLayout,
                [{ key: 'serviceId', label: '接口服务', type: 'select', required: true, isShow: true }],
            ];
        default: // 数据库
            return [
                baseLayout,
                [
                    { key: 'sourceDatabaseId', label: '来源数据库', type: 'select', required: true, isShow: true },
                    { key: 'dataLevel', label: '数据分级', type: 'select', required: true, isShow: true },
                    // { key: 'sourceSchema', label: '模式名称', type: 'input', required: false, isShow: true },
                ],
                [{ key: 'sourceTableName', label: '表名', type: 'select', required: true, isShow: true }],
            ];
    }
};

/**
 * 强制更新表单布局
 * @description 根据当前catalogType强制更新表单布局
 */
const forceUpdateLayout = () => {
    if (formData.catalogType !== undefined && formData.catalogType !== null) {
        console.log('强制更新布局，catalogType:', formData.catalogType);
        defaultFormLayout.value = getFormLayoutByCategory(formData.catalogType);
    }
};

// 监听 props.data 变化，重新初始化表单数据
// 注意：移除 deep: true 避免循环触发，只在 props.data 引用变化时才重新初始化
// 这样可以避免当用户修改基本信息后，切换目录分类导致数据被重置的问题
watch(
    () => props.data,
    (newVal, oldVal) => {
        // 只有当 props.data 的引用真正改变时才重新初始化
        // 避免因为 draftData 内部属性变化而触发重新初始化
        if (newVal && Object.keys(newVal).length > 0 && newVal !== oldVal) {
            initFormData();
        }
    },
    { immediate: true }
);

// 监听数据库变化
watch(
    () => formData.sourceDatabaseId,
    (newVal, oldVal) => {
        if (newVal !== oldVal && newVal) {
            handleDatabaseChange(newVal);
        }
    },
    { immediate: true }
);

// 监听目录类型变化
watch(
    () => formData.catalogType,
    (newVal, oldVal) => {
        if (newVal !== oldVal && newVal !== undefined && newVal !== null) {
            console.log('catalogType变化:', newVal, '更新布局');
            defaultFormLayout.value = getFormLayoutByCategory(newVal);
            console.log('defaultFormLayout', defaultFormLayout);
            // 触发catalogType变化事件，通知父组件
            emit('catalogTypeChanged', newVal);
        }
    },
    { immediate: true }
);

// 监听表名变化，获取表字段信息
watch(
    () => formData.sourceTableName,
    async (newVal, oldVal) => {
        if (newVal !== oldVal && newVal && formData.sourceDatabaseId) {
            const params = {
                id: formData.sourceDatabaseId,
                tableName: newVal,
                schemaName: formData.sourceSchema || '',
            };
            await handleTableNameChange(params);
        }
    },
    { immediate: true }
);

/**
 * 格式化字典数据
 * @description 将字典数据转换为下拉选项格式
 */
const formatDictData = data => {
    return data.map(item => ({
        value: Number(item.dictKey),
        label: item.dictValue,
    }));
};

/**
 * 格式化系统数据
 * @description 将系统数据转换为下拉选项格式
 */
const formatSystemData = data => {
    return data.map(item => ({
        value: item.id,
        label: item.name,
    }));
};

/**
 * 初始化选项数据
 * @description 批量加载所有下拉选项数据
 */
const initOptions = async () => {
    try {
        // 并行加载字典数据
        const [catalogRes, levelRes, rangeRes] = await Promise.all([
            getDictionary({ code: 'catalog_type' }),
            getDictionary({ code: 'data_level' }),
            getDictionary({ code: 'data_range' }),
        ]);

        defaultOptions.catalogType = formatDictData(catalogRes.data.data);
        defaultOptions.dataLevel = formatDictData(levelRes.data.data);
        defaultOptions.dataRange = formatDictData(rangeRes.data.data);

        // 并行加载系统数据
        const [appRes, dbRes, fileRes, serviceRes] = await Promise.all([
            selectAppSystem(),
            selectDatabaseApi(),
            selectFileSystemList(),
            selectServiceList(),
        ]);

        defaultOptions.sourceSystemId = formatSystemData(appRes.data.data);
        defaultOptions.sourceDatabaseId = formatSystemData(dbRes.data.data);
        defaultOptions.sourceFileServerId = formatSystemData(fileRes.data.data);
        defaultOptions.serviceId = formatSystemData(serviceRes.data.data);
    } catch (error) {
        console.error('初始化选项数据失败:', error);
        ElMessage.error('加载选项数据失败');
    }
};

// 初始化标题和选项数据
onMounted(async () => {
    updatePanelTitle(props.config.title || '修改资源类别信息');
    await initOptions();
    // 确保在选项数据加载完成后再初始化表单数据
    initFormData();
    // 强制更新布局，确保首次加载时结构正确
    forceUpdateLayout();
    // 如果初始化时已经有数据库ID，手动获取表列表
    // 使用 nextTick 确保 initFormData 已经完成，formData.sourceTableName 已经被设置
    await nextTick();
    if (formData.sourceDatabaseId) {
        await handleDatabaseChange(formData.sourceDatabaseId);
    }
});

// 默认表单布局配置
const defaultFormLayout = ref([
    [{ key: 'catalogType', label: '目录分类', type: 'select', required: true, isShow: true }],
    [
        { key: 'sourceDatabaseId', label: '来源数据库', type: 'select', required: true, isShow: true },
        // { key: 'sourceSchema', label: '模式名称', type: 'input', required: false, isShow: true },
    ],
    [{ key: 'sourceTableName', label: '表名', type: 'select', required: true, isShow: true }],
    [{ key: 'dataLevel', label: '数据分级', type: 'select', required: true, isShow: true }],
]);

// 当前使用的表单布局
const formLayout = computed(() => props.formConfig || defaultFormLayout.value);

// 默认选项配置
const defaultOptions = reactive({
    catalogType: [],
    sourceSystemId: [],
    sourceDatabaseId: [],
    sourceFileServerId: [],
    sourceTableName: [],
    dataRange: [],
    dataLevel: [],
    serviceId: [],
});

// 获取字段选项
const getOptions = key => {
    return props.config.options && props.config.options[key] ? props.config.options[key] : defaultOptions[key] || [];
};

// 获取默认标签
const getDefaultLabel = key => {
    const labelMap = {
        catalogType: '目录分类',
        // sourceSystemId: '应用系统',
        sourceDatabaseId: '来源数据库',
        // sourceSchema: '模式名称',
        sourceTableName: '表名',

        sourceFileServerId: '文件服务器',
        sourceFolderPath: '文件夹路径',
        serviceId: '接口服务',
    };
    return labelMap[key] || key;
};

/**
 * 处理表单提交
 * @description 构建提交数据并触发确认事件
 */
const handleConfirm = () => {
    // 构建提交数据，直接使用formData的字段
    const submitData = {
        // 保留原有数据
        ...props.data,
        // 直接使用formData的字段
        ...formData,
    };

    // 处理时间范围
    if (formData.startTime && formData.endTime) {
        submitData.timeRange = [formData.startTime, formData.endTime];
    }

    // 自定义字段映射
    if (props.config.fieldMapping) {
        Object.entries(props.config.fieldMapping).forEach(([sourceKey, targetKey]) => {
            if (formData[sourceKey] !== undefined) {
                submitData[targetKey] = formData[sourceKey];
            }
        });
    }

    emit('confirm', submitData);
    triggerComponentEvent('confirm', submitData);
    emit('handleHide');
};

/**
 * 取消操作
 * @description 触发取消事件并关闭面板
 */
const handleCancel = () => {
    emit('handleHide');
    triggerComponentEvent('cancel');
};
</script>

<style lang="scss" scoped>
:deep(.el-input__wrapper) {
    border-radius: 6px;
    background: #f4f9fe;
}

.edit-category-container {
    padding: 20px;
    overflow: auto;

    .form-container {
        max-width: 900px;
        margin: 0 auto;

        .custom-form {
            .form-row {
                display: flex;
                margin-bottom: 5px;
                gap: 30px;

                .el-form-item {
                    flex: 1;
                    margin-bottom: 15px;
                    min-width: 0; /* 防止内容溢出 */
                }

                .empty-item {
                    // 空的表单项，用于保持两列布局
                    display: none;
                }
            }

            :deep(.el-form-item) {
                .el-form-item__label {
                    color: #606266;
                    font-size: 14px;
                    text-align: right;
                    margin-right: 8px;
                    padding: 0;
                    white-space: nowrap; /* 防止标签换行 */

                    &::before {
                        color: #f56c6c;
                        margin-right: 4px;
                    }
                }

                .el-form-item__content {
                    width: 100%;
                }
            }

            :deep(.custom-select),
            :deep(.custom-input) {
                width: 100%;
                border-radius: 4px;

                .el-input__wrapper {
                    box-shadow: 0 0 0 1px #dcdfe6 inset;
                }

                // 下拉箭头样式
                .el-input__suffix {
                    color: #909399;
                }
            }

            .time-range-container {
                display: flex;
                align-items: center;

                .time-separator {
                    padding: 0 5px;
                    color: #606266;
                }

                :deep(.custom-date-picker) {
                    flex: 1;
                    width: calc(50% - 10px);
                    border-radius: 4px;

                    .el-input__wrapper {
                        box-shadow: 0 0 0 1px #dcdfe6 inset;
                    }
                }
            }
        }

        .form-actions {
            margin-top: 30px;
            text-align: center;
            display: flex;
            justify-content: center;
            gap: 20px;

            .cancel-btn,
            .confirm-btn {
                min-width: 80px;
                padding: 8px 20px;
                font-size: 14px;
                border-radius: 4px;
            }

            .cancel-btn {
                background: $bg;
                border-color: #dcdfe6;
                color: #606266;
            }

            .confirm-btn {
                background-color: #1890ff;
                border-color: #1890ff;
            }
        }
    }
}
</style>
