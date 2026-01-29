<template>
    <div>result系统信息</div>
</template>

<script setup name="systemInfo">
import { publicPath } from '@/components/chat/dialogue/store/main.js';

/**
 * 系统信息组件
 * 展示政策发布数据采集任务的系统后台信息
 */

// 定义emit函数
const emit = defineEmits(['handleHide']);

/**
 * 关闭对话框
 */
const handleClose = () => {
    emit('handleHide', false);
};
</script>

<style lang="scss" scoped></style>
