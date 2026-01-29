<template>
    <thinkingContentStep :stepTitle="stepTitle" :lastStep="true">
        <template #content>
            <div class="form-container">
                <!-- 文本填充表单 -->
                <div class="text-form">
                    <div class="text-line">
                        <span class="text-label">*</span>
                        <span class="text-content">该资源目录是</span>
                        <el-popover
                            v-model:visible="popoverVisible.category"
                            placement="bottom-start"
                            :width="300"
                            trigger="manual"
                            :disabled="messageStatus !== ''"
                        >
                            <template #reference>
                                <span
                                    class="text-placeholder"
                                    :class="{ 'has-value': formData.catalogType }"
                                    @mouseenter="handleMouseEnter('category')"
                                    @mouseleave="handleMouseLeave('category')"
                                >
                                    【{{ getCategoryLabel() || '类别名' }}】
                                </span>
                            </template>
                            <div @mouseenter="handleMouseEnter('category')" @mouseleave="handleMouseLeave('category')">
                                <el-select
                                    v-model="activeCategory"
                                    placeholder="请选择类别"
                                    clearable
                                    filterable
                                    style="width: 100%"
                                    @focus="handleSelectFocus('category')"
                                    @blur="handleSelectBlur('category')"
                                    @visible-change="handleSelectVisibleChange('category', $event)"
                                    @change="handleCategoryChange"
                                >
                                    <el-option
                                        v-for="item in categoryOptions"
                                        :key="item.value"
                                        :label="item.label"
                                        :value="item.value"
                                    />
                                </el-select>
                            </div>
                        </el-popover>
                        <span class="text-content">类别，</span>

                        <!-- 结构化数据字段 -->
                        <template v-if="categoryType === 'structured'">
                            <span class="text-label">*</span>
                            <span class="text-content">来源数据库是</span>
                            <el-popover
                                v-model:visible="popoverVisible.database"
                                placement="bottom-start"
                                :width="300"
                                trigger="manual"
                                :disabled="messageStatus !== ''"
                            >
                                <template #reference>
                                    <span
                                        class="text-placeholder"
                                        :class="{ 'has-value': formData.sourceDatabaseId }"
                                        @mouseenter="handleMouseEnter('database')"
                                        @mouseleave="handleMouseLeave('database')"
                                    >
                                        【{{ getDatabaseLabel() || '数据库' }}】
                                    </span>
                                </template>
                                <div
                                    @mouseenter="handleMouseEnter('database')"
                                    @mouseleave="handleMouseLeave('database')"
                                >
                                    <el-select
                                        v-model="formData.sourceDatabaseId"
                                        placeholder="请选择来源数据库"
                                        clearable
                                        filterable
                                        style="width: 100%"
                                        @focus="handleSelectFocus('database')"
                                        @blur="handleSelectBlur('database')"
                                        @visible-change="handleSelectVisibleChange('database', $event)"
                                        @change="handleDatabaseChange"
                                    >
                                        <el-option
                                            v-for="item in databaseOptions"
                                            :key="item.value"
                                            :label="item.label"
                                            :value="item.value"
                                        />
                                    </el-select>
                                </div>
                            </el-popover>
                            <!-- <span class="text-content">模式名称</span>
                            <el-popover
                                v-model:visible="popoverVisible.schema"
                                placement="bottom-start"
                                :width="300"
                                trigger="manual"
                                :disabled="messageStatus !== ''"
                            >
                                <template #reference>
                                    <span
                                        class="text-placeholder"
                                        :class="{ 'has-value': formData.sourceSchema }"
                                        @mouseenter="handleMouseEnter('schema')"
                                        @mouseleave="handleMouseLeave('schema')"
                                    >
                                        【{{ formData.sourceSchema || '模式名称' }}】
                                    </span>
                                </template>
                                <div @mouseenter="handleMouseEnter('schema')" @mouseleave="handleMouseLeave('schema')">
                                    <el-input
                                        v-model="formData.sourceSchema"
                                        placeholder="请输入模式名称"
                                        clearable
                                        @focus="handleSelectFocus('schema')"
                                        @blur="handleSelectBlur('schema')"
                                        @input="handleSchemaChange"
                                    />
                                </div>
                            </el-popover> -->
                            <span class="text-content">，</span>
                            <span class="text-label">*</span>
                            <span class="text-content">数据表是</span>
                            <el-popover
                                v-model:visible="popoverVisible.table"
                                placement="bottom-start"
                                :width="300"
                                trigger="manual"
                                :disabled="messageStatus !== '' || !formData.sourceDatabaseId"
                            >
                                <template #reference>
                                    <span
                                        class="text-placeholder"
                                        :class="{ 'has-value': formData.sourceTableName }"
                                        @mouseenter="handleMouseEnter('table')"
                                        @mouseleave="handleMouseLeave('table')"
                                    >
                                        【{{ formData.sourceTableName || '表名' }}】
                                    </span>
                                </template>
                                <div @mouseenter="handleMouseEnter('table')" @mouseleave="handleMouseLeave('table')">
                                    <el-select
                                        v-model="formData.sourceTableName"
                                        placeholder="请选择表名"
                                        clearable
                                        filterable
                                        style="width: 100%"
                                        :loading="tableLoading"
                                        @focus="handleSelectFocus('table')"
                                        @blur="handleSelectBlur('table')"
                                        @visible-change="handleSelectVisibleChange('table', $event)"
                                        @change="handleSelectChange('table')"
                                    >
                                        <el-option
                                            v-for="item in tableOptions"
                                            :key="item.value"
                                            :label="item.label"
                                            :value="item.value"
                                        />
                                    </el-select>
                                </div>
                            </el-popover>
                            <span class="text-content">，</span>
                        </template>

                        <!-- 非结构化数据字段 -->
                        <template v-if="categoryType === 'unstructured'">
                            <span class="text-label">*</span>
                            <span class="text-content">文件服务器是</span>
                            <el-popover
                                v-model:visible="popoverVisible.fileServer"
                                placement="bottom-start"
                                :width="300"
                                trigger="manual"
                                :disabled="messageStatus !== ''"
                            >
                                <template #reference>
                                    <span
                                        class="text-placeholder"
                                        :class="{ 'has-value': formData.sourceFileServerId }"
                                        @mouseenter="handleMouseEnter('fileServer')"
                                        @mouseleave="handleMouseLeave('fileServer')"
                                    >
                                        【{{ getFileServerLabel() || '文件服务器' }}】
                                    </span>
                                </template>
                                <div
                                    @mouseenter="handleMouseEnter('fileServer')"
                                    @mouseleave="handleMouseLeave('fileServer')"
                                >
                                    <el-select
                                        v-model="formData.sourceFileServerId"
                                        placeholder="请选择文件服务器"
                                        clearable
                                        filterable
                                        style="width: 100%"
                                        @focus="handleSelectFocus('fileServer')"
                                        @blur="handleSelectBlur('fileServer')"
                                        @visible-change="handleSelectVisibleChange('fileServer', $event)"
                                        @change="handleSelectChange('fileServer')"
                                    >
                                        <el-option
                                            v-for="item in fileSystemOptions"
                                            :key="item.value"
                                            :label="item.label"
                                            :value="item.value"
                                        />
                                    </el-select>
                                </div>
                            </el-popover>
                            <span class="text-content">，</span>
                        </template>

                        <!-- 接口数据字段 -->
                        <template v-if="categoryType === 'interface'">
                            <span class="text-label">*</span>
                            <span class="text-content">服务是</span>
                            <el-popover
                                v-model:visible="popoverVisible.service"
                                placement="bottom-start"
                                :width="300"
                                trigger="manual"
                                :disabled="messageStatus !== ''"
                            >
                                <template #reference>
                                    <span
                                        class="text-placeholder"
                                        :class="{ 'has-value': formData.serviceId }"
                                        @mouseenter="handleMouseEnter('service')"
                                        @mouseleave="handleMouseLeave('service')"
                                    >
                                        【{{ getServiceLabel() || '服务' }}】
                                    </span>
                                </template>
                                <div
                                    @mouseenter="handleMouseEnter('service')"
                                    @mouseleave="handleMouseLeave('service')"
                                >
                                    <el-select
                                        v-model="formData.serviceId"
                                        placeholder="请选择服务"
                                        clearable
                                        filterable
                                        style="width: 100%"
                                        @focus="handleSelectFocus('service')"
                                        @blur="handleSelectBlur('service')"
                                        @visible-change="handleSelectVisibleChange('service', $event)"
                                        @change="handleSelectChange('service')"
                                    >
                                        <el-option
                                            v-for="item in serviceOptions"
                                            :key="item.value"
                                            :label="item.label"
                                            :value="item.value"
                                        />
                                    </el-select>
                                </div>
                            </el-popover>
                            <span class="text-content">，</span>
                        </template>

                        <!-- 数据分级（通用） -->
                        <span v-if="categoryType === 'structured'">
                            <span class="text-content">数据分级</span>
                            <el-popover
                                v-model:visible="popoverVisible.dataLevel"
                                placement="bottom-start"
                                :width="300"
                                trigger="manual"
                                :disabled="messageStatus !== ''"
                            >
                                <template #reference>
                                    <span
                                        class="text-placeholder"
                                        :class="{ 'has-value': formData.dataLevel }"
                                        @mouseenter="handleMouseEnter('dataLevel')"
                                        @mouseleave="handleMouseLeave('dataLevel')"
                                    >
                                        【{{ getDataLevelLabel() || '级别' }}】
                                    </span>
                                </template>
                                <div
                                    @mouseenter="handleMouseEnter('dataLevel')"
                                    @mouseleave="handleMouseLeave('dataLevel')"
                                >
                                    <el-select
                                        v-model="formData.dataLevel"
                                        placeholder="请选择数据分级"
                                        clearable
                                        filterable
                                        style="width: 100%"
                                        @focus="handleSelectFocus('dataLevel')"
                                        @blur="handleSelectBlur('dataLevel')"
                                        @visible-change="handleSelectVisibleChange('dataLevel', $event)"
                                        @change="handleSelectChange('dataLevel')"
                                    >
                                        <el-option
                                            v-for="item in dataLevelOptions"
                                            :key="item.value"
                                            :label="item.label"
                                            :value="item.value"
                                        />
                                    </el-select>
                                </div>
                            </el-popover>
                        </span>
                    </div>
                </div>

                <!-- 生成数据编目任务按钮 -->
                <div v-if="showButton" class="btn-container">
                    <el-button
                        type="primary"
                        :disabled="isButtonDisabled || messageStatus !== ''"
                        class="generate-btn"
                        @click="handleGenerateTask"
                    >
                        <img src="/chat/dialogue/task_btnimg.png" class="btn-icon" />
                        {{ buttonText }}
                    </el-button>
                </div>
            </div>
        </template>
    </thinkingContentStep>
