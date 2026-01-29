import { ref, reactive, computed, watch } from 'vue';
import { useFilesStore } from '@/components/chat/dialogue/store/modules/files';

/**
 * 确保 Pinia 已初始化
 */
const getFilesStore = () => useFilesStore();
export const DEFAULT_PROMPT = '请输入您想提的问题，@你想要的技能，使用各种能力';
export const WS1_PROMPT = '请输入您想提的问题，帮助您查询指标';

// 状态变量
export const dialogueId = ref(null); // 对话ID
export const messageId = ref(null); // 消息ID
export const messageList = ref([]); // 消息列表
export const senderValue = ref('');
export const senderRef = ref(null);
export const dialogInputRef = ref(null);
export const agentTreeRef = ref(null);
export const isExpandFrom = ref(true); // 是否显示头部组件表单
export const showHeaderFlog = ref(false); // 是否展示对话头部
export const isDeepThink = ref(true); // 是否深度思考
export const isShowSimpleTree = ref(false); // 是否展示/简单树
export const isShowFileList = ref(false); // 是否展示/文件列表
export const defaultWord = ref(DEFAULT_PROMPT); // 默认提示词
export const currentBusinessType = ref(''); // 当前业务类型

export const currentBusinessTypeName = ref('数据采集'); // 当前业务类型名称
export const senderInfo = reactive({
    headTitle: '',
    headerType: 'template', //展开头部显示的内容类型 template 模板  file 文件   image 图片
});
/**
 * 统一菜单配置数据
 * 整合 menuList、featureCards 等数据源
 */
export const menuList = [
    {
        name: '数据采集',
        indexTitle: '我要采集数据',
        info: '根据需求采集数据，查看采集情况',
        icon: 'cj',
        child: [
            {
                childName: '采集生成',
                childInfo: '根据您的需求进行数据采集',
                headTitle: '数据采集 - 采集生成',
                value: 'cj1',
                icon: 'cj',
            },
            {
                childName: '采集查询',
                childInfo: '查看已经完成的数据采集任务',
                headTitle: '数据采集 - 采集查询',
                value: 'cj2',
                icon: 'cj2',
            },
        ],
    },
    {
        name: '数据编目',
        indexTitle: '我要编目数据',
        info: '将数据生成目录，提供目录订阅',
        icon: 'sjbm',
        child: [
            {
                childName: '目录生成',
                childInfo: '根据类别信息对数据资源进行编目',
                headTitle: '数据编目 - 目录生成',
                value: 'catalog',
                icon: 'sjbm',
            },
            {
                childName: '目录查询',
                childInfo: '查询已经编目完成的数据资源',
                headTitle: '数据编目 - 目录查询',
                value: 'bm2',
                icon: 'sjbm',
            },
        ],
    },
    {
        name: '智能问数',
        indexTitle: '我要问数',
        info: '查询数据，生成可视化数据图表',
        icon: 'sjcx',
        child: [
            {
                childName: '问指标',
                childInfo: '帮助您用自然语言查询指标',
                headTitle: '智能问数 - 问指标',
                value: 'ws1',
                icon: 'wzb',
            },
            {
                childName: '模板问数',
                childInfo: '帮助您将数据导入您所需文本/表格文档模板',
                headTitle: '智能问数 - 模板问数',
                value: 'ws2',
                icon: 'mbws',
            },
            {
                childName: '数据画像',
                childInfo: '根据数据输入生成数据画像',
                headTitle: '智能问数 - 数据画像',
                value: 'ws3',
                icon: 'sjhx',
            },
        ],
    },
    {
        name: '智能服务',
        indexTitle: '我要生成服务',
        info: '根据需求生成接口，提供共享服务',
        icon: 'zngx',
        child: [
            {
                childName: '服务生成',
                childInfo: '根据需求生成服务接口',
                headTitle: '智能服务 - 服务生成',
                value: 'service',
                icon: 'zngx',
            },
            {
                childName: '服务查询',
                childInfo: '查询已发布的服务接口',
                headTitle: '智能服务 - 服务查询',
                value: 'service2',
                icon: 'zngx',
            },
        ],
    },
    {
        name: '知识库',
        indexTitle: '我的知识库',
        info: '上传文档解析，提供知识检索服务',
        icon: 'zsk',
        child: [
            {
                childName: '文档上传',
                childInfo: '根据文档解析成知识',
                headTitle: '知识库 - 文档上传',
                value: 'knowledgeFile',
                icon: 'wdsc',
            },
            {
                childName: '知识检索',
                childInfo: '检索已上传的文档知识',
                headTitle: '知识库 - 知识检索',
                value: 'knowledgeSearch',
                icon: 'zsjs',
            },
        ],
    },
];

export const isDisabled = ref(false);

// 当前文件列表 用于显示在消息框头部内容
export const currentFiles = ref([]);

// 是否有活跃的WebSocket或SSE连接
export const hasActiveConnections = ref(false);

// 标签相关状态
export const hasLabels = ref([]); // 已包含的标签
export const canLabels = ref([]); // 可被选择的标签

