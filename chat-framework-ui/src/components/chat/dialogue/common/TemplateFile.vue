<script setup>
import { FilesCard } from 'vue-element-plus-x';
import { computed, onMounted, ref } from 'vue';
import { uploadFile } from '@/api/chat/dialogue/index.js';
import { showHeaderFlog, isExpandFrom } from '@/components/chat/dialogue/store/input.js';
import { useFilesStore } from '@/components/chat/dialogue/store/modules/files';

import { getTemplateList } from '@/api/chat/dialogue/data-indicator-api.js';

defineOptions({
    name: 'FileList',
});

const filesStore = useFilesStore();
const { filesList } = storeToRefs(filesStore);

// 定义props和emits
const props = defineProps({
    searchKeyword: {
        type: String,
        default: '',
    },
});

// MIME类型映射 + 后缀转文件类型的映射
const getMimeTypeBySuffix = suffix => {
    const mimeMap = {
        docx: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
        xlsx: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
        pdf: 'application/pdf',
        pptx: 'application/vnd.openxmlformats-officedocument.presentationml.presentation',
        txt: 'text/plain',
        md: 'text/markdown',
        png: 'image/png',
        jpg: 'image/jpeg',
        mp3: 'audio/mpeg',
        mp4: 'video/mp4',
        zip: 'application/zip',
    };
    return mimeMap[suffix.toLowerCase()] || 'application/octet-stream';
};

const emit = defineEmits(['select-file', 'select-additional-content']);

/**
 * @description 处理附加内容点击事件
 */
const handleAdditionalContentClick = () => {
    emit('select-additional-content', additionalContent.value);
};

// 后缀名转组件识别的file.fileType（核心：匹配FilesCard的图标类型）
const suffixToFileType = suffix => {
    const typeMap = {
        doc: 'word',
        docx: 'word',
        xls: 'excel',
        xlsx: 'excel',
        ppt: 'ppt',
        pptx: 'ppt',
        pdf: 'pdf',
        txt: 'txt',
        md: 'mark',
        png: 'image',
        jpg: 'image',
        jpeg: 'image',
        mp3: 'audio',
        mp4: 'video',
        zip: 'zip',
        rar: 'zip',
        js: 'code',
        json: 'code',
        sql: 'database',
        link: 'link',
        three: 'three',
    };
    return typeMap[suffix.toLowerCase()] || 'file'; // 兜底为通用文件类型
};

// 自己定义文件颜色2
const colorMap2 = {
    word: '#0078D4',
    excel: '#4CB050',
    ppt: '#FF9933',
    pdf: '#E81123',
    txt: '#666666',
    mark: '#FFA500',
    image: '#B490F3',
    audio: '#00B2EE',
    video: '#2EC4B6',
    three: '#00C8FF',
    code: '#00589F',
    database: '#F5A623',
    link: '#007BFF',
    zip: '#888888',
    file: '#F0D9B5',
    unknown: '#D8D8D8',
};

// 文件列表配置
const fileList = ref([]);

// 附加内容
const additionalContent = ref();

/**
 * @description 根据关键字过滤文件列表
 */

const filteredFileList = computed(() => {
    const keyword = props.searchKeyword.trim().toLowerCase();

    if (!keyword) return fileList.value;

    // 按关键字匹配文件类型
    const keywordTypeMap = {
        报告: 'report',
        表格: 'table',
        ppt: 'ppt',
        演示: 'ppt',
        文档: 'pdf',
        记录: 'txt',
        说明: 'mark',
        图片: 'image',
        音频: 'audio',
        视频: 'video',
        代码: 'code',
        压缩: 'zip',
    };

    // 匹配关键字对应的类型
    const matchType = Object.entries(keywordTypeMap).find(([key]) => keyword.includes(key))?.[1];
    return matchType ? fileList.value.filter(file => file.type === matchType) : [];
});

/**
 * @description 是否显示附加内容
 */
