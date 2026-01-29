<template>
    <div class="header-self-wrap" v-if="senderInfo.headerType === 'template'">
        <div class="dialogue-input-title">
            <div class="business-type-selector">
                <el-dropdown @command="handleSelectOptionChange" trigger="click" placement="top">
                    <span class="el-dropdown-link">
                        {{ senderInfo.headTitle }}
                        <el-icon class="el-icon--right">
                            <ArrowDown />
                        </el-icon>
                    </span>
                    <template #dropdown>
                        <el-dropdown-menu>
                            <el-dropdown-item
                                v-for="(option, index) in SELECT_OPTION"
                                :key="index"
                                :command="option.value"
                            >
                                {{ option.childName }}
                            </el-dropdown-item>
                        </el-dropdown-menu>
                    </template>
                </el-dropdown>
                <!-- 智能问数业务类型提示 -->
                <span class="data-ask-tip ml-2">
                    <el-icon><Paperclip /></el-icon>
                    <span v-if="currentBusinessType.includes('ws2')">可使用"/"指令查看文件列表</span>
                </span>
            </div>
            <div class="flex items-center">
                <Icon :name="currentFormComponent ? 'contraction' : ''" @click="toggleHeader" />
                <div class="divider-line"></div>
                <el-icon @click="handleClose" :size="16">
                    <Close />
                </el-icon>
            </div>
        </div>

        <transition name="expand">
            <div class="header-self-content" v-if="isExpandFrom">
                <!-- 表单组件 -->
                <keep-alive v-if="currentFormComponent">
                    <component :is="currentFormComponent"></component>
                </keep-alive>
            </div>
        </transition>
    </div>
    <div class="file-list-wrap w-full h-40" v-if="senderInfo.headerType === 'file'">
        <div class="flex flex-col gap-2">
            <div class="file-header flex justify-between items-center mb-2 mt-2">
                <p>
                    <span class="text-sm">上传文件大小</span>
                    <span class="text-sm text-ex">(不超过2MB文件或图片)</span>
                </p>
                <el-icon @click="handleClose" :size="16">
                    <Close />
                </el-icon>
            </div>
            <common-FileUploadList @close="handleClose"></common-FileUploadList>
        </div>
    </div>
</template>
<script setup>
import { computed } from 'vue';
import {
    currentBusinessType,
    senderInfo,
    menuList,
    isExpandFrom,
    showHeaderFlog,
} from '@/components/chat/dialogue/store/input.js';
// 导入表单组件
import { componentMap } from '@/components/chat/dialogue';

const { selectItem } = useDialogInput();

import { useDialogInput } from '@/components/chat/dialogue/hooks/useDialogInput.js';
const { initInputContent, toggleHeader } = useDialogInput();
// 计算属性
const currentFormComponent = computed(() => componentMap[currentBusinessType.value]);

/**
 * @description 根据业务类型 value 获取下拉选项列表
 * @param {string} value - 业务类型值
 * @returns {Array} 下拉选项列表
 */
const getSelectOptionsByValue = value => {
    if (!value) {
        return [];
    }
    const parentMenuItem = menuList.find(item => {
        return item.child && item.child.length > 0 && item.child.some(child => child.value === value);
    });
    if (!parentMenuItem || !parentMenuItem.child) {
        return [];
    }
    return parentMenuItem.child;
};

// 默认使用 currentBusinessType 计算下拉选项
const SELECT_OPTION = computed(() => getSelectOptionsByValue(currentBusinessType.value));

/**
 * @description 处理选项变更
 * @param {String} value - 选中的选项值
 */
const handleSelectOptionChange = value => {
    // 根据传入的 value 获取对应选项列表，再从中找到当前选中的项
    const options = getSelectOptionsByValue(value);
    const selectedOption = options.find(option => option.value === value);
    selectItem(selectedOption, true);
};
function handleClose() {
    initInputContent();
    showHeaderFlog.value = false;
}
</script>

<style scoped lang="scss">
.header-self-wrap {
    display: flex;
    flex-direction: column;
    padding: 16px;
    .header-self-content {
        flex: 1;
    }
}
// 展开/收起动画
.expand-enter-active,
.expand-leave-active {
    transition: all 0.3s ease;
    overflow: hidden;
}

.expand-enter-from {
    opacity: 0;
    max-height: 0;
    transform: translateY(-10px);
}

.expand-enter-to {
    opacity: 1;
    max-height: 1000px;
    transform: translateY(0);
}

.expand-leave-from {
    opacity: 1;
    max-height: 1000px;
    transform: translateY(0);
}

.expand-leave-to {
    opacity: 0;
    max-height: 0;
    transform: translateY(-10px);
}
.form {
    margin-top: 10px;
    border-top: 1px solid #eaeaea;
}
.file-header {
    padding: 0 10px;
}
.text-ex {
    color: rgba(0, 0, 0, 0.5);
}
.dialogue-input-title {
    display: flex;
    transition: opacity 0.3s;
    justify-content: space-between;
    .data-ask-tip {
        margin-left: 10px;
        font-size: 12px;
        color: #909399;

        display: flex;
        align-items: center;
        background-color: #f0f9ff;
        padding: 2px 8px;
        border-radius: 12px;
        border: 1px solid #e1f3ff;

        .el-icon {
            margin-right: 4px;
            font-size: 12px;
        }
    }
    .business-type-selector {
        display: flex;
        align-items: center;
        font-size: 14px;
        color: #475467;
        .el-dropdown-link {
            cursor: pointer;
            display: flex;
            align-items: center;
            color: #333;
            font-weight: bold;
            font-size: 14px;

            &:hover {
                color: #409eff;
            }
        }
    }
}
</style>
