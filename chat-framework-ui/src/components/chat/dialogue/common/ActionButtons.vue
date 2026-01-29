<template>
    <div v-if="show" class="action-buttons flex-center">
        <el-tooltip
            v-for="button in buttons"
            :key="button.key"
            :content="button.tooltip"
            :disabled="!button.tooltip || !(button.disabled || disabled)"
            placement="top"
        >
            <el-button
                :type="button.type"
                :size="button.size"
                :disabled="button.disabled || disabled"
                @click="handleButtonClick(button)"
            >
                <i v-if="button.icon" :class="button.icon"></i>
                {{ button.text }}
            </el-button>
        </el-tooltip>
    </div>
</template>

<script setup>
defineOptions({
    name: 'ActionButtons',
});

/**
 * @description 通用操作按钮组件，支持配置多个按钮
 */
defineProps({
    /** 是否显示操作按钮 */
    show: {
        type: Boolean,
        default: true,
    },
    /** 按钮配置数组 */
    buttons: {
        type: Array,
        default: () => [
            {
                key: 'edit',
                text: '修改',
                type: 'info',
                icon: 'el-icon-cpu',
                size: 'default',
                disabled: false,
            },
            {
                key: 'confirm',
                text: '确认',
                type: 'primary',
                icon: 'el-icon-check',
                size: 'default',
                disabled: false,
            },
        ],
    },
    /** 是否禁用所有按钮 */
    disabled: {
        type: Boolean,
        default: false,
    },
});

const emit = defineEmits(['button-click']);

/**
 * @description 处理按钮点击事件
 * @param {Object} button - 按钮配置对象
 */
const handleButtonClick = button => {
    emit('button-click', button);
};
</script>

<style scoped lang="scss">
.action-buttons {
    gap: 12px;
    padding: 16px 0;
    border-top: 1px solid #e4e7ed;
    margin-top: 24px;

    .el-button {
        padding: 8px 20px;
        font-size: 13px;
        border-radius: 6px;

        i {
            margin-right: 6px;
        }
    }
}
</style>
