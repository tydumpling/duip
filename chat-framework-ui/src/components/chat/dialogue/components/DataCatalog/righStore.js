import { reactive, ref } from 'vue';
import { useUserStore } from '@/components/chat/dialogue/store/modules/user';
import { useSessionStore } from '@/components/chat/dialogue/store/modules/session.js';
import { reply } from '@/api/chat/dialogue/index.js';
import { selectDatabaseApi, listTableBySource, listFieldById } from '@/api/chat/dialogue/data-catalog-util-api';
import { ElMessage } from 'element-plus';

const userStore = useUserStore();
const sessionStore = useSessionStore();
export const ToolConfig = reactive({
    infoData: [
        { label: '部门ID', value: '' },
        { label: '目录状态', value: '' },
        { label: '创建时间', value: '' },
    ],
    itemsPerRow: 2,
    title: '目录信息查询工具',
});

export const previewData = ref({});
export const displayData = ref({});
export const url = ref('');
/**
 * @description 存储每个消息对应的列表数据
 * 使用 shallowRef 以便在 Map 更新时能触发响应式更新
 * key 为 messageId, value 为列表数据数组
 */
export const checkDetailListMap = ref(new Map());

/**
 * @description 更新 checkDetailListMap 中的数据，确保响应式更新
 * @param {String} messageId 消息ID
 * @param {Array} list 列表数据
 */
export const updateCheckDetailList = (messageId, list) => {
    // 创建新的 Map 实例以触发响应式更新
    const newMap = new Map(checkDetailListMap.value);
    newMap.set(messageId, list);
    checkDetailListMap.value = newMap;
};

export const currentMessageId = ref('');
// 查看详情当前数据项
export const currentViewItem = ref(null);
/**
 * 表单数据
 * @description 表单的所有字段数据
 */
export const form = reactive({
    name: '', // 资源标题
    updateCycle: '', // 更新周期
    // resType: '', // 属性分类
    // baseType: '', // 基础分类
    subjectType: '', // 主题分类
    deptId: '', // 部门
    shareType: '', // 共享类型
    shareCondition: '', // 共享条件
    shareWay: '', // 共享方式
    shareRange: '', // 共享范围
    shareBasis: '', // 共享依据
    openType: '', // 开放类型
    shareReason: '', // 不共享理由
});
// 表单数据
/**
 * @description 编辑资源类别表单数据
 */
export const editCategoryForm = reactive({
    catalogType: '', // 目录分类
    sourceSystemId: '', // 应用系统
    sourceDatabaseId: '', // 来源数据库
    sourceFileServerId: '', // 文件服务器
    sourceFolderPath: '', // 文件夹路径
    serviceId: '', // 接口服务
    // sourceSchema: '', // 模式名称
    sourceTableName: '', // 表名
    // dataRange: '', // 数据范围
    dataLevel: '', // 数据分级
    // timeRange: '', // 时间范围
    startTime: '', // 开始时间
    endTime: '', // 结束时间
});
// 采集和目录查看详情 接口更新数据
export const updatePreviewData = async options => {
    if (!options.actionCode) {
        return Promise.reject(new Error('actionCode is required'));
    }
    const reqParams = {
        actionCode: options.actionCode || 'catalogUpdateAction',
        msg: options.msg || '创建表',
        userId: userStore.userInfo.user_id,
        dialogueId: sessionStore.dialogueId,
        messageId: options.messageId || sessionStore.messageId,
        params: options.params,
    };
    const { data: res } = await reply(reqParams);
    return res;
};

export const resItems = ref([]);

/**
 * @description 数据源信息管理
 * 提供数据源、数据表、字段的中文名称获取功能
 */
