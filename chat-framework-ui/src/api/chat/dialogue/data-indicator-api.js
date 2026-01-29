import request from '@/axios';
const indicatorServiceURl = '/data-component-indicators';
/**
 * @description 根据指标生成Excel
 * @param {Object} data - 请求参数
 * @param {String} data.name - 指标名称
 * @param {String} data.resultDatabaseId - 结果数据库ID
 * @param {String} data.resultTable - 结果表名
 * @param {String} data.formula - SQL公式
 */
export const genExcel = data =>
    request({
        url: indicatorServiceURl + '/indicator/info/genExcel',
        method: 'post',
        data: data,
        responseType: 'blob',
    });

/**
 * 获取模板列表 不分页
 * @param params
 */
export const getTemplateList = params => {
    return request({
        url: indicatorServiceURl + '/indicator/template/list',
        method: 'get',
        params: params,
    });
};
