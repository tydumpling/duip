import { h } from 'vue';
import { ElTooltip, ElButton, ElMessage } from 'element-plus';
import KnowledgeGraph from './KnowledgeGraph.vue';
/**
 * @description 处理知识图谱数据，转换为组件需要的格式
 */
export function processKnowledgeGraph(rawData) {
    const result = { nodes: [], edges: [], links: [] };
    if (!rawData || !rawData.nodes || rawData.nodes.length === 0) return result;

    const rootNode = rawData.nodes.find(node => node.type === 'document');
    if (!rootNode) return result;

    // 添加根节点
    const rootNodeName = rootNode.name?.replace(/\.(docx|txt|doc)$/i, '') || rootNode.id;
    result.nodes.push({
        id: rootNode.id,
        text: rootNodeName,
        label: rootNodeName,
        detailinfo: [
            {
                content: '知识图谱根节点，关联相关业务指标',
                relatedSegment: '无',
                relatedDocument: rootNode.name || rootNode.id,
            },
        ],
    });

    // 处理子节点（segment类型）
    const segmentNodes = rawData.nodes.filter(node => node.type === 'segment');
    segmentNodes.forEach(node => {
        const detailinfo =
            node.similarity?.map(sim => ({
                content: sim.annotationContent || '',
                relatedSegment: sim.segmentId || '',
                relatedDocument: sim.documentId || '',
            })) || [];

        result.nodes.push({
            id: node.id,
            text: node.name || node.id,
            label: node.name || node.id,
            infoBoxTitle: node.name || node.id,
            detailinfo,
            badgeCount:
                node.similarityCount !== null && node.similarityCount !== undefined
                    ? node.similarityCount
                    : detailinfo.length,
        });
    });

    // 处理边数据：优先使用原始数据中的 links，如果没有则根据节点关系生成
    const links = rawData.links || rawData.edges || [];
    if (links.length > 0) {
        result.edges = links.map((link, index) => ({
            id: link.id || `edge-${link.source}-${link.target}-${index}`,
            source: link.source,
            target: link.target,
            label: link.label || '关联',
        }));
        // 同时保存 links 以保持兼容性
        result.links = result.edges;
    } else {
        // 如果没有 links，根据节点关系生成边
        segmentNodes.forEach(node => {
            const edge = {
                id: `edge-${rootNode.id}-${node.id}`,
                source: rootNode.id,
                target: node.id,
                label: '关联',
            };
            result.edges.push(edge);
            result.links.push(edge);
        });
    }

    return result;
}
/**
 * @description 创建可配置的 codeXSlot
 * @param {Object} options - 配置选项
 * @param {String} options.defaultTitle - 默认标题，当 config.title 不存在时使用
 * @returns {Object} 返回配置好的 selfCodeXSlot 对象
 */