export const useDataSourceInfo = () => {
    /**
     * 数据源选项列表
     */
    const dataSourceOptions = ref([]);

    /**
     * 数据表选项列表（按数据源缓存）
     */
    const dataTableOptionsMap = ref(new Map());

    /**
     * 字段选项列表（按数据源+数据表缓存）
     */
    const fieldListOptionsMap = ref(new Map());

    /**
     * @description 获取数据源列表
     */
    const getDataSourceList = async () => {
        try {
            const res = await selectDatabaseApi();
            if (res.data.data) {
                dataSourceOptions.value = res.data.data.map(item => ({
                    label: item.name, // 中文显示名称
                    value: item.id, // 保存时使用ID
                    id: item.id,
                }));
            }
            return dataSourceOptions.value;
        } catch (error) {
            ElMessage.error('获取数据源列表失败');
            return [];
        }
    };

    /**
     * @description 获取数据源对应的数据表列表
     * @param {String|Number} dataSourceId - 数据源ID或名称（兼容旧数据）
     * @param {String} schemaName - 模式名称（可选）
     */
    const getDatabaseTables = async (dataSourceId, schemaName = '') => {
        if (!dataSourceId) {
            return [];
        }

        const cacheKey = `${dataSourceId}_${schemaName || ''}`;

        // 如果已缓存，直接返回
        if (dataTableOptionsMap.value.has(cacheKey)) {
            return dataTableOptionsMap.value.get(cacheKey);
        }

        try {
            // 根据数据源ID或名称找到对应的数据源
            let selectedDataSource = dataSourceOptions.value.find(
                item => item.id == dataSourceId || item.value == dataSourceId
            );
            // 如果没找到，可能是旧数据（名称），尝试通过名称查找
            if (!selectedDataSource) {
                selectedDataSource = dataSourceOptions.value.find(item => item.label === dataSourceId);
            }
            if (!selectedDataSource) {
                // ElMessage.warning('未找到选中的数据源');
                return [];
            }

            const res = await listTableBySource({
                id: selectedDataSource.id,
                schemaName: schemaName || '',
            });

            let tableOptions = [];
            if (res.data && res.data.data) {
                tableOptions = res.data.data.map(item => {
                    const tableName = item.tableName || item.name;
                    const tableComment = item.tableComment || '';
                    // 如果有中文注释，label 格式为 "表名:中文描述"，否则只显示表名或注释
                    const label =
                        tableComment && tableComment !== tableName
                            ? `${tableName}:${tableComment}`
                            : tableComment || tableName;
                    return {
                        label: label,
                        value: tableName,
                        name: tableName,
                        comment: tableComment,
                    };
                });
            }

            // 缓存结果
            dataTableOptionsMap.value.set(cacheKey, tableOptions);
            return tableOptions;
        } catch (error) {
            console.error('获取数据表列表失败:', error);
            return [];
        }
    };

    /**
     * @description 获取数据表对应的字段列表
     * @param {String|Number} dataSourceId - 数据源ID或名称（兼容旧数据）
     * @param {String} tableName - 数据表名称
     * @param {String} schemaName - 模式名称（可选）
     */
    const getTableFields = async (dataSourceId, tableName, schemaName = '') => {
        if (!dataSourceId || !tableName) {
            return [];
        }

        const cacheKey = `${dataSourceId}_${tableName}_${schemaName || ''}`;

        // 如果已缓存，直接返回
        if (fieldListOptionsMap.value.has(cacheKey)) {
            return fieldListOptionsMap.value.get(cacheKey);
        }

        try {
            // 根据数据源ID或名称找到对应的数据源
            let selectedDataSource = dataSourceOptions.value.find(
                item => item.id == dataSourceId || item.value == dataSourceId
            );
            // 如果没找到，可能是旧数据（名称），尝试通过名称查找
            if (!selectedDataSource) {
                selectedDataSource = dataSourceOptions.value.find(item => item.label === dataSourceId);
            }
            if (!selectedDataSource) {
                // ElMessage.warning('未找到选中的数据源');
                return [];
            }

            const res = await listFieldById({
                id: selectedDataSource.id,
                tableName: tableName,
                schemaName: schemaName || '',
            });

            let fieldOptions = [];
            if (res.data && res.data.data) {
                fieldOptions = res.data.data.map(field => ({
                    label: field.columnComment || `${field.columnName}:${field.columnRemarks || field.columnName}`,
                    value: field.columnName,
                    name: field.columnName,
                    comment: field.columnRemarks || field.columnName,
                }));
            }

            // 缓存结果
            fieldListOptionsMap.value.set(cacheKey, fieldOptions);
            return fieldOptions;
        } catch (error) {
            console.error('获取字段列表失败:', error);
            ElMessage.error('获取字段列表失败');
            return [];
        }
    };

    /**
     * @description 根据数据源ID获取中文显示名称
     * @param {String|Number} dataSourceId - 数据源ID或名称（兼容旧数据）
     */
    const getDataSourceLabel = dataSourceId => {
        if (!dataSourceId) return '';
        // 优先通过ID查找
        let item = dataSourceOptions.value.find(item => item.id == dataSourceId || item.value == dataSourceId);
        // 如果没找到，可能是旧数据（名称），尝试通过名称查找
        if (!item) {
            item = dataSourceOptions.value.find(item => item.label === dataSourceId);
        }
        return item ? item.label : String(dataSourceId);
    };

    /**
     * @description 根据数据源ID获取数据源ID（保持不变，用于兼容）
     * @param {String|Number} dataSourceId - 数据源ID或名称（兼容旧数据）
     */
    const getDataSourceNameById = dataSourceId => {
        if (!dataSourceId) return '';
        // 优先通过ID查找
        let item = dataSourceOptions.value.find(item => item.id == dataSourceId || item.value == dataSourceId);
        // 如果没找到，可能是旧数据（名称），尝试通过名称查找，并返回对应的ID
        if (!item) {
            item = dataSourceOptions.value.find(item => item.label === dataSourceId);
        }
        return item ? item.id : dataSourceId;
    };

    /**
     * @description 根据数据源ID获取中文显示名称
     * @param {String|Number} dataSourceId - 数据源ID
     */
    const getDataSourceLabelById = dataSourceId => {
        if (!dataSourceId) return '';
        const item = dataSourceOptions.value.find(item => item.id == dataSourceId);
        return item ? item.label : String(dataSourceId);
    };

    /**
     * @description 根据数据源名称和数据表名称获取中文显示名称
     * @param {String} dataSourceName - 数据源名称
     * @param {String} tableName - 数据表名称
     * @param {String} schemaName - 模式名称（可选）
     * @param {Boolean} showTableName - 是否显示表名（格式：表名:中文描述），默认false只显示中文描述
     */
    const getTableLabel = async (dataSourceName, tableName, schemaName = '', showTableName = false) => {
        if (!dataSourceName || !tableName) return tableName || '';
        const tables = await getDatabaseTables(dataSourceName, schemaName);
        const item = tables.find(item => item.value === tableName);
        if (item) {
            // 如果需要显示表名，返回 "表名:中文描述" 格式，否则只返回中文描述或表名
            if (showTableName && item.comment && item.comment !== item.name && item.comment !== item.value) {
                return `${item.value}:${item.comment}`;
            }
            // 优先返回中文描述，如果没有则返回表名
            return item.comment || item.value || tableName;
        }
        return tableName;
    };

    /**
     * @description 根据数据源名称、数据表名称和字段名称获取中文显示名称
     * @param {String} dataSourceName - 数据源名称
     * @param {String} tableName - 数据表名称
     * @param {String} fieldName - 字段名称
     * @param {String} schemaName - 模式名称（可选）
     */
    const getFieldLabel = async (dataSourceName, tableName, fieldName, schemaName = '') => {
        if (!dataSourceName || !tableName || !fieldName) return fieldName || '';
        const fields = await getTableFields(dataSourceName, tableName, schemaName);
        const item = fields.find(item => item.value === fieldName);
        return item ? item.label : fieldName;
    };

    /**
     * @description 根据字段名称列表获取中文显示名称列表（用于多选字段）
     * @param {String} dataSourceName - 数据源名称
     * @param {String} tableName - 数据表名称
     * @param {Array} fieldNames - 字段名称数组
     * @param {String} schemaName - 模式名称（可选）
     */
    const getFieldLabels = async (dataSourceName, tableName, fieldNames, schemaName = '') => {
        if (!Array.isArray(fieldNames) || fieldNames.length === 0) return [];
        const fields = await getTableFields(dataSourceName, tableName, schemaName);
        return fieldNames.map(fieldName => {
            const item = fields.find(item => item.value === fieldName);
            return item ? item.label : fieldName;
        });
    };

    /**
     * @description 清空缓存
     */
    const clearCache = () => {
        dataTableOptionsMap.value.clear();
        fieldListOptionsMap.value.clear();
    };

    return {
        dataSourceOptions,
        getDataSourceList,
        getDatabaseTables,
        getTableFields,
        getDataSourceLabel,
        getDataSourceNameById,
        getDataSourceLabelById,
        getTableLabel,
        getFieldLabel,
        getFieldLabels,
        clearCache,
    };
};
