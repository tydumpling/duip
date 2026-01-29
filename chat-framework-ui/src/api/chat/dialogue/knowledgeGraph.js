import request from '@/axios';

const knowledgeService = '/data-component-knowledge';

/**
 * @description 新增分段标注
 * @param {Object} data - 标注数据
 * @param {string} data.knowledgeBaseId - 知识库ID
 * @param {string} data.documentId - 文档ID
 * @param {string} data.segmentId - 分段ID
 * @param {string} data.annotationContent - 标注内容
 */
export const addAnnotation = data => {
    return request({
        url: knowledgeService + '/annotation/add',
        method: 'POST',
        data: data,
    });
};

/**
 * @description 修改分段标注
 * @param {Object} data - 标注数据
 * @param {number|string} data.id - 标注ID
 * @param {string} data.annotationContent - 新的标注内容
 */
export const updateAnnotation = data => {
    return request({
        url: knowledgeService + '/annotation/update',
        method: 'POST',
        data: data,
    });
};

/**
 * @description 根据分段ID查询标注详情
 * @param {string} segmentId - 分段ID
 */
export const getAnnotationDetail = segmentId => {
    return request({
        url: knowledgeService + '/annotation/getDetail',
        method: 'GET',
        params: { segmentId },
    });
};

/**
 * @description 构建标注图谱
 * @param {Object} data - 图谱构建数据
 * @param {string} data.knowledgeBaseId - 知识库ID
 * @param {string} data.documentId - 文档ID
 * @param {string} data.documentName - 文档名称
 */
export const buildAnnotationGraph = data => {
    return request({
        url: knowledgeService + '/annotation/buildGraph',
        method: 'POST',
        data: data,
    });
};

/**
 * @description 通过分段与用户提示词智能生成数据标注
 * @param {Object} data - 生成标注数据
 * @param {string} data.prompt - 用户提示词
 * @param {string} data.segmentData - 分段数据内容
 */
export const genAnnotation = data => {
    return request({
        url: knowledgeService + '/annotation/genAnnotation',
        method: 'POST',
        data: data,
    });
};

/**
 * @description 根据ID删除数据标注
 * @param {string|number} id - 标注ID
 */
export const deleteAnnotation = id => {
    return request({
        url: knowledgeService + '/annotation/delete',
        method: 'GET',
        params: { id },
    });
};

/**
 * @description 进行标注向量检索
 * @param {Object} data - 检索数据
 * @param {number|string} data.id - 标注ID
 */
export const searchAnnotation = data => {
    return request({
        url: knowledgeService + '/annotation/search',
        method: 'POST',
        data: data,
    });
};