// 初始化表单数据
export const form = reactive({
    // 基本数据
    sourceDataSourceName: '',
    sourceDatabase: '',
    sourceTable: '',
    targetDataSource: '',
    targetDatabase: '',
    targetTable: '',
    // 采集配置
    aggregationType: '',
    incrementMechanism: '',
    sourceIdentifier: '',
    pendingIdentifier: '',
    aggregatedIdentifier: '',
    // 结构化数据目录字段
    resourceTitle: '',
    updateFrequency: '',
    resourceCategory: '',
    baseCategory: '',
    topicCategory: '',
    department: '',
    shareType: '',
    openType: '',
    shareCondition: '',
    shareReason: '',
    shareBasis: '',
    shareMethod: '',
    shareScope: '',
    // 文件相关
    fileName: '/上传文件',
    fileType: '数据一本帐',
    // 服务相关字段
    nameCn: '',
    name: '',
    context: '',
    methodType: '',
    dataSource: '',
    database: '',
    dataTable: '',
    fieldList: [],
    inParams: [],
    outParams: [],
});

watch(showHeaderFlog, v => {
    if (v) {
        senderRef.value.openHeader();
    } else {
        senderRef.value.closeHeader();
        getFilesStore().clear();
    }
});

/**
 * 对话选择功能状态管理
 * 管理选择模式的开启/关闭以及已选择的消息列表
 */

// 选择模式是否开启
const isSelectionMode = ref(false);

// 已选择的消息ID集合
const selectedMessages = ref(new Set());

/**
 * 修改提示文字
 */
const updateDefaultWord = value => {
    defaultWord.value = value;
};
/**
 * 切换选择模式
 */
const toggleSelectionMode = () => {
    isSelectionMode.value = !isSelectionMode.value;
    // 关闭选择模式时清空已选择的消息
    if (!isSelectionMode.value) {
        selectedMessages.value.clear();
    }
};

/**
 * 开启选择模式
 */
const enableSelectionMode = () => {
    isSelectionMode.value = true;
};

/**
 * 关闭选择模式
 */
const disableSelectionMode = () => {
    isSelectionMode.value = false;
    selectedMessages.value.clear();
};

/**
 * 选择消息
 * @param {string} messageId 消息ID
 */
const selectMessage = messageId => {
    selectedMessages.value.add(messageId);
    // 触发响应式更新
    selectedMessages.value = new Set(selectedMessages.value);
};

/**
 * 取消选择消息
 * @param {string} messageId 消息ID
 */
const unselectMessage = messageId => {
    selectedMessages.value.delete(messageId);
    // 触发响应式更新
    selectedMessages.value = new Set(selectedMessages.value);
};

/**
 * 切换消息选择状态
 * @param {string} messageId 消息ID
 */
const toggleMessageSelection = messageId => {
    if (selectedMessages.value.has(messageId)) {
        unselectMessage(messageId);
    } else {
        selectMessage(messageId);
    }
};

/**
 * 检查消息是否被选中
 * @param {string} messageId 消息ID
 * @returns {boolean}
 */
const isMessageSelected = messageId => {
    return selectedMessages.value.has(messageId);
};

/**
 * 全选所有消息
 * @param {Array} messageList 消息列表
 */
const selectAllMessages = messageList => {
    messageList.forEach(message => {
        if (message.id) {
            selectedMessages.value.add(message.id);
        }
    });
    // 触发响应式更新
    selectedMessages.value = new Set(selectedMessages.value);
};

/**
 * 取消全选
 */
const unselectAllMessages = () => {
    selectedMessages.value.clear();
    // 触发响应式更新
    selectedMessages.value = new Set(selectedMessages.value);
};

/**
 * 切换全选状态
 * @param {Array} messageList 消息列表
 */
const toggleSelectAll = messageList => {
    if (isAllSelected.value) {
        unselectAllMessages();
    } else {
        selectAllMessages(messageList);
    }
};

/**
 * 获取已选择的消息数量
 */
const selectedCount = computed(() => {
    return selectedMessages.value.size;
});

/**
 * 检查是否有消息被选中
 */
const hasSelectedMessages = computed(() => {
    return selectedMessages.value.size > 0;
});

/**
 * 检查是否全选（需要传入消息列表进行比较）
 */
const isAllSelected = computed(() => {
    // 这个计算属性需要在使用时传入消息列表进行比较
    return false; // 默认返回false，实际使用时需要在组件中重新计算
});

/**
 * 获取已选择的消息ID数组
 */
const selectedMessageIds = computed(() => {
    return Array.from(selectedMessages.value);
});

/**
 * 清空选择
 */
const clearSelection = () => {
    selectedMessages.value.clear();
    // 触发响应式更新
    selectedMessages.value = new Set(selectedMessages.value);
};

/**
 * 删除选中的消息
 * @param {Array} messageList 消息列表
 * @returns {Array} 过滤后的消息列表
 */
const deleteSelectedMessages = messageList => {
    const filteredList = messageList.filter(message => !selectedMessages.value.has(message.id));
    clearSelection();
    return filteredList;
};

export {
    // 状态
    isSelectionMode,
    selectedMessages,
    // 计算属性
    selectedCount,
    hasSelectedMessages,
    isAllSelected,
    selectedMessageIds,

    // 方法
    toggleSelectionMode,
    enableSelectionMode,
    disableSelectionMode,
    selectMessage,
    unselectMessage,
    toggleMessageSelection,
    isMessageSelected,
    selectAllMessages,
    unselectAllMessages,
    toggleSelectAll,
    clearSelection,
    deleteSelectedMessages,
    updateDefaultWord,
};
