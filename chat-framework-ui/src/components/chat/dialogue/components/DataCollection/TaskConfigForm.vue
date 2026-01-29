<template>
    <div class="section-block">
        <div class="section-title">
            <span>采集配置</span>
        </div>

        <!-- 采集方式 -->
        <el-form-item label="采集方式:" required>
            <el-tag v-if="readonly" :type="getTagType(formData.swapType)" effect="dark">
                {{ getswapTypeText(formData.swapType) }}
            </el-tag>
            <div v-else class="radio-group">
                <el-radio
                    v-model="formData.swapType"
                    v-for="option in swapTypeOptions"
                    :key="option.dictKey"
                    :label="option.dictKey"
                    @change="handleswapTypeChange"
                    class="radio-item"
                >
                    {{ option.dictValue }}
                </el-radio>
            </div>
        </el-form-item>

        <!-- 目标表 -->
        <el-form-item label="目标表:" required>
            <el-select v-model="formData.targetTable" placeholder="请选择" style="width: 100%" :disabled="readonly">
                <el-option
                    v-for="item in targetTableList"
                    :key="item.id"
                    :label="item.name"
                    :value="item.id"
                ></el-option>
                <template v-if="targetTableList.length === 0">
                    <el-option disabled value="" label="暂无目标表数据"></el-option>
                </template>
            </el-select>
        </el-form-item>

        <!-- 增量模式下显示的字段 -->
        <template v-if="formData.swapType === '2'">
            <!-- 增量机制 -->
            <el-form-item label="增量机制:" required>
                <el-select
                    v-model="formData.incrementType"
                    placeholder="按标识增量"
                    @change="handleIncrementTypeChange"
                    class="full-width-input"
                    :disabled="readonly"
                >
                    <el-option
                        v-for="option in incrementTypeOptions"
                        :key="option.dictKey"
                        :label="option.dictValue"
                        :value="option.dictKey"
                    ></el-option>
                </el-select>
            </el-form-item>

            <!-- 源表标识字段 -->
            <el-form-item label="源表标识字段:">
                <el-select
                    v-model="formData.sourceIncrementField"
                    @change="handleSourceIncrementFieldChange"
                    placeholder="请选择"
                    class="full-width-input"
                    :disabled="readonly"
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
            <el-input v-model="formData.pendingMark" class="full-width-input" :readonly="readonly"></el-input>
        </el-form-item>

        <!-- 已采集标识 -->
        <el-form-item v-if="isShowAggMark" label="已采集标识:">
            <el-input v-model="formData.completedMark" class="full-width-input" :readonly="readonly"></el-input>
        </el-form-item>
    </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue';
import { getDictionary } from '@/api/system/dict';

defineOptions({
    name: 'TaskConfigForm',
});

/**
 * 组件属性定义
 */
defineProps({
    /**
     * 是否只读模式
     */
    readonly: {
        type: Boolean,
        default: true,
    },

    /**
     * 目标表列表
     */
    targetTableList: {
        type: Array,
        default: () => [],
    },
    /**
     * 源表字段列表
     */
    sourceTableColumn: {
        type: Array,
        default: () => [],
    },
});

/**
 * 使用 defineModel 进行双向绑定，绑定整个 formData 对象
 */
const formData = defineModel({
    type: Object,
    required: true,
});

// 响应式数据
const isShowAggMark = ref(false);
const swapTypeOptions = ref([]); // 采集方式选项
const incrementTypeOptions = ref([]); // 增量机制选项

/**
 * 计算属性 - 是否显示采集标识
 */
const shouldShowAggMark = computed(() => {
    return formData.value.swapType === '2' && formData.value.incrementType === '2';
});

/**
 * 监听采集方式变化
 */
watch(
    () => formData.value.swapType,
    newVal => {
        if (newVal === '2') {
            isShowAggMark.value = shouldShowAggMark.value;
        } else {
            isShowAggMark.value = false;
        }
    },
    { immediate: true }
);

/**
 * 监听增量类型变化
 */
watch(
    () => formData.value.incrementType,
    newVal => {
        if (formData.value.swapType === '2') {
            isShowAggMark.value = newVal === '2';
        }
    }
);

/**
 * 处理采集方式变更
 */
const handleswapTypeChange = val => {
    if (val === '2') {
        isShowAggMark.value = formData.value.incrementType === '2';
    } else {
        isShowAggMark.value = false;
    }
};

/**
 * 处理增量类型变更
 */
const handleIncrementTypeChange = val => {
    if (formData.value.swapType === '2') {
        isShowAggMark.value = val === '2';
    }
};

/**
 * 处理源表字段变更
 */
const handleSourceIncrementFieldChange = () => {
    // 使用 defineModel 后，值会自动同步，无需手动 emit
};

/**
 * 获取采集方式文本
 * @param {String} swapType 采集方式
 * @returns {String} 采集方式文本
 */
const getswapTypeText = swapType => {
    if (!swapType) return '未知';
    // 从字典选项中查找
    const option = swapTypeOptions.value.find(item => item.dictKey === swapType);
    return option ? option.dictValue : '未知';
};

/**
 * 获取标签类型
 * @param {Number} status 状态码
 * @returns {String} el-tag的type类型
 */
const getTagType = status => {
    const typeMap = {
        0: 'error',
        1: 'primary',
        2: 'warning',
        3: 'primary',
        4: 'info',
    };
    return typeMap[status] || 'info';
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
 * 获取字典列表
 */
const getDictList = async () => {
    // 并行获取所有字典数据
    const [collectTypeOpts, incrementTypeOpts] = await Promise.all([
        fetchDictionary('aggregationWay', [
            { dictKey: '1', dictValue: '全量' },
            { dictKey: '2', dictValue: '增量' },
        ]),
        fetchDictionary('incremental_mechanism', [
            { dictKey: '1', dictValue: '按时间增量' },
            { dictKey: '2', dictValue: '按标识增量' },
        ]),
    ]);

    swapTypeOptions.value = collectTypeOpts;
    incrementTypeOptions.value = incrementTypeOpts;
};

/**
 * 组件挂载时获取字典数据
 */
onMounted(() => {
    getDictList();
});
</script>

<style scoped lang="scss">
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
    }

    .full-width-input {
        width: 100%;
    }

    .radio-group {
        display: flex;
        align-items: center;

        .radio-item {
            margin-right: 20px;
        }
    }
}
</style>
