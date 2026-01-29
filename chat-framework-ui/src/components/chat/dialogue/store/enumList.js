/**
 * @description 字典工具函数集合
 * 用于处理各种状态码、类型码到文本的转换
 */

/**
 * @description 获取任务状态文本
 * @param {String} status 任务状态
 * @returns {String} 状态文本
 */
export const getTaskStatusText = status => {
    if (!status) return '未知';

    // 处理 WorkflowExecutionStatus 格式的状态字符串
    if (typeof status === 'string') {
        if (status.includes('success')) {
            return '成功';
        } else if (status.includes('failure')) {
            return '失败';
        } else if (status.includes('running')) {
            return '运行中';
        }
    }

    // 处理简单的状态值
    const statusMap = {
        success: '成功',
        failure: '失败',
        running: '运行中',
    };
    return statusMap[status] || '未知';
};

/**
 * @description 获取执行方式文本
 * @param {String} way 执行方式
 * @returns {String} 执行方式文本
 */
export const getExecuteWayText = way => {
    const wayMap = {
        1: '手动执行',
        2: '自动执行',
        3: '定时执行',
    };
    return wayMap[way] || '未知方式';
};

/**
 * @description 获取优先级文本
 * @param {String} priority 优先级
 * @returns {String} 优先级文本
 */
export const getPriorityText = priority => {
    const priorityMap = {
        1: '高',
        2: '中',
        3: '低',
    };
    return priorityMap[priority] || '未知';
};

/**
 * @description 获取目录状态文本
 * @param {Number} status 目录状态
 * @returns {String} 状态文本
 */
export const getCatalogStatusText = status => {
    const statusMap = {
        0: '草稿',
        1: '待审核',
        2: '待发布',
        3: '审核回退',
        4: '发布回退',
        5: '已发布',
        6: '下线',
        7: '已变更',
        8: '已编制',
    };
    return statusMap[status] || '未知状态';
};

/**
 * @description 获取目录类型文本
 * @param {Number} type 目录类型
 * @returns {String} 类型文本
 */
export const getCatalogTypeText = type => {
    const typeMap = {
        1: '结构化数据',
        2: '非结构化数据',
        3: '接口数据',
    };
    return typeMap[type] || '未知类型';
};

/**
 * @description 获取资源类型文本
 * @param {Number} type 资源类型
 * @returns {String} 类型文本
 */
export const getResTypeText = type => {
    const typeMap = {
        1: '数据库',
        2: '文件',
        3: '接口',
        4: '其他',
    };
    return typeMap[type] || '未知类型';
};

/**
 * @description 获取共享类型文本
 * @param {Number} type 共享类型
 * @returns {String} 类型文本
 */
export const getShareTypeText = type => {
    const typeMap = {
        1: '公开',
        2: '内部',
        3: '私有',
    };
    return typeMap[type] || '未知类型';
};

/**
 * @description 获取部门ID文本（保持原值，用于标签显示）
 * @param {String} deptId 部门ID
 * @returns {String} 部门ID文本
 */
export const getDeptIdText = deptId => {
    return deptId || '未知部门';
};

/**
 * @description 获取源数据库文本
 * @param {String} databaseId 数据库ID
 * @param {Array} databaseList 数据库列表
 * @returns {String} 数据库名称
 */
export const getSourceDatabaseText = (databaseId, databaseList = []) => {
    const database = databaseList.find(item => item.id === databaseId);
    let res = database ? database.name : databaseId || '-';
    return res;
};

/**
 * @description 状态类型映射
 * @param {Number} status 状态码
 * @returns {String} el-tag的type类型
 */
export const getTagType = status => {
    const typeMap = {
        0: 'error', // 错误
        1: 'success', // 成功
        2: 'warning', // 警告
        3: 'primary', // 主要
        4: 'info', // 信息
    };
    return typeMap[status] || 'info';
};

import { getList as getDeptList } from '@/api/system/dept';

/**
 * @description 获取部门列表
 */
export const getDepartmentList = async () => {
    let res = [];
    try {
        res = await getDeptList(1, 1000); // 获取前1000条部门数据
        console.log('部门列表:', res);
        console.log('部门数据结构:', res.data?.data);
    } catch (error) {
        console.error('获取部门列表失败:', error);
    }
    return res.data?.data || [];
};
import { selectDictByDB } from '@/api/chat/dialogue/data-cpn-util-api';

/**
 * @description 获取源数据库列表
 */
export const getSourceDatabaseList = async () => {
    let res = [];
    try {
        res = await selectDictByDB({ dbType: '1', state: 1 });
        console.log('res:', res);
    } catch (error) {
        console.error('获取源数据库列表失败:', error);
        return [];
    }
    return res.data?.data || [];
};

/**
 * @description 获取服务类型文本
 * @param {String} type 服务类型
 * @returns {String} 类型文本
 */
export const getServiceTypeText = type => {
    const typeMap = {
        1: 'GET',
        2: 'POST',
    };
    return typeMap[type] || type || '-';
};

/**
 * @description 获取数据源文本
 * @param {String} source 数据源
 * @returns {String} 数据源文本
 */
export const getDataSourceText = source => {
    const sourceMap = {
        归集库: '归集库',
        数据仓库: '数据仓库',
        业务库: '业务库',
        外部接口: '外部接口',
    };
    return sourceMap[source] || source || '未知数据源';
};

/**
 * @description 获取请求方式文本
 * @param {String} method 请求方式
 * @returns {String} 请求方式文本
 */
export const getRequestMethodText = method => {
    const methodMap = {
        GET: 'GET',
        POST: 'POST',
        PUT: 'PUT',
        DELETE: 'DELETE',
        PATCH: 'PATCH',
    };
    return methodMap[method] || method || '未知方式';
};
