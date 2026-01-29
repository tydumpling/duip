<script setup>
import { inject } from 'vue';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';
import { pageRightContainer } from '@/components/chat/dialogue';

/**
 * @description 右侧面板组件，负责渲染当前选中的右侧内容
 */
defineOptions({
    name: 'RightPanel',
});

// 获取右侧面板状态
const rightPanelStore = useRightPanelStore();
const { currentComponent, componentProps, componentEvents, rightPanelTitle } = storeToRefs(rightPanelStore);
const { hideRightPanel } = rightPanelStore;

// 获取组件映射表
const componentMap = inject('componentMap');
</script>

<template>
    <div class="container_agent_qa_box_r">
        <pageRightContainer :title="rightPanelTitle" :icons="componentProps.icons">
            <template v-if="componentProps.iconSlot" #icon>
                <component :is="componentProps.iconSlot" v-bind="componentProps.iconSlotProps" />
            </template>
            <!-- 使用动态组件渲染右侧内容 -->

            <keep-alive>
                <component
                    :is="componentMap[currentComponent]"
                    v-bind="componentProps"
                    @handleHide="hideRightPanel"
                    v-on="componentEvents"
                ></component>
            </keep-alive>
        </pageRightContainer>
    </div>
</template>

<style lang="scss" scoped>
.container_agent_qa_box_r {
    height: 100%;
    display: flex;
    flex-direction: column;
}
</style>