</template>

<script setup>
import { ref, reactive, onMounted, computed, watch } from 'vue';
import { getDictionary } from '@/api/system/dict';
import {
    selectDatabaseApi,
    selectFileSystemList,
    listTableBySource,
    nameCheck,
} from '@/api/chat/dialogue/data-catalog-util-api';
import { selectServiceList } from '@/api/chat/dialogue/data-service-util-api';
import thinkingContentStep from '@/components/chat/dialogue/common/thinkingContentStep.vue';
import { useDialogueHandler } from '@/components/chat/dialogue/hooks/useDialogueHandler';
import { generateDialogueMsg, reply } from '@/api/chat/dialogue/index.js';
import { useDialogueServiceStore } from '@/components/chat/dialogue/hooks/useSystemResponse';
import { useSessionStore } from '@/components/chat/dialogue/store/modules/session';
import { useUserStore } from '@/components/chat/dialogue/store/modules/user';
import { publicPath } from '@/components/chat/dialogue/store/main.js';
import { ElMessage } from 'element-plus';

defineOptions({
    name: 'CreateTask',
});

// 目录分类选项
const categoryOptions = ref([]);

// 数据库选项
const databaseOptions = ref([]);

// 文件系统选项
const fileSystemOptions = ref([]);

// 服务选项
const serviceOptions = ref([]);

