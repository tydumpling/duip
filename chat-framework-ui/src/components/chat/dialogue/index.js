// 导入组件
import { markRaw } from 'vue';
import dialogueInput from '@/components/chat/dialogue/main/dialogInput.vue';
import SelectionToolbar from '@/components/chat/dialogue/components/SelectionToolbar.vue';
import agentTree from '@/components/chat/dialogue/components/AgentLeft/agent-tree.vue';

// import { Ws } from "@/utils/ws";
// 右侧容器组件
import pageRightContainer from '@/components/chat/dialogue/components/pageRightContainer.vue';
import AgentHeader from '@/components/chat/dialogue/main/AgentHeader.vue';
// 智能回答界面组件
// 默认回答
import pageAgentAnswerDefault from '@/components/chat/dialogue/components/pageAgentAnswerDefault.vue';

//? 1、数据采集====================左侧页面
// 模糊查询生成内容
import cjmhCreate from '@/components/chat/dialogue/components/DataCollection/cjmhCreate.vue';
// 采集信息查询工具
import cjInfoTool from '@/components/chat/dialogue/components/DataCollection/cjInfoTool.vue';
// 采集任务生成工具
import cjGenerateTool from '@/components/chat/dialogue/components/DataCollection/cjGenerateTool.vue';
// 采集结果
import taskGenerateResult from '@/components/chat/dialogue/components/DataCollection/taskGenerateResult.vue';

// 资源类别配置工具
import zymlConfig from '@/components/chat/dialogue/components/DataCatalog/zymlConfig.vue';

import CreateTask from '@/components/chat/dialogue/components/DataCatalog/CreateTask.vue';
// 目录生成结果
import mlscResult from '@/components/chat/dialogue/components/DataCatalog/mlscResult.vue';
// 任务推荐
import cjTaskRecommend from '@/components/chat/dialogue/components/DataCollection/cjTaskRecommend.vue';

// ?1、数据采集====================右侧页面
// 编辑采集任务
import editCjrw from '@/components/chat/dialogue/components/DataCollection/editCjrw.vue';
//执行过程
import systemInfo from '@/components/chat/dialogue/components/DataCollection/systemInfo.vue';
// 贴源层-政策原文表
import policiesYwb from '@/components/chat/dialogue/components/DataCollection/policiesYwb.vue';
import Previewcj from '@/components/chat/dialogue/components/DataCollection/Previewcj.vue';
import ExecutionRecords from '@/components/chat/dialogue/components/DataCollection/ExecutionRecords.vue';

// ?2、智能目录====================右侧页面
// 系统信息资源生成目录 —— 详细配置目录信息

import dialogueInfoPzTool from '@/components/chat/dialogue/components/DataCatalog/dialogueInfoPzTool.vue';

// 编辑目录基本信息
import editBaseInfo from '@/components/chat/dialogue/components/DataCatalog/editBaseInfo.vue';

// 更新配置
import updataConfig from '@/components/chat/dialogue/components/DataCatalog/updataConfig.vue';
// 修改资源类别信息
import editCategory from '@/components/chat/dialogue/components/DataCatalog/editCategory.vue';
// 预览
import RightPreview from '@/components/chat/dialogue/components/DataCatalog/RightPreview.vue';
import CheckDetail from '@/components/chat/dialogue/components/DataCatalog/CheckDetail.vue';
// 执行过程
import thinkingProcess from '@/components/chat/dialogue/common/thinkingProcess.vue';
// 导入新创建的组件
import UserQuestion from '@/components/chat/dialogue/components/BubbleList/UserQuestion.vue';
import SystemAnswer from '@/components/chat/dialogue/components/BubbleList/SystemAnswer.vue';
import MessageWrapper from '@/components/chat/dialogue/components/MessageWrapper.vue';
// 思考结果
import thinkingResult from '@/components/chat/dialogue/common/thinkingResult.vue';
import thinkingContentStep from '@/components/chat/dialogue/common/thinkingContentStep.vue';
import stepError from '@/components/chat/dialogue/common/Error.vue';
// ?3、指标问数====================
import IndicatorData from '@/components/chat/dialogue/components/DataAsk/IndicatorData.vue';
import IndicatorKanban from '@/components/chat/dialogue/components/DataAsk/IndicatorKanban.vue';
import IndicatorSearch from '@/components/chat/dialogue/components/DataAsk/IndicatorSearch.vue';
import ImportResult from '@/components/chat/dialogue/components/DataAsk/ImportResult.vue';
import IndicatorQuery from '@/components/chat/dialogue/components/DataAsk/IndicatorQuery.vue';
import FilesExport from '@/components/chat/dialogue/common/FilesExport.vue';
import RightAskDatabaogao from '@/components/chat/dialogue/components/DataAsk/RightAskDatabaogao/index.vue';
// 指标问数右侧组件
import RightIndicatorInfo from '@/components/chat/dialogue/components/DataAsk/RightIndicatorInfo.vue';
import RightEditTablePreview from '@/components/chat/dialogue/common/RightEditTablePreview.vue';
import RightHistory from '@/components/chat/dialogue/components/AgentLeft/RightHistory.vue';
import stepMarkdown from '@/components/chat/dialogue/common/stepMarkdown.vue';
import MindMap from '@/components/chat/dialogue/common/MindMap.vue';
import KnowledgeGraph from '@/components/chat/dialogue/common/KnowledgeGraph.vue';
// ? 智能服务
// API配置工具
import ApiConfigTool from '@/components/chat/dialogue/components/DataFW/ApiConfigTool.vue';
import ApiGenerate from '@/components/chat/dialogue/components/DataFW/ApiGenerate.vue';
import ApiTestResult from '@/components/chat/dialogue/components/DataFW/ApiTestResult.vue';
import GenerateApi from '@/components/chat/dialogue/components/DataFW/GenerateApi.vue';
import ApiTestInterface from '@/components/chat/dialogue/components/DataFW/ApiTestInterface.vue';
// 服务预览组件
import ServicePreview from '@/components/chat/dialogue/components/DataFW/ServicePreview.vue';
// ! 公共组件
import TablePreview from '@/components/chat/dialogue/common/TablePreview.vue';
// 意图识别与分析
import createWorkFlow from '@/components/chat/dialogue/common/createWorkFlow.vue';

