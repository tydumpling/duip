import { reactive } from 'vue';

export const ToolConfig = reactive({
    infoData: [
        { label: '任务名称', value: '' },
        { label: '来源数据源', value: '' },
        { label: '待采集数据表', value: '' },
        { label: '目标数据源', value: '' },
        { label: '目标数据表', value: '' },
    ],
    itemsPerRow: 2,
    title: '采集信息查询工具',
});

// 封装更新方法（适配 ref 数组）
export const updateToolConfigInfo = newInfo => {
    newInfo.forEach((item, index) => {
        if (ToolConfig.infoData[index]) {
            // 直接更新 ref 数组的元素属性
            ToolConfig.infoData[index].value = item.value;
        } else {
            ToolConfig.infoData.push(item);
        }
    });
};