// 数据分级选项
const dataLevelOptions = ref([]);

// 表选项（根据来源数据库动态获取）
const tableOptions = ref([]);

// 目录分类选中状态
const activeCategory = ref(''); // 默认空值

// 消息状态
const messageStatus = ref('');

// Popover 显示状态
const popoverVisible = reactive({
    category: false,
    database: false,
    schema: false,
    table: false,
    fileServer: false,
    service: false,
    dataLevel: false,
});

// 表加载状态
const tableLoading = ref(false);

// 控制每个字段的弹出框隐藏定时器
const hideTimer = ref({});

// 跟踪用户是否正在与选择器交互
const isInteracting = ref({});

// Props
const props = defineProps({
    /**
     * 组件标题
     */
    title: {
        type: String,
        default: '资源类别信息配置',
    },
    /**
     * 是否显示按钮
     */
    showButton: {
        type: Boolean,
        default: true,
    },
    /**
     * 按钮文本
     */
    buttonText: {
        type: String,
        default: '生成数据编目任务',
    },
    stepTitle: {
        type: String,
        default: '资源类别信息配置',
    },
    /**
     * 数据对象
     */
    data: {
        type: Object,
        default: () => ({}),
    },
});

// 事件
const emit = defineEmits(['generate-task']);

// Store
const dialogueHandler = useDialogueHandler();
const DialogueService = useDialogueServiceStore();
const sessionStore = useSessionStore();
const userStore = useUserStore();

