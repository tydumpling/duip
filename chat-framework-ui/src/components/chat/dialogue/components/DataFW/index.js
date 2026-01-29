/**
 * @description 检测是否为SQL查询语句
 * @param {string} content - 内容字符串
 * @returns {boolean} - 是否为SQL语句
 */
function isSQLQuery(content) {
    const sqlKeywords = [
        'select',
        'insert',
        'update',
        'delete',
        'create',
        'drop',
        'alter',
        'from',
        'where',
        'join',
        'inner',
        'left',
        'right',
        'outer',
        'group by',
        'order by',
        'having',
        'union',
        'distinct',
    ];

    const lowerContent = content.toLowerCase().trim();
    return sqlKeywords.some(keyword => lowerContent.startsWith(keyword));
}

/**
 * @description 检测是否为JSON字符串
 * @param {string} content - 内容字符串
 * @returns {boolean} - 是否为JSON字符串
 */
function isJSONString(content) {
    try {
        const trimmed = content.trim();
        return (trimmed.startsWith('{') && trimmed.endsWith('}')) || (trimmed.startsWith('[') && trimmed.endsWith(']'));
    } catch {
        return false;
    }
}

/**
 * @description 检测是否为JavaScript代码
 * @param {string} content - 内容字符串
 * @returns {boolean} - 是否为JavaScript代码
 */
function isJavaScriptCode(content) {
    const jsKeywords = [
        'function',
        'const',
        'let',
        'var',
        'if',
        'else',
        'for',
        'while',
        'return',
        'class',
        'import',
        'export',
        'async',
        'await',
    ];

    const lowerContent = content.toLowerCase();
    return jsKeywords.some(keyword => lowerContent.includes(keyword));
}

/**
 * @description 将内容转换为markdown代码块格式，支持JSON和SQL等类型
 * @param {string|object} data - 要转换的数据
 * @param {string} language - 指定语言类型，如果不指定则自动检测
 * @returns {string} - markdown格式的代码块
 */
export function transMarkdownCode(data, language = '') {
    let content = '';
    let detectedLanguage = language;

    // 如果data是对象，转换为JSON字符串
    if (typeof data === 'object' && data !== null) {
        content = JSON.stringify(data, null, 2);
        detectedLanguage = 'json';
    } else if (typeof data === 'string') {
        content = data;

        // 自动检测语言类型
        if (!detectedLanguage) {
            // 检测SQL语句
            if (isSQLQuery(content)) {
                detectedLanguage = 'sql';
            }
            // 检测JSON字符串
            else if (isJSONString(content)) {
                detectedLanguage = 'json';
            }
            // 检测JavaScript代码
            else if (isJavaScriptCode(content)) {
                detectedLanguage = 'javascript';
            }
            // 默认使用text
            else {
                detectedLanguage = 'text';
            }
        }
    } else {
        content = String(data);
        detectedLanguage = detectedLanguage || 'text';
    }

    // 构建markdown代码块
    return `\`\`\`${detectedLanguage}\n${content}\n\`\`\`\n\n`;
}
