import { genExcel } from '@/api/chat/dialogue/data-indicator-api';
import { ElMessage } from 'element-plus';
import { downloadXls } from '@/utils/util';

/**
 * @description 导出Excel文件
 * @param {Object} data - 数据对象
 * @param {String} data.chartTitle - 图表标题/指标名称
 * @param {String} data.database - 数据库ID
 * @param {String} data.tableName - 表名
 * @param {String} data.sql - SQL公式
 * @param {Function} onLoadingChange - 加载状态变化回调函数 (loading) => void
 * @returns {Promise<void>}
 */
export const exportExcel = async (data, onLoadingChange) => {
    // 检查必要参数
    if (!data.chartTitle || !data.database || !data.tableName || !data.sql) {
        ElMessage.error('导出参数不完整，请检查数据');
        return;
    }

    try {
        // 触发加载状态
        if (onLoadingChange) {
            onLoadingChange(true);
        }

        // 构建请求参数
        const params = {
            name: data.chartTitle,
            resultDatabaseId: data.database,
            resultTable: data.tableName,
            formula: data.sql,
        };

        // 调用API生成Excel
        const response = await genExcel(params);

        // 处理blob响应
        if (response.data instanceof Blob) {
            // 从响应头获取文件名，如果没有则使用默认名称
            const contentDisposition =
                response.headers['content-disposition'] || response.headers['Content-Disposition'];
            let filename = data.chartTitle || '导出数据';

            if (contentDisposition) {
                const filenameMatch = contentDisposition.match(/filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/);
                if (filenameMatch && filenameMatch[1]) {
                    filename = decodeURIComponent(filenameMatch[1].replace(/['"]/g, ''));
                }
            }

            // 确保文件名有.xlsx扩展名
            if (!filename.endsWith('.xlsx') && !filename.endsWith('.xls')) {
                filename += '.xlsx';
            }

            // 下载文件
            downloadXls(response.data, filename);
            ElMessage.success('Excel导出成功');
        } else {
            ElMessage.error('导出失败：返回数据格式不正确');
        }
    } catch (error) {
        console.error('导出Excel失败:', error);
        ElMessage.error(error.message || '导出Excel失败，请稍后重试');
    } finally {
        // 取消加载状态
        if (onLoadingChange) {
            onLoadingChange(false);
        }
    }
};