/**
 * @description 获取类别标签
 */
const getCategoryLabel = () => {
    const item = categoryOptions.value.find(opt => opt.value === formData.catalogType);
    return item?.label || '';
};

/**
 * @description 获取数据库标签
 */
const getDatabaseLabel = () => {
    const item = databaseOptions.value.find(opt => opt.value === formData.sourceDatabaseId);
    return item?.label || '';
};

/**
 * @description 获取文件服务器标签
 */
const getFileServerLabel = () => {
    const item = fileSystemOptions.value.find(opt => opt.value === formData.sourceFileServerId);
    return item?.label || '';
};

/**
 * @description 获取服务标签
 */
const getServiceLabel = () => {
    const item = serviceOptions.value.find(opt => opt.value === formData.serviceId);
    return item?.label || '';
};

/**
 * @description 获取数据分级标签
 */
const getDataLevelLabel = () => {
    const item = dataLevelOptions.value.find(opt => opt.value === formData.dataLevel);
    return item?.label || '';
};

/**
 * @description 根据目录分类值判断类型
 */
const categoryType = computed(() => {
    // 根据实际业务逻辑判断，这里需要根据字典值映射到对应的类型
    // 假设：1=结构化数据, 2=非结构化数据, 3=接口数据
    const categoryMap = {
        1: 'structured',
        2: 'unstructured',
        3: 'interface',
    };
    return categoryMap[activeCategory.value] || 'structured';
});

// 统一的表单数据对象（字段名与传入数据的 entity 字段名保持一致）
const formData = reactive({
    catalogType: '', // 目录分类
    sourceDatabaseId: '', // 来源数据库ID（结构化）
    sourceSchema: '', // 模式名称（结构化）
    sourceTableName: '', // 表名（结构化）
    sourceFileServerId: '', // 文件服务器ID（非结构化）
    sourceFolderPath: '', // 文件夹路径（非结构化）
    serviceId: '', // 服务ID（接口）
    dataLevel: '', // 数据分级（通用）
});

/**
 * @description 获取字典数据
 */
const getDict = async key => {
    let dict = [];
    try {
        const res = await getDictionary({ code: key });
        if (res.data?.data) {
            res.data.data.forEach(item => {
                dict.push({
                    label: item.dictValue,
                    value: Number(item.dictKey),
                });
            });
        }
        return dict;
    } catch (error) {
        console.error(`获取字典 ${key} 失败:`, error);
        return [];
    }
};

/**
 * @description 获取数据库列表
 */
