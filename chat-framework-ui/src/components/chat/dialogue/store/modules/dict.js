import { defineStore } from 'pinia';
import { reactive, watch } from 'vue';
import { useSessionStorage } from '@vueuse/core';
import { staticDictData } from '@/components/chat/dialogue/composables/dictData';
import { getDictionaryAsync } from '@/api/system/dict';

/**
 * @description 对话模块字典管理 Pinia Store
 */
export const useDictStore = defineStore('dialogue-dict', () => {
    // 使用 sessionStorage 做持久化缓存
    const cacheStorage = useSessionStorage('dialogue_dict_cache', {});

    /**
     * @description 字典缓存，key 为字典 code，value 为格式化后的字典数组
     */
    const dictCache = reactive(cacheStorage.value || {});

    /**
     * @description 字典加载状态
     */
    const loadingStates = reactive({});

    /**
     * @description 字典错误信息
     */
    const errors = reactive({});

    // 持久化字典缓存
    watch(
        () => dictCache,
        value => {
            cacheStorage.value = { ...value };
        },
        { deep: true }
    );

    /**
     * @description 设置指定字典的加载状态
     * @param {string} code - 字典代码
     * @param {boolean} value - 是否处于加载状态
     */
    const setLoading = (code, value) => {
        loadingStates[code] = value;
    };

    /**
     * @description 设置指定字典的错误信息
     * @param {string} code - 字典代码
     * @param {string|null} message - 错误描述
     */
    const setError = (code, message) => {
        errors[code] = message;
    };

    /**
     * @description 将后端或静态配置的字典数据格式化为统一结构
     * @param {Array} data - 原始字典数据
     * @param {Object} options - 配置选项
     * @param {boolean} options.numericKey - 是否将字典键转换为数字
     * @returns {Array} 格式化后的字典数据
     */
    const formatDictData = (data, options = {}) => {
        const { numericKey = false } = options;
        if (!Array.isArray(data)) return [];

        return data.map(item => {
            const rawKey = item.dictKey ?? item.value ?? item.key ?? item.code ?? item.id ?? '';
            const rawLabel = item.dictValue ?? item.label ?? item.name ?? item.title ?? '';

            const dictKey = numericKey ? Number(rawKey) : rawKey;

            return {
                dictKey,
                dictValue: rawLabel,
                status: item.status ?? '0',
                elTagType: item.elTagType,
                elTagClass: item.elTagClass,
            };
        });
    };

    /**
     * @description 设置单个字典数据到缓存中
     * @param {string} code - 字典代码
     * @param {Array} data - 原始字典数据
     * @param {Object} options - 配置选项
     */
    const setDictData = (code, data, options = {}) => {
        dictCache[code] = formatDictData(data, options);
        errors[code] = null;
    };

    /**
     * @description 批量设置多个字典数据到缓存中
     * @param {Object} dictDataMap - 字典映射 { code: data[] }
     * @param {Object} options - 配置选项
     */
    const setDictDataBatch = (dictDataMap, options = {}) => {
        if (!dictDataMap || typeof dictDataMap !== 'object') return;
        Object.keys(dictDataMap).forEach(code => {
            setDictData(code, dictDataMap[code], options);
        });
    };

    /**
     * @description 获取某个字典的缓存数据（同步）
     * @param {string} code - 字典代码
     * @returns {Array} 字典数据
     */
    const getDictData = code => {
        return dictCache[code] || [];
    };

    /**
     * @description 清除字典缓存
     * @param {string|string[]} [codes] - 要清除的字典代码，不传则清除全部
     */
    const clearCache = codes => {
        if (!codes) {
            Object.keys(dictCache).forEach(key => {
                delete dictCache[key];
            });
            Object.keys(loadingStates).forEach(key => {
                delete loadingStates[key];
            });
            Object.keys(errors).forEach(key => {
                delete errors[key];
            });
            return;
        }

        const list = Array.isArray(codes) ? codes : [codes];
        list.forEach(code => {
            delete dictCache[code];
            delete loadingStates[code];
            delete errors[code];
        });
    };

    /**
     * @description 从静态配置中获取字典数据
     * @param {string} code - 字典代码
     * @param {Object} options - 配置选项
     * @returns {Array} 字典数据
     */
    const fetchFromStatic = (code, options = {}) => {
        const data = staticDictData[code];
        if (!data) return [];
        const formatted = formatDictData(data, options);
        dictCache[code] = formatted;
        errors[code] = null;
        return formatted;
    };

    /**
     * @description 异步获取字典数据（优先使用缓存与静态配置）
     * @param {string} code - 字典代码
     * @param {Object} options - 配置选项
     * @param {boolean} options.numericKey - 是否将字典键转换为数字
     * @param {boolean} options.forceRefresh - 是否强制刷新，忽略缓存
     * @returns {Promise<Array>} 字典数据
     */
    const fetchDictData = async (code, options = {}) => {
        const { numericKey = false, forceRefresh = false } = options;

        // 有缓存且不强制刷新时直接返回
        if (!forceRefresh && Array.isArray(dictCache[code]) && dictCache[code].length > 0) {
            return dictCache[code];
        }

        setLoading(code, true);
        setError(code, null);

        try {
            // 1. 静态配置优先
            if (staticDictData[code]) {
                const data = fetchFromStatic(code, { numericKey });
                return data;
            }

            // 2. 通过接口获取
            const resData = await getDictionaryAsync({ code });
            const rawList = Array.isArray(resData?.data) ? resData.data : resData?.data ?? resData ?? [];
            const formatted = formatDictData(rawList, { numericKey });
            dictCache[code] = formatted;
            errors[code] = null;
            return formatted;
        } catch (error) {
            console.error(`fetchDictData 加载字典 ${code} 失败:`, error);
            setError(code, error?.message || '加载失败');

            // 3. 降级为静态配置
            if (staticDictData[code]) {
                return fetchFromStatic(code, { numericKey });
            }

            return [];
        } finally {
            setLoading(code, false);
        }
    };

    /**
     * @description 刷新一个或多个字典数据
     * @param {string|string[]} codes - 字典代码
     * @param {Object} options - 配置选项
     * @returns {Promise<void>}
     */
    const refreshDict = async (codes, options = {}) => {
        const list = Array.isArray(codes) ? codes : [codes];
        await Promise.all(
            list.map(code =>
                fetchDictData(code, {
                    ...options,
                    forceRefresh: true,
                })
            )
        );
    };

    /**
     * @description 获取指定字典项的标签
     * @param {string} code - 字典代码
     * @param {string|number} value - 字典值
     * @returns {Promise<string>} 字典标签
     */
    const getDictLabel = async (code, value) => {
        if (!Array.isArray(dictCache[code]) || dictCache[code].length === 0) {
            await fetchDictData(code);
        }
        const list = dictCache[code] || [];
        const target = list.find(item => String(item.dictKey) === String(value));
        return target ? target.dictValue : '';
    };

    /**
     * @description 获取指定字典项
     * @param {string} code - 字典代码
     * @param {string|number} value - 字典值
     * @returns {Promise<Object|null>} 字典项
     */
    const getDictItem = async (code, value) => {
        if (!Array.isArray(dictCache[code]) || dictCache[code].length === 0) {
            await fetchDictData(code);
        }
        const list = dictCache[code] || [];
        const target = list.find(item => String(item.dictKey) === String(value));
        return target || null;
    };

    /**
     * @description 检查某个字典是否处于加载中
     * @param {string} code - 字典代码
     * @returns {boolean} 是否加载中
     */
    const isLoading = code => {
        return !!loadingStates[code];
    };

    /**
     * @description 获取某个字典的错误信息
     * @param {string} code - 字典代码
     * @returns {string|null} 错误描述
     */
    const getError = code => {
        return errors[code] || null;
    };

    return {
        // 状态
        dictCache,
        loadingStates,
        errors,
        // 方法
        formatDictData,
        fetchDictData,
        getDictData,
        setDictData,
        setDictDataBatch,
        clearCache,
        refreshDict,
        getDictLabel,
        getDictItem,
        isLoading,
        getError,
    };
});
