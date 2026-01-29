import {
    senderValue,
    showHeaderFlog,
    isShowSimpleTree,
    isShowFileList,
    defaultWord,
    currentBusinessType,
    form,
    senderRef,
    DEFAULT_PROMPT,
    isDisabled,
    currentFiles,
    senderInfo,
    isExpandFrom,
} from '@/components/chat/dialogue/store/input';
import { defineStore } from 'pinia';
import { computed, watch, nextTick, ref } from 'vue';
import { useDebounceFn } from '@vueuse/core';
import { useFilesStore } from '@/components/chat/dialogue/store/modules/files';
import { storeToRefs } from 'pinia';

// ==================== 常量定义 ====================

/** 共享类型常量 */
const SHARE_TYPES = {
    CONDITIONAL: '有条件共享',
    UNCONDITIONAL: '无条件共享',
    NO_SHARE: '不共享',
};

/** 业务类型常量 */
const BUSINESS_TYPES = {
    CJ1: 'cj1',
    CATALOG: 'catalog',
    SERVICE: 'service',
    WS1: 'ws1',
    WS2: 'ws2',
};

/** 默认提示词模板 */
const PROMPT_TEMPLATES = {
    catalog: `帮我生成一个【{resourceTitle}】的资源目录,更新周期为【{updateFrequency}】,部门为【{department}】,开放类型为【{openType}】,共享类型为【{shareType}】{baseCategory}{topicCategory}{shareCondition}{shareBasis}{shareMethod}{shareScope}{shareReason}.`,
    cj1: `帮我将【{sourceDatabase}】【{sourceTable}】的数据以{aggregationText},采集到【{targetDatabase}】【{targetTable}】`,
    service: `我要生成一个【{nameCn}】【{name}】的接口,API上下文为【{context}】,方法类型为【{methodType}】,数据源是【{dataSource}】,数据表是【{dataTable}】,输入参数为【{inParams}】,输出参数为【{outParams}】.`,
};

// ==================== Store 定义 ====================