// 对话框表单组件

import cj1 from '@/components/chat/dialogue/components/fromComponents/cj1.vue';
import FileUploadList from '@/components/chat/dialogue/common/FileUploadList.vue';
import catalog from '@/components/chat/dialogue/components/fromComponents/catalog.vue';
import service from '@/components/chat/dialogue/components/fromComponents/service.vue';

// 创建组件映射表
const componentMap = {
    // 对话框表单组件
    cj1: markRaw(cj1),
    catalog: markRaw(catalog),
    service: markRaw(service),
    ws2: markRaw(FileUploadList),
    // 左侧数据采集组件

    cjmhCreate: markRaw(cjmhCreate),
    cjGenerateTool: markRaw(cjGenerateTool),
    taskGenerateResult: markRaw(taskGenerateResult),
    ApiConfigTool: markRaw(ApiConfigTool),
    ApiGenerate: markRaw(ApiGenerate),
    ApiTestResult: markRaw(ApiTestResult),
    GenerateApi: markRaw(GenerateApi),
    ApiTestInterface: markRaw(ApiTestInterface),
    // 意图识别与分析
    createWorkFlow: markRaw(createWorkFlow),
    // 目录基本信息配置工具
    dialogueInfoPzTool: markRaw(dialogueInfoPzTool),
    CheckDetail: markRaw(CheckDetail),
    KnowledgeGraph: markRaw(KnowledgeGraph),

    zymlConfig: markRaw(zymlConfig),
    mlscResult: markRaw(mlscResult),
    // 任务推荐
    cjTaskRecommend: markRaw(cjTaskRecommend),

    thinkingProcess: markRaw(thinkingProcess),

    // 右侧采集组件
    editCjrw: markRaw(editCjrw),
    systemInfo: markRaw(systemInfo),
    policiesYwb: markRaw(policiesYwb),

    // 右侧目录组件

    editBaseInfo: markRaw(editBaseInfo),
    CreateTask: markRaw(CreateTask),
    updataConfig: markRaw(updataConfig),
    editCategory: markRaw(editCategory),
    RightPreview: markRaw(RightPreview),
    Previewcj: markRaw(Previewcj),
    ExecutionRecords: markRaw(ExecutionRecords),
    // --------------------------------

    // 思考结构
    thinkingResult: markRaw(thinkingResult),
    thinkingContentStep: markRaw(thinkingContentStep),
    stepError: markRaw(stepError),
    cjInfoTool: markRaw(cjInfoTool),
    // --------------------------------

    // 指标问数
    IndicatorData: markRaw(IndicatorData),
    IndicatorKanban: markRaw(IndicatorKanban),
    IndicatorSearch: markRaw(IndicatorSearch),
    ImportResult: markRaw(ImportResult),
    RightIndicatorInfo: markRaw(RightIndicatorInfo),
    RightEditTablePreview: markRaw(RightEditTablePreview),
    IndicatorQuery: markRaw(IndicatorQuery),
    FilesExport: markRaw(FilesExport),
    stepMarkdown: markRaw(stepMarkdown),
    MindMap: markRaw(MindMap),
    // --------------------------------
    TablePreview: markRaw(TablePreview),
    RightAskDatabaogao: markRaw(RightAskDatabaogao),
    RightHistory: markRaw(RightHistory),

    // 服务预览组件
    ServicePreview: markRaw(ServicePreview),
};
export {
    componentMap,
    dialogueInput,
    agentTree,
    pageRightContainer,
    AgentHeader,
    pageAgentAnswerDefault,
    UserQuestion,
    SystemAnswer,
    MessageWrapper,
    SelectionToolbar,
};