export const createCodeXSlot = (options = {}) => {
    const { title = '' } = options;
    return {
        codeMermaidHeaderControl: (props, config) => {
            return h(
                'div',
                {
                    style: {
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'space-between',
                        padding: '12px 16px',
                        background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
                        color: 'white',
                        borderRadius: '8px',
                        boxShadow: '0 4px 12px rgba(102, 126, 234, 0.3)',
                        marginBottom: '12px',
                    },
                },
                [
                    h(
                        'div',
                        {
                            style: { display: 'flex', alignItems: 'center', gap: '12px' },
                        },
                        [
                            h('span', { style: { fontSize: '16px' } }, ''),
                            h('span', { style: { fontWeight: '600' } }, title),
                            h(
                                'span',
                                {
                                    style: {
                                        fontSize: '12px',
                                        background: 'rgba(255,255,255,0.25)',
                                        padding: '4px 8px',
                                        borderRadius: '12px',
                                    },
                                },
                                props.showSourceCode ? '📝 源码' : '📊 图表'
                            ),
                        ]
                    ),

                    h('div', { style: { display: 'flex' } }, [
                        h(
                            ElTooltip,
                            {
                                content: '放大',
                                placement: 'top',
                            },
                            {
                                default: () =>
                                    h(
                                        ElButton,
                                        {
                                            size: 'small',
                                            type: 'primary',
                                            text: true,
                                            bg: true,
                                            style: {
                                                background: 'rgba(255,255,255,0.2)',
                                                color: 'white',
                                                border: 'none',
                                            },
                                            onClick: props.zoomIn,
                                        },
                                        () => '🔍'
                                    ),
                            }
                        ),
                        h(
                            ElTooltip,
                            {
                                content: '重置缩放',
                                placement: 'top',
                            },
                            {
                                default: () =>
                                    h(
                                        ElButton,
                                        {
                                            size: 'small',
                                            type: 'primary',
                                            text: true,
                                            bg: true,
                                            style: {
                                                background: 'rgba(255,255,255,0.2)',
                                                color: 'white',
                                                border: 'none',
                                            },
                                            onClick: props.reset,
                                        },
                                        () => '🔄'
                                    ),
                            }
                        ),
                        // h(
                        //     ElTooltip,
                        //     {
                        //         content: props.showSourceCode ? '查看图表' : '查看源码',
                        //         placement: 'top',
                        //     },
                        //     {
                        //         default: () =>
                        //             h(
                        //                 ElButton,
                        //                 {
                        //                     size: 'small',
                        //                     type: 'primary',
                        //                     text: true,
                        //                     bg: true,
                        //                     style: {
                        //                         background: 'rgba(255,255,255,0.2)',
                        //                         color: 'white',
                        //                         border: 'none',
                        //                     },
                        //                     onClick: props.toggleCode,
                        //                 },
                        //                 () => (props.showSourceCode ? '👁️' : '📝')
                        //             ),
                        //     }
                        // ),
                        h(
                            ElTooltip,
                            {
                                content: '复制代码',
                                placement: 'top',
                            },
                            {
                                default: () =>
                                    h(
                                        ElButton,
                                        {
                                            size: 'small',
                                            type: 'primary',
                                            text: true,
                                            bg: true,
                                            style: {
                                                background: 'rgba(255,255,255,0.2)',
                                                color: 'white',
                                                border: 'none',
                                            },
                                            // 🎯 用户自定义复制逻辑演示 - 完全接管
                                            onClick: async () => {
                                                try {
                                                    const customContent = `\n\n${props.rawContent}\n\n`;
                                                    await navigator.clipboard.writeText(customContent);
                                                    ElMessage.success('🎉 复制成功！');
                                                } catch (err) {
                                                    console.error('❌ 自定义复制失败:', err);
                                                }
                                            },
                                        },
                                        () => '📋'
                                    ),
                            }
                        ),
                        h(
                            ElTooltip,
                            {
                                content: '下载图片',
                                placement: 'top',
                            },
                            {
                                default: () =>
                                    h(
                                        ElButton,
                                        {
                                            size: 'small',
                                            type: 'primary',
                                            text: true,
                                            bg: true,
                                            style: {
                                                background: 'rgba(255,255,255,0.2)',
                                                color: 'white',
                                                border: 'none',
                                            },
                                            onClick: props.download,
                                        },
                                        () => '💾'
                                    ),
                            }
                        ),
                    ]),
                ]
            );
        },
    };
};
/**
 * @description 创建包含知识图谱的 codeXSlot 配置
 * @param {Object} options - 配置选项
 * @param {String} options.title - 标题
 * @param {Object} options.knowledgeGraphData - 知识图谱数据
 * @param {String} options.rootNodeId - 根节点ID
 * @returns {Object} 返回配置好的 codeXSlot 对象
 */
export const createKnowledgeGraphCodeXSlot = (options = {}) => {
    const { title = '', data, rootNodeId = 'root' } = options;

    return createCodeXSlot({
        title,
        knowledgeGraph: (props, config) => {
            if (!data) {
                return h('div', '知识图谱数据未提供');
            }
            return h(KnowledgeGraph, {
                data: data,
                rootNodeId: rootNodeId,
            });
        },
    });
};
/**
 * @description 默认的 selfCodeXSlot（保持向后兼容）
 */
export const selfCodeXSlot = createCodeXSlot();

export const selfMermaidConfig = {
    showToolbar: true,
    showFullscreen: false,
    showZoomIn: true,
    showZoomOut: true,
    showReset: true,
    showDownload: false,
    toolbarStyle: {
        background: 'linear-gradient(135deg, #8b5cf6 0%, #a855f7 100%)',
        boxShadow: '0 4px 16px rgba(139, 92, 246, 0.3)',
        borderRadius: '8px',
    },
    iconColor: '#FFFFFF',
    tabTextColor: '#FFFFFF',
};