const selectDatabase = async () => {
    let dict = [];
    try {
        const res = await selectDatabaseApi();
        if (res.data?.data) {
            res.data.data.forEach(item => {
                dict.push({
                    label: item.name,
                    value: item.id,
                });
            });
        }
        return dict;
    } catch (error) {
        console.error('获取数据库列表失败:', error);
        return [];
    }
};

/**
 * @description 获取服务列表
 */
const selectServices = async () => {
    let dict = [];
    try {
        const res = await selectServiceList({ auditStatus: 5 });
        if (res.data?.data) {
            res.data.data.forEach(item => {
                dict.push({
                    label: item.name,
                    value: item.id,
                });
            });
        }
        return dict;
    } catch (error) {
        console.error('获取服务列表失败:', error);
        return [];
    }
};

/**
 * @description 获取文件系统列表
 */
const selectFileSystems = async () => {
    let dict = [];
    try {
        const res = await selectFileSystemList();
        if (res.data?.data) {
            res.data.data.forEach(item => {
                dict.push({
                    label: item.name,
                    value: item.id,
                });
            });
        }
        return dict;
    } catch (error) {
        console.error('获取文件系统列表失败:', error);
        return [];
    }
};

/**
 * @description 根据来源数据库获取表列表
 */
const getTableList = async () => {
    if (!formData.sourceDatabaseId) {
        tableOptions.value = [];
        formData.sourceTableName = '';
        return;
    }

    tableLoading.value = true;
    try {
        const res = await listTableBySource({
            id: formData.sourceDatabaseId,
            schemaName: formData.sourceSchema || '',
        });

        if (res.data?.data && res.data.data.length > 0) {
            tableOptions.value = res.data.data.map(item => ({
                label: item.tableComment ? `${item.tableName}:${item.tableComment}` : item.tableName,
                value: item.tableName,
            }));
        } else {
            tableOptions.value = [];
            formData.sourceTableName = '';
        }
    } catch (error) {
        console.error('获取表列表失败:', error);
        tableOptions.value = [];
        formData.sourceTableName = '';
    } finally {
        tableLoading.value = false;
    }
};

/**
 * @description 初始化所有枚举数据
 */
const initEnumData = async () => {
    try {
        // 并行获取所有数据
        const [categories, dbs, services, fileSystems, levels] = await Promise.all([
            getDict('catalog_type'),
            selectDatabase(),
            selectServices(),
            selectFileSystems(),
            getDict('data_level'),
        ]);

        categoryOptions.value = categories;
        databaseOptions.value = dbs;
        serviceOptions.value = services;
        fileSystemOptions.value = fileSystems;
        dataLevelOptions.value = levels;

        // 如果有目录分类选项，设置默认选中第一个
        if (categoryOptions.value.length > 0 && !formData.catalogType) {
            activeCategory.value = categoryOptions.value[0].value;
            formData.catalogType = categoryOptions.value[0].value;
        }
    } catch (error) {
        console.error('初始化枚举数据失败:', error);
    }
};

/**
 * @description 处理鼠标进入事件
 */
const handleMouseEnter = fieldKey => {
    // 清除隐藏定时器
    if (hideTimer.value[fieldKey]) {
        clearTimeout(hideTimer.value[fieldKey]);
        hideTimer.value[fieldKey] = null;
    }
    // 显示弹出框
    popoverVisible[fieldKey] = true;
};

/**
 * @description 处理鼠标离开事件
 */
const handleMouseLeave = fieldKey => {
    // 如果用户正在与选择器交互，不隐藏弹出框
    if (isInteracting.value[fieldKey]) {
        return;
    }
    // 设置延迟隐藏
    hideTimer.value[fieldKey] = setTimeout(() => {
        // 再次检查是否正在交互
        if (!isInteracting.value[fieldKey]) {
            popoverVisible[fieldKey] = false;
        }
    }, 300);
};

/**
 * @description 处理选择器获得焦点
 */
const handleSelectFocus = fieldKey => {
    isInteracting.value[fieldKey] = true;
    // 清除隐藏定时器
    if (hideTimer.value[fieldKey]) {
        clearTimeout(hideTimer.value[fieldKey]);
        hideTimer.value[fieldKey] = null;
    }
};

