import { ref, computed } from 'vue';
import { h } from 'vue';
import { ElButton } from 'element-plus';
import { useRightPanelStore } from '@/components/chat/dialogue/store/modules/rightPanel';
import { currentViewItem } from './righStore';

/**
 * @description 编辑按钮管理器 - 统一管理所有编辑按钮逻辑
 */
export function useEditButtonManager() {
    const { setRightPanel } = useRightPanelStore();

    // 全局只读状态
    const globalReadonly = ref(true);

    // 使用共享的 currentViewItem（从 catalogStore 导入）

    // 组件配置映射
    const componentConfig = {
        catalog: {
            componentName: 'RightPreview',
            title: '目录',
        },
        aggregation: {
            componentName: 'Previewcj',
            title: '采集任务',
        },
        service: {
            componentName: 'ServicePreview',
            title: '服务',
        },
    };

    /**
     * @description 编辑按钮插槽组件
     */
    const EditIconSlot = props =>
        h(
            ElButton,
            {
                type: 'primary',
                plain: true,
                round: true,
                size: 'small',
                style: 'margin-left:12px',
                onClick: props.onEdit,
            },
            () => '编辑'
        );

    /**
     * @description 处理编辑状态切换
     */
    const handleToggleEdit = componentName => {
        globalReadonly.value = !globalReadonly.value;

        const config = getComponentConfig(componentName);
        if (!config) return;

        setRightPanel(config.componentName, {
            data: currentViewItem.value,
            readonly: globalReadonly.value,
            ...(globalReadonly.value
                ? {
                      iconSlot: EditIconSlot,
                      iconSlotProps: {
                          onEdit: () => handleToggleEdit(componentName),
                      },
                  }
                : {}),
        });
    };

    /**
     * @description 处理取消操作
     * @param {String} componentName - 组件名称
     * @param {Boolean} hideEditButton - 是否隐藏编辑按钮，默认false
     */
    const handleCancel = (componentName, hideEditButton = false) => {
        globalReadonly.value = true;

        const config = getComponentConfig(componentName);
        if (!config) return;

        const panelConfig = {
            data: currentViewItem.value,
            title: `查看${config.title}`,
            readonly: true,
        };

        // 如果不需要隐藏编辑按钮，则显示编辑按钮
        if (!hideEditButton) {
            panelConfig.iconSlot = EditIconSlot;
            panelConfig.iconSlotProps = {
                onEdit: () => handleToggleEdit(componentName),
            };
        }

        setRightPanel(config.componentName, panelConfig);
    };

    /**
     * @description 处理查看详情
     */
    const handleViewDetail = (item, resultType) => {
        globalReadonly.value = true;
        currentViewItem.value = item;

        const config = componentConfig[resultType];
        if (!config) return;

        setRightPanel(config.componentName, {
            data: item,
            title: `查看${config.title}`,
            readonly: true,
            iconSlot: EditIconSlot,
            iconSlotProps: {
                onEdit: () => handleToggleEdit(resultType),
            },
        });
    };

    /**
     * @description 获取组件配置
     */
    const getComponentConfig = key => {
        return componentConfig[key] || null;
    };

    /**
     * @description 创建面板配置
     */
    const createPanelConfig = (data, readonly, showEditButton = false, resultType) => {
        const config = getComponentConfig(resultType);
        if (!config) return null;

        const panelConfig = {
            data,
            title: (readonly ? '查看' : '编辑') + config.title,
            readonly,
        };

        if (showEditButton && readonly) {
            panelConfig.iconSlot = EditIconSlot;
            panelConfig.iconSlotProps = {
                onEdit: () => handleToggleEdit(resultType),
            };
        }

        return panelConfig;
    };

    // 计算属性
    const isReadonly = computed(() => globalReadonly.value);
    const currentItem = computed(() => currentViewItem.value);

    return {
        // 状态
        isReadonly,
        currentItem,
        globalReadonly,
        // 直接返回共享的 currentViewItem
        currentViewItem,

        // 方法
        handleToggleEdit,
        handleCancel,
        handleViewDetail,
        createPanelConfig,
        getComponentConfig,

        // 组件
        EditIconSlot,
    };
}
