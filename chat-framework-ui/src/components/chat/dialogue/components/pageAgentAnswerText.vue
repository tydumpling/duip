<template>
    <div class="task-container">
        <p v-if="data">
            {{ data }}
        </p>
        <p v-else>
            企业政策是指企业在经营过程中制定的一些旨在促进企业发展、保护企业利益、规范企业行为、提高企业竞争力等方面的政策措施。
        </p>
    </div>
</template>

<script setup name="pageAgentAnswerText">
/**
 * 文本回答组件
 * 显示纯文本格式的回答内容
 */

import { defineProps } from 'vue';

const props = defineProps({
    /**
     * 要显示的文本数据
     */
    data: {
        type: String,
        default: '',
    },
});
</script>

<style lang="scss" scoped></style>
