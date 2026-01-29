// 对话聊天的文件上传列表
import { defineStore } from 'pinia';
import { ref } from 'vue';

export const useFilesStore = defineStore('files', () => {
    const filesList = ref([]);
    const fileListUrl = ref('');
    // 设置文件列表
    const setFilesList = list => {
        filesList.value = list;
    };
    const setFileListUrl = list => {
        fileListUrl.value = list;
    };

    // 根据索引删除 文件
    const deleteFileByIndex = index => {
        filesList.value.splice(index, 1);
    };
    const clear = () => {
        filesList.value = [];
        fileListUrl.value = '';
    };
    return {
        filesList,
        fileListUrl,
        setFilesList,
        setFileListUrl,
        deleteFileByIndex,
        clear,
    };
});
