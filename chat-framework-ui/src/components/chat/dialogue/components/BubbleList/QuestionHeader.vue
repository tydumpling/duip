<template>
    <div class="question-header">
        <!-- 问题内容 -->
        <div class="question-content" v-if="hasQuestion">
            <p class="question-text">{{ question }}</p>
        </div>

        <!-- 文件列表 -->
        <div class="files-section" v-if="hasFiles">
            <div class="files-list">
                <FilesCard
                    v-for="file in localFilesList"
                    :key="file.uid"
                    :uid="file.uid"
                    :name="file.fileName"
                    :file-type="file.fileType"
                    class="file-card"
                    :file-size="file.fileSize"
                    :hide-delete="true"
                    :url="file.fileUrl"
                />
            </div>
        </div>
    </div>
</template>

<script setup>
import { FilesCard } from 'vue-element-plus-x';
import { ref, watchEffect, computed } from 'vue';

defineOptions({
    name: 'QuestionHeader',
});

/**
 * 问题头部组件
 * 显示用户提问的内容和相关文件
 */

const props = defineProps({
    question: {
        type: String,
        required: true,
    },
    data: {
        type: Object,
        default: () => ({}),
    },
});

// 文件类型映射常量
const FILE_TYPE_MAP = {
    // 文档类型
    txt: 'txt',
    doc: 'word',
    docx: 'word',
    word: 'word',
    pdf: 'pdf',
    md: 'mark',

    // 表格类型
    xls: 'excel',
    xlsx: 'excel',
    excel: 'excel',
    // 演示文稿类型
    ppt: 'ppt',
    pptx: 'ppt',

    // 图片类型
    jpg: 'image',
    jpeg: 'image',
    png: 'image',
    gif: 'image',
    bmp: 'image',
    svg: 'image',
    webp: 'image',

    // 音频类型
    mp3: 'audio',
    wav: 'audio',
    flac: 'audio',
    aac: 'audio',

    // 视频类型
    mp4: 'video',
    mov: 'video',
    avi: 'video',
    mkv: 'video',

    // 压缩包类型
    zip: 'zip',
    rar: 'zip',
    '7z': 'zip',
    tar: 'zip',
    gz: 'zip',
};

/**
 * 根据文件名获取文件类型
 * @param {string} fileName - 文件名
 * @returns {string} 文件类型
 */
function getFileTypeFromName(fileName) {
    if (!fileName || typeof fileName !== 'string') {
        return 'file';
    }

    const extension = fileName.split('.').pop()?.toLowerCase();
    return FILE_TYPE_MAP[extension] || 'file';
}

/**
 * 本地文件列表
 */
const localFilesList = ref([]);

/**
 * 处理文件数据
 * @param {Object} data - 文件数据
 * @returns {Array} 处理后的文件列表
 */
const processFileData = data => {
    try {
        if (!data || typeof data !== 'object') {
            return [];
        }

        // 检查必要的文件信息
        if (!data.fileUrl || typeof data.fileUrl !== 'string') {
            return [];
        }

        // 生成唯一ID，确保不会重复
        const uid = data.uid || `${data.id || Date.now()}_${Math.random().toString(36).substr(2, 9)}`;

        return [
            {
                ...data,
                uid,
                fileType: getFileTypeFromName(data.fileType || data.fileName),
                // 确保文件名存在
                fileName: data.fileName || data.fileUrl.split('/').pop() || '未知文件',
            },
        ];
    } catch (error) {
        console.warn('处理文件数据时出错:', error);
        return [];
    }
};

/**
 * 计算属性：是否有文件
 */
const hasFiles = computed(() => localFilesList.value.length > 0);

/**
 * 计算属性：是否有问题内容
 */
const hasQuestion = computed(() => props.question && props.question.trim().length > 0);

// 监听数据变化
watchEffect(() => {
    try {
        localFilesList.value = processFileData(props.data);
    } catch (error) {
        console.error('监听数据变化时出错:', error);
        localFilesList.value = [];
    }
});
</script>

<style lang="scss" scoped>
.question-header {
    display: flex;
    flex-direction: column;
    gap: 12px;
}

.question-content {
    .question-text {
        font-size: 14px;
        line-height: 1.6;
        color: #333;
        margin: 0;
        padding: 12px 16px;
        background: #f8f9fa;
        border-radius: 8px;
        border-left: 4px solid #267ef0;
        word-break: break-word;
    }
}

.files-section {
    .files-header {
        font-size: 12px;
        font-weight: 500;
        color: #909399;
        text-transform: uppercase;
        letter-spacing: 0.5px;
    }

    .files-list {
        display: flex;
        flex-wrap: wrap;
        margin-right: 24px;

        .file-card {
            flex: 1;
            min-width: 200px;
            max-width: 300px;

            @media (max-width: 768px) {
                min-width: 100%;
                max-width: 100%;
            }
        }
    }
}

// 响应式设计
@media (max-width: 768px) {
    .question-header {
        gap: 8px;
    }

    .question-content .question-text {
        font-size: 13px;
        padding: 10px 12px;
    }

    .files-section .files-list {
        gap: 6px;
    }
}

// 深色模式支持
@media (prefers-color-scheme: dark) {
    .question-content .question-text {
        background: #2d2d2d;
        color: #e0e0e0;
        border-left-color: #4a9eff;
    }

    .files-section .files-header {
        color: #a0a0a0;
    }
}
</style>