/**
 * @description 处理选择器失去焦点
 */
const handleSelectBlur = fieldKey => {
    // 延迟设置交互状态为false，给用户时间重新聚焦
    setTimeout(() => {
        isInteracting.value[fieldKey] = false;
    }, 200);
};

/**
 * @description 处理选择器下拉框显示状态变化
 */
const handleSelectVisibleChange = (fieldKey, visible) => {
    if (visible) {
        // 下拉框打开时，设置交互状态
        isInteracting.value[fieldKey] = true;
        // 清除隐藏定时器
        if (hideTimer.value[fieldKey]) {
            clearTimeout(hideTimer.value[fieldKey]);
            hideTimer.value[fieldKey] = null;
        }
    } else {
        // 下拉框关闭时，延迟设置交互状态为false
        setTimeout(() => {
            isInteracting.value[fieldKey] = false;
        }, 300);
    }
};

/**
 * @description 处理类别变化
 */
const handleCategoryChange = () => {
    formData.catalogType = activeCategory.value;
    handleSelectChange('category');
    // 切换类别时清空相关字段
    if (categoryType.value === 'structured') {
        formData.sourceFileServerId = '';
        formData.sourceFolderPath = '';
        formData.serviceId = '';
    } else if (categoryType.value === 'unstructured') {
        formData.sourceDatabaseId = '';
        formData.sourceSchema = '';
        formData.sourceTableName = '';
        formData.serviceId = '';
    } else if (categoryType.value === 'interface') {
        formData.sourceDatabaseId = '';
        formData.sourceSchema = '';
        formData.sourceTableName = '';
        formData.sourceFileServerId = '';
        formData.sourceFolderPath = '';
    }
};

/**
 * @description 处理数据库变化
 */
const handleDatabaseChange = () => {
    handleSelectChange('database');
    formData.sourceTableName = '';
    tableOptions.value = [];
    if (formData.sourceDatabaseId) {
        getTableList();
    }
};

/**
 * @description 处理模式名称变化
 */
const handleSchemaChange = () => {
    handleInputChange('schema');
    formData.sourceTableName = '';
    tableOptions.value = [];
    if (formData.sourceDatabaseId) {
        getTableList();
    }
};

/**
 * @description 处理选择器值变化
 */
const handleSelectChange = fieldKey => {
    // 用户选择完成后，立即清除交互状态
    isInteracting.value[fieldKey] = false;
    // 延迟隐藏弹出框，给用户看到选择结果的时间
    setTimeout(() => {
        popoverVisible[fieldKey] = false;
    }, 200);
};

/**
 * @description 处理输入框值变化
 */
const handleInputChange = fieldKey => {
    // 输入框内容变化时，延迟清除交互状态
    isInteracting.value[fieldKey] = false;
    // 延迟隐藏弹出框
    setTimeout(() => {
        popoverVisible[fieldKey] = false;
    }, 200);
};

// 监听目录分类变化，同步到 formData
watch(
    () => activeCategory.value,
    newVal => {
        formData.catalogType = newVal;
    }
);

// 监听来源数据库变化，动态加载表列表（作为备用，主要逻辑在 formConfig 的 onChange 中）
watch(
    () => formData.sourceDatabaseId,
    (newVal, oldVal) => {
        if (oldVal !== newVal && newVal) {
            // 如果选择了新的数据库，获取对应的表列表
            getTableList();
        }
    }
);

// 组件挂载时获取所有枚举数据
onMounted(async () => {
    await initEnumData();
    // 如果有传入的数据，直接赋值到 formData（字段名已保持一致）
    if (props.data?.result?.entity) {
        Object.assign(formData, props.data.result.entity);
        if (formData.catalogType) activeCategory.value = formData.catalogType;
        if (formData.sourceDatabaseId) await getTableList();
    }
    messageStatus.value = props.data?.messageStatus ?? '';
});

/**
 * @description 检查表单是否有效
 */