const showAdditionalContent = computed(() => {
    // 当没有搜索关键字或关键字没有匹配到任何文件时显示附加内容
    return !props.searchKeyword.trim() || filteredFileList.value.length === 0;
});

const handleFileCardClick = async file => {
    try {
        // fetch 获取文件内容
        const response = await fetch(file.filePath);
        // 创建 Blob 对象
        const blob = await response.blob();
        const mimeType = blob.type || getMimeTypeBySuffix(file.suffix);
        showHeaderFlog.value = true;
        // 创建File对象
        const actualFile = new File([blob], file.filePath);
        isExpandFrom.value = true;

        // 上传文件
        const formData = new FormData();
        formData.append('file', actualFile);
        const { data: fileUrl } = await uploadFile(formData);
        filesStore.setFileListUrl(fileUrl);

        const templateFile = {
            ...file,
            fileUrl: fileUrl,
            showDelIcon: true,
            fileSize: blob.size, // 使用实际的字节大小，而不是预设值
        };

        filesStore.setFilesList([templateFile]);

        // 发送完整文件信息
        emit('select-file', templateFile);
    } catch (error) {
        console.error('模板文件处理失败:', error);
        emit('select-file', file);
    }
};

onMounted(() => {
    getTemplateList({ status: 1 })
        .then(res => {
            // 确保数据存在且为数组
            const templateList = res?.data?.data || [];

            // 处理文本内容
            const textItem = templateList.find(item => item.type === 'text');
            additionalContent.value = textItem?.content || additionalContent.value;

            // 处理文件列表：过滤+映射+补全属性+截取前5条
            fileList.value = templateList
                .filter(item => item.type !== 'text' && item.content)
                .map((item, index) => {
                    // 提取文件名后缀（从content/name中解析）
                    const fileName = item.name || item.content || '';
                    const suffix = fileName.split('.').pop() || 'file';

                    // 转换为组件识别的type
                    const fileType = suffixToFileType(suffix);

                    return {
                        id: item.id,
                        uid: item.id || `file_${index + 1}`,
                        name: item.name || `未命名文件${index + 1}`,
                        type: item.type,
                        fileType: fileType,
                        suffix: suffix,
                        filePath: item.content || '',
                        fileSize: item.fileSize || Math.floor(Math.random() * 10000 + 1000),
                    };
                })
                .slice(0, 5); // 截取前5条
        })
        .catch(err => {
            // 错误兜底：保留初始示例数据
            console.error('获取模板列表失败:', err);
        });
});
</script>

<template>
    <div class="flex flex-col gap-2">
        <div class="files-card-container-wrapper">
            <div class="files-card-container">
                <FilesCard
                    v-for="file in filteredFileList"
                    :key="file.uid"
                    :uid="file.uid"
                    :name="file.name"
                    :icon-color="colorMap2[file.fileType]"
                    :file-type="file.fileType"
                    class="file-card"
                    :file-size="file.fileSize"
                    @click="handleFileCardClick(file)"
                ></FilesCard>
                <div
                    v-if="showAdditionalContent && additionalContent"
                    class="additional-content"
                    @click="handleAdditionalContentClick"
                >
                    {{ additionalContent }}
                </div>
            </div>
        </div>
    </div>
</template>

<style scoped lang="scss">
.files-card-container-wrapper {
    display: flex;
    gap: 12px;
    flex-direction: column;

    .files-card-container {
        display: flex;
        flex-wrap: wrap;
        gap: 8px;
    }
}

.file-card {
    margin-bottom: 20px;
}

.file-size {
    font-size: 12px;
    color: #909399;
    margin-left: 8px;
}

.additional-content {
    margin-top: 16px;
    line-height: 1.5;
    color: #606266;
    border: 1px solid #e0e0e0;
    border-radius: 6px;
    padding: 20px;
    background: #fff;
    margin-bottom: 20px;
    cursor: pointer;
    transition: all 0.3s;

    &:hover {
        background: #f5f7fa;
        border-color: #c6e2ff;
        box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
    }
}
</style>