export const useDialogInput = defineStore('dialogInput', () => {
    const filesStore = useFilesStore();
    const { filesList, fileListUrl } = storeToRefs(filesStore);

    // 标识是否正在进行 selectItem 操作
    const isSelectingItem = ref(false);

    watch(senderValue, val => {
        // 输入框清空时处理
        // 如果正在进行 selectItem 操作，则跳过 initInputContent
        if (val === '' && !currentBusinessType.value.includes('ws') && !isSelectingItem.value) {
            initInputContent();
            return;
        }
    });

    const getSafeValue = (value, defaultValue = '') => {
        return value === undefined || value === null || value === '' ? defaultValue : value;
    };

    /**
     * @description 构建增量采集文本
     * @returns {string} 采集文本描述
     */
    const buildAggregationText = () => {
        const { aggregationType, incrementMechanism, sourceIdentifier, pendingIdentifier, aggregatedIdentifier } = form;

        if (!aggregationType) {
            return '【请选择采集方式】';
        }

        if (aggregationType === '增量') {
            let text = `【${aggregationType}】的采集方式`;

            if (incrementMechanism) {
                text += `,【${incrementMechanism}】的增量机制`;

                if (sourceIdentifier) {
                    text += `,【${sourceIdentifier}】的源表标识字段`;
                }

                if (incrementMechanism === '按标识增量' && pendingIdentifier) {
                    text += `,【${pendingIdentifier}】的待采集标识,【${aggregatedIdentifier}】的已采集标识`;
                }
            }

            return text;
        }

        return `【${getSafeValue(aggregationType, '全量')}】的采集方式`;
    };

    /**
     * @description 构建条件字段（如共享条件、共享依据等）
     * @returns {Object} 条件字段对象
     */
    const buildConditionalFields = () => {
        const {
            shareType,
            shareCondition,
            shareBasis,
            shareMethod,
            shareScope,
            shareReason,
            topicCategory,
            baseCategory,
        } = form;
        const isConditionalShare = shareType === SHARE_TYPES.CONDITIONAL;
        const isTopicCategory = topicCategory !== '';
        const isShareable = [SHARE_TYPES.CONDITIONAL, SHARE_TYPES.UNCONDITIONAL].includes(shareType);
        console.log('buildConditionalFields ~ form:', isTopicCategory);

        return {
            baseCategory: baseCategory && String(baseCategory).trim() ? `,基础分类为【${baseCategory}】` : '',
            topicCategory: topicCategory && String(topicCategory).trim() ? `,主题分类为【${topicCategory}】` : '',
            shareCondition:
                isConditionalShare && shareCondition && String(shareCondition).trim()
                    ? `,共享条件为【${shareCondition}】`
                    : '',
            shareBasis:
                isConditionalShare && shareBasis && String(shareBasis).trim() ? `,共享依据为【${shareBasis}】` : '',
            shareMethod:
                isShareable && shareMethod && String(shareMethod).trim() ? `,共享方式为【${shareMethod}】` : '',
            shareScope: isShareable && shareScope && String(shareScope).trim() ? `,共享范围为【${shareScope}】` : '',
            shareReason:
                shareType === SHARE_TYPES.NO_SHARE && shareReason && String(shareReason).trim()
                    ? `,不共享理由为【${shareReason}】`
                    : '',
        };
    };

    /**
     * @description 格式化参数列表为文本
     * @param {Array} params - 参数列表
     * @param {boolean} includeRequired - 是否包含必填标识
     * @returns {string} 格式化后的参数文本
     */
    const formatinParams = (params, includeRequired = true) => {
        if (!params || params.length === 0) {
            return includeRequired ? '无参数' : '';
        }
        console.log('formatinParams ~ params:', params);
        // 过滤掉空参数，确保 paramName 存在且不为空
        const filtered = params.filter(param => {
            if (!param) return false;
            const paramName = param.paramName || param.name; // 兼容两种字段名
            return paramName && paramName.trim() !== '';
        });

        // 如果没有有效参数，返回默认值
        if (filtered.length === 0) {
            return includeRequired ? '无参数' : '';
        }

        const result = filtered
            .map(param => {
                const paramName = param.paramName || param.name || '';
                const paramType = param.type || 'string';
                const parts = [paramName];

                if (includeRequired) {
                    const requiredText = param.required === 'true' || param.required === true ? '必填' : '可选';
                    parts.push(`(${requiredText},${paramType}`);
                } else {
                    parts.push(`(${paramType}`);
                }

                if (param.defaultValue) {
                    parts.push(`,参数值:${param.defaultValue}`);
                }
                if (param.description) {
                    parts.push(`,说明:${param.description}`);
                }

                parts.push(')');

                return parts.join('');
            })
            .join('、');

        return result || (includeRequired ? '无参数' : '');
    };

    /**
     * @description 根据当前业务类型构建提示词内容
     * @returns {string} 构建好的提示词内容
     */
    const buildPromptMessage = () => {
        const template = PROMPT_TEMPLATES[currentBusinessType.value];

        if (!template) return senderValue.value;

        // 格式化参数
        const formattedInParams = formatinParams(form.inParams, true);
        const formattedOutParams = formatinParams(form.outParams, false);

        // 构建数据对象
        const data = {
            ...form,
            ...buildConditionalFields(),
            aggregationText: currentBusinessType.value === BUSINESS_TYPES.CJ1 ? buildAggregationText() : '',
            inParams: formattedInParams,
            outParams: formattedOutParams,
        };

        // 替换模板中的占位符
        const result = template.replace(/\{(\w+)\}/g, (_, key) => data[key] ?? '');
        return result;
    };

    /**
     * @description 清空表单数据
     */
    const clearForm = () => {
        Object.keys(form).forEach(key => {
            form[key] = '';
        });
    };

    /**
     * @description 切换头部显示状态
     */
    const toggleHeader = () => {
        isExpandFrom.value = !isExpandFrom.value;
    };

    /**
     * @description 打开头部
     */
    const openHeader = () => {
        showHeaderFlog.value = true;
        senderRef.openHeader();
    };

    /**
     * @description 在头部区域打开或关闭表单
     * @param {string|null} type - 头部类型
     */
    const openCloseHeader = (type = null) => {
        if (type) {
            senderInfo.headerType = type;
        }
        showHeaderFlog.value = !showHeaderFlog.value;
    };

    // ==================== 初始化方法 ====================

    /**
     * @description 重置状态到初始值
     */
    const resetToInitialState = () => {
        defaultWord.value = DEFAULT_PROMPT;
        isShowSimpleTree.value = false;
        isShowFileList.value = false;
        clearForm();
    };

    /**
     * @description 初始化输入框内容
     */
    const initInputContent = () => {
        resetToInitialState();
        isExpandFrom.value = false;
        isShowSimpleTree.value = false;
        isDisabled.value = false;
        showHeaderFlog.value = filesList.value.length > 0;
        isShowFileList.value = false;

        Object.assign(senderInfo, {
            headTitle: '',
            headerType: showHeaderFlog.value ? 'file' : 'template',
        });
        currentBusinessType.value = '';
        clearForm();
        nextTick(() => {
            // filesStore.setFilesList([]);
            // currentFiles.value = [];
            senderRef.value?.clear();
        });
    };

    /**
     * @description 处理智能问数业务类型的特殊逻辑
     * @param {string} type - 业务类型
     */
    const handleWsBusinessType = type => {
        if (type.includes(BUSINESS_TYPES.WS2)) {
            defaultWord.value = '输入/选择模版';
            isExpandFrom.value = false;
        } else if (type.includes(BUSINESS_TYPES.WS1)) {
            defaultWord.value = '请输入您想要问的指标';
        } else if (type.includes(BUSINESS_TYPES.WS3)) {
            defaultWord.value = '请输入您想要问的数据画像';
        }
    };
    /**
     * @description 处理选择数据后的执行核心逻辑
     * @param {Object} data - 选择的数据对象
     * @param {boolean} fromLabel - 是否来自标签点击
     */
    const selectItem = async (data, fromLabel = true) => {
        if (!data.value) {
            return;
        }
        // 设置标志位，防止监听器触发 initInputContent
        isSelectingItem.value = true;

        // 清空输入框内容（在生成提示词前）
        senderValue.value = '';

        // 关闭所有弹窗
        isShowSimpleTree.value = false;
        isShowFileList.value = false;
        senderInfo.headerType = 'template';
        isExpandFrom.value = true;
        currentBusinessType.value = data.value;
        // 更新业务类型名称
        senderInfo.headTitle = data?.headTitle || '';

        // 处理智能问数类型的特殊逻辑
        if (currentBusinessType.value.includes('ws')) {
            handleWsBusinessType(currentBusinessType.value);
        }

        showHeaderFlog.value = true;

        // 使用 nextTick 确保在下一个 tick 重置标志位，避免影响后续操作
        await nextTick();
        isSelectingItem.value = false;

        senderRef.value.focus('end');
    };

    // ==================== 导出方法 ====================

    return {
        // 头部操作
        openCloseHeader,
        openHeader,
        toggleHeader,
        // 提示词构建
        buildPromptMessage,
        // 初始化与关闭
        initInputContent,
        // 业务逻辑
        selectItem,
    };
});