const isFormValid = computed(() => {
    const type = categoryType.value;
    const validators = {
        structured: () => !!(formData.sourceDatabaseId && formData.sourceTableName),
        unstructured: () => !!formData.sourceFileServerId,
        interface: () => !!formData.serviceId,
    };
    return validators[type]?.() ?? false;
});

/**
 * @description 按钮是否禁用
 */
const isButtonDisabled = computed(() => !isFormValid.value);

/**
 * @description 处理生成任务
 */
const handleGenerateTask = async () => {
    if (isButtonDisabled.value || messageStatus.value !== '') return;
    let name = props.data?.result?.entity.name;
    const result = await nameCheck({ catalogName: name });
    // 如果返回 code 为 400 或 success 为 false，说明目录名称已存在
    console.log('🚀 ~ handleConfirm ~ result:', result);
    if (!result.success) {
        ElMessage.warning('资源名称已存在,请重新输入');
        return;
    }
    // 验证表单
    if (!isFormValid.value) {
        console.error('表单验证失败: 必填项未填写');
        return;
    }

    messageStatus.value = 'generating';

    const userMessage = '生成资源目录';
    const { dialogueId } = sessionStore;
    const { user_id: userId } = userStore.userInfo;

    // 构建发送数据对象
    const data = {
        actionCode: 'catalogSourceGenAction',
        msg: userMessage,
        dialogueId,
        userId,
        entity: props.data?.result?.entity ?? {},
        params: {
            catalogType: formData.catalogType,
            database: formData.sourceDatabaseId,
            schema: formData.sourceSchema,
            tableName: formData.sourceTableName,
            dataLevel: formData.dataLevel,
            fileServer: formData.sourceFileServerId,
            filePath: formData.sourceFolderPath,
            service: formData.serviceId,
            preMessageId: props.data?.messageId,
        },
    };

    // 添加用户消息到对话
    DialogueService.addUserQuestion(userMessage);

    try {
        const res = await generateDialogueMsg(data);
        if (res.data.code !== 200) {
            messageStatus.value = '';
            return;
        }

        data.messageId = res.data.data.messageId;
        dialogueHandler.replySendWs(data);

        try {
            await reply(data);
            // 这里不要调用实际生成的方法！
            // emit('generate-task', formData);
        } catch (error) {
            console.error('生成任务失败:', error);
            messageStatus.value = '';
        }
    } catch (error) {
        console.error('生成任务失败:', error);
        messageStatus.value = '';
    }
};
</script>

<style scoped lang="scss">
.form-container {
    padding: 20px;
    background-color: #f5f7fa;
    border-radius: 4px;
}

.text-form {
    margin-bottom: 24px;
    font-size: 14px;
    color: #606266;
}

.text-line {
    display: block;
    width: 100%;
    margin-bottom: 12px;
    line-height: 1.8;
    word-wrap: break-word;
    word-break: break-all;
}

.text-label {
    color: #f56c6c;
    margin-right: 2px;
    font-size: 14px;
    line-height: 1.8;
    display: inline;
}

.text-content {
    color: #606266;
    font-size: 14px;
    line-height: 1.8;
    display: inline;
}

.text-placeholder {
    color: #409eff;
    cursor: pointer;
    padding: 0 4px;
    margin: 0 2px;
    transition: all 0.2s;
    font-size: 14px;
    line-height: 1.8;
    display: inline;
    position: relative;

    &:hover {
        color: #66b1ff;
    }

    &.has-value {
        color: #409eff;
        font-weight: normal;
    }
}

.btn-container {
    display: flex;
    justify-content: center;
    margin-top: 20px;
}

.generate-btn {
    height: 28px;
    padding: 0px 16px;
    font-size: 14px;
    gap: 4px;
    background: linear-gradient(90deg, #00c8ff 0%, #1570ef 100%);
    border-radius: 14px;
    border: none;

    &:hover,
    &:focus {
        background: linear-gradient(90deg, #00b8ef 0%, #0f60df 100%);
    }

    &:disabled {
        opacity: 0.6;
        cursor: not-allowed;
    }
}

.btn-icon {
    margin-right: 8px;
    vertical-align: middle;
}
</style>
