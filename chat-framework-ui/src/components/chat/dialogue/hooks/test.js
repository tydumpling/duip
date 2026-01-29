// 延时函数，返回Promise
const delay = ms => new Promise(resolve => setTimeout(resolve, ms));
import { useDialogueServiceStore } from '@/components/chat/dialogue/hooks/useSystemResponse.js';

/**
 * 添加系统组件到对话中
 * @param {Object} options 配置项
 */
function addSystemCom(options) {
    const DialogueService = useDialogueServiceStore();
    DialogueService.addSystemResponse(options);
}
const cjTestData = async () => {
    await delay(1000);

    addSystemCom({
        container: 'cj',
        components: [
            {
                name: 'thinkingResult',
                props: {
                    data: {
                        message: '解析采集任务数据源完成',
                        stepName: 'systemInfo',
                    },
                },
            },
        ],
    });

    await delay(1000);

    addSystemCom({
        container: 'cj',
        components: [
            {
                name: 'thinkingResult',
                props: {
                    data: {
                        message: '解析到采集任务数据表完成',
                        stepName: 'systemInfo',
                    },
                },
            },
        ],
    });

    await delay(1000);

    addSystemCom({
        container: 'cj',
        // 采集信息查询工具
        components: [
            {
                name: 'createWorkFlow',
            },
        ],
    });

    await delay(1000);

    addSystemCom({
        container: 'cj',
        components: [
            {
                name: 'thinkingResult',
                props: {
                    data: {
                        message: '调用数据表查询工具',
                        stepName: 'systemInfo',
                    },
                },
            },
        ],
    });

    await delay(1000);

    addSystemCom({
        container: 'cj',
        // 采集信息查询工具
        components: [
            {
                name: 'cjInfoTool',
            },
        ],
    });

    await delay(1000);

    addSystemCom({
        container: 'cj',
        components: [
            {
                name: 'thinkingResult',
                props: {
                    data: {
                        message: '生成数据采集任务完成',
                        stepName: 'systemInfo',
                    },
                },
            },
        ],
    });

    await delay(1000);

    addSystemCom({
        container: 'cj',
        // 采集信息查询工具
        components: [
            {
                name: 'cjGenerateTool',
            },
        ],
    });
};
const TestData = async () => {
    // await delay(1000);
    addSystemCom({
        container: 'sbsjsc',
        components: [
            {
                name: 'thinkingResult',
                props: {
                    data: {
                        message: '解析数据指标查询信息完成',
                    },
                },
            },
        ],
    });

    addSystemCom({
        container: 'sbsjsc',
        components: [
            {
                name: 'IndicatorKanban',
            },
        ],
        answerProps: {
            showProblemRecommend: true,
            showFeedback: true,
        },
    });
};
const mbwsTest = async () => {
    const firstID = 'zbcx';

    // addSystemCom({
    //     container: firstID,
    //     components: [
    //         {
    //             name: 'thinkingProcess',
    //             props: {
    //                 processState: 1,
    //                 thinkingContent: '啊实打实大萨达花见花开卡萨达',
    //             },
    //         },
    //     ],
    // });

    // addSystemCom({
    //     container: firstID,
    //     components: [
    //         {
    //             name: 'createWorkFlow',
    //             props: {
    //                 data: {
    //                     intent: '数据查询',
    //                     target: '指标查询工具',
    //                     source: '数据来源',
    //                     flow: ['指标信息工具查询', '指标数据查询结果', '问题推荐'],
    //                 },
    //             },
    //         },
    //     ],
    // });
    // addSystemCom({
    //     container: firstID,
    //     components: [
    //         {
    //             name: 'thinkingResult',
    //             props: {
    //                 data: {
    //                     message: '解析数据指标查询信息完成',
    //                 },
    //             },
    //         },
    //     ],
    // });
    addSystemCom({
        container: firstID,
        components: [
            {
                name: 'IndicatorSearch',
            },
        ],
    });
    addSystemCom({
        container: firstID,
        components: [
            {
                name: 'IndicatorData',
            },
        ],
    });
};
const zbcxTest = async () => {
    const firstID = 'zbcx';
    addSystemCom({
        container: firstID,
        components: [
            {
                name: 'thinkingProcess',
                props: {
                    processState: 1,
                    thinkingContent: '啊实打实大萨达花见花开卡萨达',
                },
            },
        ],
    });
    addSystemCom({
        container: firstID,
        components: [
            {
                name: 'createWorkFlow',
                props: {
                    data: {
                        intent: '数据查询',
                        target: '指标查询工具',
                        source: '数据来源',
                        flow: ['指标信息工具查询', '指标数据查询结果', '问题推荐'],
                    },
                },
            },
        ],
    });
    addSystemCom({
        container: firstID,
        components: [
            {
                name: 'thinkingResult',
                props: {
                    data: {
                        message: '解析数据指标查询基本信息完成',
                        stepName: 'systemInfo',
                    },
                },
            },
        ],
    });
    addSystemCom({
        container: firstID,
        components: [
            {
                name: 'IndicatorQuery',
            },
        ],
    });
};

