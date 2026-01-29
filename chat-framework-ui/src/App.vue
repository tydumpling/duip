<template>
    <router-view />
</template>

<script>
import { useTokenAutoRefresh } from '@/common/useTokenAutoRefresh';
// 启动token自动刷新
useTokenAutoRefresh();
</script>

<style>
html,
body,
#app {
    width: 100%;
    height: 100%;
}
</style>
