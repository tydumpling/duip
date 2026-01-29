<template>
    <div class="section-block">
        <div class="section-title">
            <span>数据源配置</span>
        </div>
        <!-- 任务名称 -->
        <el-form-item label="任务名称:" required>
            <el-input
                v-model="formData.taskName"
                placeholder=""
                class="full-width-input"
                :readonly="readonly"
            ></el-input>
        </el-form-item>
        <!-- 来源数据源 -->
        <el-form-item label="来源数据源:" required>
            <el-tag v-if="readonly" :type="getTagType(formData.sourceDatabase)" effect="dark">
                {{ getSourceDatabaseName(formData.sourceDatabase) }}
            </el-tag>
            <el-select v-else v-model="formData.sourceDatabase" placeholder="请选择来源数据源" style="width: 100%">
                <el-option
                    v-for="item in sourceDatabaseList"
                    :key="item.id"
                    :label="item.name"
                    :value="item.id"
                ></el-option>
            </el-select>
        </el-form-item>
        <!-- 目标数据源 -->
        <el-form-item label="目标数据源:" required>
            <el-tag v-if="readonly" :type="getTagType(formData.targetDatabase)" effect="dark">
                {{ getTargetDatabaseName(formData.targetDatabase) }}
            </el-tag>
            <el-select v-else v-model="formData.targetDatabase" placeholder="请选择目标数据源" style="width: 100%">
                <el-option
                    v-for="item in targetDatabaseList"
                    :key="item.id"
                    :label="item.name"
                    :value="item.id"
                ></el-option>
            </el-select>
        </el-form-item>
    </div>
</template>

<script setup>
defineOptions({
    name: 'DataSourceConfig',
});

const props = defineProps({
    readonly: {
        type: Boolean,
        default: true,
    },
    sourceDatabaseList: {
        type: Array,
        default: () => [],
    },
    targetDatabaseList: {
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

/**
 * 获取来源数据源名称
 * @param {string} id - 数据源ID
 * @returns {string} 数据源名称
 */
const getSourceDatabaseName = id => {
    const item = props.sourceDatabaseList.find(item => item.id === id);
    return item ? item.name : '未知数据源';
};

/**
 * 获取目标数据源名称
 * @param {string} id - 数据源ID
 * @returns {string} 数据源名称
 */
const getTargetDatabaseName = id => {
    const item = props.targetDatabaseList.find(item => item.id === id);
    return item ? item.name : '未知数据源';
};

/**
 * 获取标签类型
 * @param {string} value - 值
 * @returns {string} 标签类型
 */
const getTagType = value => {
    return value ? 'primary' : 'info';
};
</script>

<style scoped lang="scss">
.section-block {
    margin-bottom: 20px;
    padding: 16px;
    background: #f8f9fa;
    border-radius: 8px;
    border: 1px solid #e9ecef;

    .section-title {
        font-size: 16px;
        font-weight: 600;
        color: #333;
        margin-bottom: 16px;
        padding-bottom: 8px;
    }
}

.full-width-input {
    width: 100%;
}

.readonly {
    .el-input,
    .el-select {
        pointer-events: none;
    }
}
</style>