const bgdsTest = async () => {
    addSystemCom({
        container: 'test',
        components: [
            {
                name: 'createWorkFlow',
                props: {
                    data: {
                        intent: '数据查询',
                        target: '表格导数工具',
                        flow: ['表格指标信息查询', '表格问数查询结果', '问题推荐'],
                    },
                },
            },
        ],
    });
    addSystemCom({
        container: 'test',
        components: [
            {
                name: 'thinkingResult',
            },
        ],
    });
    addSystemCom({
        container: 'test',
        components: [
            {
                name: 'FilesExport',
                props: {
                    isShowPreview: true,
                },
            },
        ],
        answerProps: {
            showProblemRecommend: true,
            showFeedback: true,
        },
    });
    // addSystemCom({
    //     container: 'test',
    //     components: [
    //         {
    //             name: 'TablePreview',
    //         },
    //     ],
    // });
};
const bgdwsest = async () => {
    addSystemCom({
        container: 'test',
        components: [
            {
                name: 'FilesExport',
                props: {
                    stepTitle: '报告问数结果',
                    lastStep: true,
                },
            },
        ],
    });
};

const testFW = async () => {
    addSystemCom({
        container: '1',
        components: [
            {
                name: 'GenerateApi',
            },
        ],
    });
    addSystemCom({
        container: 'bg',
        components: [
            {
                name: 'thinkingProcess',
                props: {
                    processState: 1,
                    thinkingContent: ``,
                },
            },
        ],
    });

    addSystemCom({
        container: 'bg',
        components: [
            {
                name: 'thinkingResult',
                props: {
                    data: {
                        message: '解析API接口基础信息完成',
                        stepName: 'systemInfo',
                    },
                },
            },
        ],
    });

    addSystemCom({
        container: 'bg',
        components: [
            {
                name: 'createWorkFlow',
                props: {
                    data: {
                        intent: '数据定位',
                        target: '身份证信息联接接口',
                        flow: ['接口信息解析', 'API参数配置', '接口测试工具', '数据返回结果'],
                    },
                },
            },
        ],
    });

    addSystemCom({
        container: 'bg',
        components: [
            {
                name: 'thinkingResult',
                props: {
                    data: {
                        message: '生成API接口配置工具',
                        stepName: 'systemInfo',
                    },
                },
            },
        ],
    });

    addSystemCom({
        container: 'bg',
        components: [
            {
                name: 'ApiConfigTool',
            },
        ],
    });

    addSystemCom({
        container: 'bg',
        components: [
            {
                name: 'ApiGenerate',
                props: {},
            },
        ],
    });
    addSystemCom({
        container: 'bg',
        components: [
            {
                name: 'ApiTestInterface',
                props: {},
            },
        ],
    });
    addSystemCom({
        container: 'bg',
        components: [
            {
                name: 'ApiTestResult',
                props: {},
            },
        ],
    });
};
const test1 = async () => {
    addSystemCom({
        container: 'test',
        components: [
            {
                name: 'CheckDetail',
            },
        ],
    });
};

const testFWDetail = async () => {
    addSystemCom({
        container: 'service',
        components: [
            {
                name: 'stepMarkdown',
                props: {
                    data: {
                        result: {
                            stepTitle: '这是测试的数据图标内容',
                            markdown: '',
                            chartTitle: '这是测试的数据图标内容',
                            knowledgeSource: ['知识来源1', '知识来源2', '知识来源3'],
                            showDownLoad: true, //控制是否显示下载按钮 默认不显示
                        },
                        messageId: 'test-service-001',
                    },
                },
            },
        ],
    });
};
const testHX = async () => {
    addSystemCom({
        container: 'test',
        // 采集信息查询工具
        components: [
            {
                name: 'createWorkFlow',
            },
        ],
    });
    addSystemCom({
        container: 'test',
        components: [
            {
                name: 'stepMarkdown',
                props: {
                    data: {
                        result: {
                            stepTitle: '思维导图',
                            markdown: `# 这是普通内容

\`\`\`mindmap
# 项目规划
## 前期准备
### 市场调研
### 需求分析
## 开发阶段
### 技术选型
### 分工安排
## 测试阶段
### 单元测试
### 集成测试
\`\`\`

这是其他内容`,
                            chartTitle: '思维导图示例',
                        },
                        messageId: 'test-service-001',
                    },
                },
            },
        ],
    });
};

export { TestData, cjTestData, zbcxTest, mbwsTest, bgdsTest, bgdwsest, testFW, test1, testFWDetail, testHX };
