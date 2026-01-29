<template>
    <ul class="customer_list_block">
        <li v-for="(item, index) in menuList" :key="index" class="list-li">
            <Icon :name="item.icon" size="20" class="item-icon"></Icon>
            <div class="list_block_word" @click="selectItemEvent(item)">
                <h3>{{ item.name }}</h3>
                <p class="info">{{ item.info }}</p>
            </div>

            <!-- 二级菜单 -->
            <div
                class="block_children_box"
                :class="`childtree${index + 1}`"
                v-if="item.child.length && selectedParentIndex !== index"
            >
                <div class="option-children">
                    <div
                        class="list_block_children"
                        v-for="(itemChild, childIndex) in item.child"
                        :key="childIndex"
                        @click="handleChildItemClickEvent(itemChild)"
                    >
                        <div class="mt-1">
                            <Icon :name="itemChild.icon" class="itemChild-icon"></Icon>
                        </div>
                        <div class="list_block_children_word">
                            <h4>{{ itemChild.childName }}</h4>
                            <h5>{{ itemChild.childInfo }}</h5>
                        </div>
                    </div>
                </div>
            </div>
        </li>
    </ul>
</template>

<script setup>
/**
 * 提供任务类型选择功能的树形导航组件
 */
import { ref } from 'vue';

defineOptions({
    name: 'agent-simple-tree',
});
import { menuList } from '@/components/chat/dialogue/store/input.js';

const { selectItem } = useDialogInput();

const selectedParentIndex = ref(null);

/**
 * 处理子项点击事件（从对话框@选择时调用）

 */
const handleChildItemClickEvent = item => {
    console.log('over菜单项item', item);
    selectItem(item);
};
/**
 * 选中一级菜单
 * @param {Object} item - 菜单项数据
 */
const selectItemEvent = item => {
    console.log('hover菜单项item', item);
    selectItem(item);
};
</script>

<style lang="scss" scoped>
.list-li {
    list-style: none;
    display: flex;
    align-items: center;
    height: 36px;
    border-radius: 4px;
    padding: 0px 10px 0px 0px;
    cursor: pointer;
    position: relative;
    .icon {
        margin: 0 6px 0 16px;
    }
    &:hover .item-icon {
        color: #1570ef !important;
    }
    span.list_block_icon {
        width: 40px;
        height: 40px;
        overflow: hidden;
        display: flex;
        align-items: center;
        justify-content: center;
    }

    > .list_block_word {
        display: flex;

        > h3 {
            color: #1d2939;
            font-size: 14px;
            margin-right: 10px;
            font-weight: normal;
        }

        > p {
            color: #475467;
            font-size: 12px;
        }
    }

    &:hover {
        background-color: #eff8ff;

        > .list_block_word {
            > h3 {
                color: #1570ef;
            }
        }

        .block_children_box {
            display: block;
        }
    }
}
.customer_list_block {
    border-radius: 8px;
    background: #fff;
    padding: 6px;
    width: 370px;
    box-shadow: 0px 0px 10px 0px rgba(222, 230, 240, 0.6);
    list-style: none;

    li {
        position: relative;
    }

    .list_block_word {
        cursor: pointer;
    }
}
.option-box {
    position: absolute;
    left: 92%;
    padding-left: 40px;
    display: none;
    width: 450px;
    z-index: 20;
}
.option-children {
    border-radius: 8px;
    padding: 8px 12px;
    box-shadow: 0px 0px 10px 0px rgba(222, 230, 240, 0.6);
    margin-bottom: 8px;
    display: inline-block;
    background-color: #fff;
    color: #475467;

    .list_block_children {
        list-style: none;
        display: flex;
        border-radius: 4px;
        padding: 10px 10px 10px 0px;
        cursor: pointer;

        .list_block_children_icon {
            width: 40px;
            height: 40px;
            overflow: hidden;
            display: flex;
            align-items: center;
            justify-content: center;
        }

        .list_block_children_word {
            > h4 {
                color: #1d2939;
                font-size: 14px;
                margin-bottom: 5px;
                font-weight: normal;
            }

            > h5 {
                color: #475467;
                font-size: 12px;
                font-weight: normal;
            }
        }

        &:hover {
            background-color: #eff8ff;

            .itemChild-icon {
                color: #1570ef !important;
            }

            .list_block_children_word {
                > h4 {
                    color: #1570ef;
                }
            }
        }
    }
}
.select_options_box {
    position: relative;
    margin-top: 5px;

    .select_options {
        background-color: #fff;
        border-radius: 4px;
        box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);

        .select_option_item {
            padding: 8px 16px;
            cursor: pointer;

            &:hover {
                background-color: #f5f7fa;
            }
        }
    }
}
</style>
