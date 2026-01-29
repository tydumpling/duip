<template>
    <thinkingContentStep :stepTitle="stepTitle" :lastStep="true">
        <template #content>
            <div class="form-container">
                <!-- 目录分类选择 -->
                <div class="category-selector">
                    <span class="form-label">目录分类:</span>
                    <el-radio-group v-model="activeCategory" size="medium" :disabled="messageStatus !== ''">
                        <el-radio-button v-for="item in categoryOptions" :key="item.value" :label="item.value">
                            {{ item.label }}
                        </el-radio-button>
                    </el-radio-group>
                </div>

                <Cform
                    ref="formRef"
                    v-model="formData"
                    :form-config="formConfig"
                    :options-map="optionsMap"
                    :rules="formRules"
                    :label-width="'120px'"
                    :gutter="20"
                    :readonly="messageStatus !== ''"
                />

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
import { selectDatabaseApi, selectFileSystemList, listTableBySource } from '@/api/chat/dialogue/data-catalog-util-api';
import { selectServiceList } from '@/api/chat/dialogue/data-service-util-api';
import Cform from '@/components/chat/dialogue/common/Cform/index.vue';
import thinkingContentStep from '@/components/chat/dialogue/common/thinkingContentStep.vue';
import { useDialogueHandler } from '@/components/chat/dialogue/hooks/useDialogueHandler';
import { generateDialogueMsg, reply } from '@/api/chat/dialogue/index.js';
import { useDialogueServiceStore } from '@/components/chat/dialogue/hooks/useSystemResponse';
import { useSessionStore } from '@/components/chat/dialogue/store/modules/session';
import { useUserStore } from '@/components/chat/dialogue/store/modules/user';
import { publicPath } from '@/components/chat/dialogue/store/main.js';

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

// 表单引用
const formRef = ref(null);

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

// 选项数据映射，传递给 Cform
const optionsMap = computed(() => ({
    categoryOptions: categoryOptions.value,
    databaseOptions: databaseOptions.value,
    tableOptions: tableOptions.value,
    fileSystemOptions: fileSystemOptions.value,
    serviceOptions: serviceOptions.value,
    dataLevelOptions: dataLevelOptions.value,
}));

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
 * @description 表单验证规则
 */
const formRules = computed(() => {
    const type = categoryType.value;
    const rules = {};

    if (type === 'structured') {
        rules.sourceDatabaseId = [{ required: true, message: '请选择来源数据库', trigger: 'change' }];
        rules.sourceTableName = [{ required: true, message: '请选择表名', trigger: 'change' }];
    } else if (type === 'unstructured') {
        rules.sourceFileServerId = [{ required: true, message: '请选择文件服务器', trigger: 'change' }];
    } else if (type === 'interface') {
        rules.serviceId = [{ required: true, message: '请选择服务', trigger: 'change' }];
    }

    return rules;
});

/**
 * @description 数据分级字段配置（公共配置）
 */
const dataLevelField = {
    name: '数据分级',
    field: 'dataLevel',
    type: 'select',
    required: false,
    span: 12,
    optionsSource: 'dataLevelOptions',
    props: { placeholder: '请选择数据分级', clearable: true },
};

/**
 * @description 表单配置
 */
const formConfig = computed(() => {
    const type = categoryType.value;
    const isStructured = type === 'structured';
    const isUnstructured = type === 'unstructured';
    const isInterface = type === 'interface';
    const loadTableList = () => {
        formData.sourceTableName = '';
        tableOptions.value = [];
        if (formData.sourceDatabaseId) getTableList();
    };

    return [
        // 结构化数据字段
        {
            name: '来源数据库',
            field: 'sourceDatabaseId',
            type: 'select',
            required: isStructured,
            row: 1,
            span: 12,
            optionsSource: 'databaseOptions',
            props: { placeholder: '请选择来源数据库', clearable: true },
            showWhen: () => isStructured,
            onChange: loadTableList,
        },
        {
            name: '模式名称',
            field: 'sourceSchema',
            type: 'input',
            required: false,
            row: 1,
            span: 12,
            props: { placeholder: '请输入模式名称', clearable: true },
            showWhen: () => isStructured,
            onChange: loadTableList,
        },
        {
            name: '表名',
            field: 'sourceTableName',
            type: 'select',
            required: isStructured,
            row: 2,
            span: 12,
            optionsSource: 'tableOptions',
            props: { placeholder: '请选择表名', clearable: true },
            showWhen: () => isStructured,
        },
        { ...dataLevelField, row: 2, showWhen: () => isStructured },
        // 非结构化数据字段
        {
            name: '文件服务器',
            field: 'sourceFileServerId',
            type: 'select',
            required: isUnstructured,
            row: 1,
            span: 12,
            optionsSource: 'fileSystemOptions',
            props: { placeholder: '请选择文件服务器', clearable: true },
            showWhen: () => isUnstructured,
        },
        {
            name: '文件夹路径',
            field: 'sourceFolderPath',
            type: 'input',
            required: false,
            row: 1,
            span: 12,
            props: { placeholder: '请输入文件夹路径', clearable: true },
            showWhen: () => isUnstructured,
        },
        { ...dataLevelField, row: 2, showWhen: () => isUnstructured },
        // 接口数据字段
        {
            name: '服务',
            field: 'serviceId',
            type: 'select',
            required: isInterface,
            row: 1,
            span: 12,
            optionsSource: 'serviceOptions',
            props: { placeholder: '请选择服务', clearable: true },
            showWhen: () => isInterface,
        },
        { ...dataLevelField, row: 1, showWhen: () => isInterface },
    ];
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

    // 验证表单
    try {
        await formRef.value?.validate();
    } catch (error) {
        console.error('表单验证失败:', error);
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
    background-color: #fff;
    border-radius: 4px;
}

.category-selector {
    margin-bottom: 24px;
    display: flex;
    align-items: center;
    gap: 12px;
}

.form-label {
    font-size: 14px;
    color: #606266;
    white-space: nowrap;
}

.form-row {
    display: flex;
    align-items: flex-start;
    gap: 24px;
    margin-bottom: 8px;
    flex-wrap: wrap;
}

/* 调整表单项目样式 */
:deep(.el-form-item) {
    margin-bottom: 12px;
}

:deep(.el-form-item__label) {
    color: #606266;
    font-size: 14px;
    padding-right: 12px;
}

:deep(.el-select),
:deep(.el-input) {
    width: 240px;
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
