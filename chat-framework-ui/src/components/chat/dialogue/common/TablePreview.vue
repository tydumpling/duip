<template>
    <div class="table-preview-container">
        <!-- 加载状态 -->
        <div v-if="false" class="loading-wrapper">
            <el-icon class="is-loading">
                <Loading />
            </el-icon>
            <span class="loading-text">文件加载中...</span>
        </div>

        <!-- 错误状态 -->
        <div v-else-if="error" class="error-wrapper">
            <el-icon class="error-icon">
                <WarningFilled />
            </el-icon>
            <p class="error-text">{{ error }}</p>
            <el-button type="primary" size="small" @click="handleRetry">重试</el-button>
        </div>

        <!-- 文件预览内容 -->
        <div v-else class="preview-content">
            <!-- 文件 URL 为空 -->
            <div v-if="!fileUrl" class="unsupported-wrapper">
                <el-icon class="unsupported-icon">
                    <Document />
                </el-icon>
                <p class="unsupported-text">未提供文件 URL</p>
                <p class="unsupported-hint">请传入有效的文件 URL 进行预览</p>
            </div>

            <!-- Word 文档预览 -->
            <VueOfficeDocx
                v-else-if="isDocx"
                :src="fileUrl"
                style="height: 100%"
                @rendered="handleRendered"
                @error="handleError"
                :options="{
                    className: 'docx', // 样式类名前缀
                    inWrapper: true, // 启用外包装渲染
                    ignoreWidth: false, // 不忽略页面宽度
                    ignoreHeight: false, // 不忽略页面高度
                    ignoreFonts: false, // 渲染字体
                    breakPages: true, // 启用分页符分页
                    ignoreLastRenderedPageBreak: false, // 不忽略最后的分页符
                    experimental: false, // 关闭实验特性
                    trimXmlDeclaration: true, // 去除 xml 声明
                    useBase64URL: false, // 不使用Base64图片
                    useMathMLPolyfill: false, // 不加载MathML polyfill
                    showChanges: false, // 不显示修订痕迹
                    debug: false, // 不开启调试
                }"
            />

            <!-- Excel 表格预览 -->
            <VueOfficeExcel
                v-else-if="isExcel"
                :src="fileUrl"
                style="height: 100%"
                @rendered="handleRendered"
                @error="handleError"
                :options="{
                    minColLength: 20,
                    minRowLength: 100,
                    widthOffset: 10, // 在默认渲染的列表宽度上再加10px宽
                    heightOffset: 10, // 在默认渲染的列表高度上再加10px高
                    beforeTransformData(workbookData) {
                        // 修改workbookData，可以打印出来看看数据格式
                        return workbookData;
                    },
                    transformData(workbookData) {
                        // 修改workbookData，可以打印出来看看数据格式
                        return workbookData;
                    },
                }"
            />

            <!-- PDF 文档预览 -->
            <VueOfficePdf
                v-else-if="isPdf"
                :src="fileUrl"
                style="height: 100%"
                @rendered="handleRendered"
                @error="handleError"
            />

            <!-- 不支持的文件格式 -->
            <div v-else class="unsupported-wrapper">
                <el-icon class="unsupported-icon">
                    <Document />
                </el-icon>
                <p class="unsupported-text">不支持的文件格式</p>
                <p class="unsupported-hint">当前仅支持 .docx、.xlsx、.xls 和 .pdf 格式的文件预览</p>
            </div>
        </div>
    </div>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue';
import { ElMessage } from 'element-plus';
import { Loading, WarningFilled, Document } from '@element-plus/icons-vue';
import VueOfficeDocx from '@vue-office/docx/lib/v3/vue-office-docx.mjs';
import '@vue-office/docx/lib/v3/index.css';
import '@vue-office/excel/lib/v3/index.css';
import VueOfficeExcel from '@vue-office/excel/lib/v3/vue-office-excel.mjs';
import VueOfficePdf from '@vue-office/pdf/lib/v3/vue-office-pdf.mjs';

defineOptions({
    name: 'TablePreview',
});

/**
 * @description 文件预览组件
 * 支持 docx、excel 和 pdf 格式的文件预览
 */

// Props 定义
const props = defineProps({
    /**
     * @description 文件预览 URL
     */
    fileUrl: {
        type: String,
        required: false,
        default: '',
    },
});

// 响应式状态
const loading = ref(false);
const error = ref('');

/**
 * @description 获取文件扩展名
 */
const fileExtension = computed(() => {
    if (!props.fileUrl) return '';
    const url = props.fileUrl.split('?')[0]; // 移除查询参数
    const parts = url.split('.');
    return parts.length > 1 ? parts[parts.length - 1].toLowerCase() : '';
});

/**
 * @description 判断是否为 Word 文档
 */
const isDocx = computed(() => {
    return fileExtension.value === 'docx';
});

/**
 * @description 判断是否为 Excel 表格
 */
const isExcel = computed(() => {
    return ['xls', 'xlsx'].includes(fileExtension.value);
});

/**
 * @description 判断是否为 PDF 文档
 */
const isPdf = computed(() => {
    return fileExtension.value === 'pdf';
});

/**
 * @description 处理文件渲染完成事件
 */
const handleRendered = () => {
    loading.value = false;
    error.value = '';

    // 处理空 p 标签：隐藏正文前没有内容的 p 标签
    nextTick(() => {
        const docxContainer = document.querySelector('.docx-wrapper .docx article');
        if (!docxContainer) return;

        const paragraphs = docxContainer.querySelectorAll('p');
        if (paragraphs.length === 0) return;

        // 判断 p 标签是否有内容
        const hasContent = p => {
            const text = p.textContent?.trim() || '';
            // 检查是否有文本内容或包含图片、表格等有意义的元素
            const hasMedia = p.querySelector('img, table, svg, canvas');
            return text.length > 0 || !!hasMedia;
        };

        // 查找第一个有内容的 p 标签
        let firstContentIndex = -1;
        for (let i = 0; i < paragraphs.length; i++) {
            if (hasContent(paragraphs[i])) {
                firstContentIndex = i;
                break;
            }
        }

        // 隐藏第一个有内容 p 标签之前的所有空 p 标签
        if (firstContentIndex > 0) {
            // 有内容的 p 标签存在，隐藏它之前的所有空 p 标签
            for (let i = 0; i < firstContentIndex; i++) {
                if (!hasContent(paragraphs[i])) {
                    paragraphs[i].style.display = 'none';
                }
            }
        } else if (firstContentIndex === -1) {
            // 所有 p 标签都是空的，隐藏第一个
            if (!hasContent(paragraphs[0])) {
                paragraphs[0].style.display = 'none';
            }
        }
    });
};

/**
 * @description 处理文件渲染错误事件
 */
const handleError = err => {
    loading.value = false;
    error.value = err?.message || '文件加载失败，请检查文件 URL 是否正确或文件是否存在';
    ElMessage.error(error.value);
};

/**
 * @description 重试加载
 */
const handleRetry = () => {
    error.value = '';
    loading.value = true;
    // 触发重新渲染
    const url = props.fileUrl;
    // 通过添加时间戳强制刷新
    if (url) {
        // 这里可以触发组件重新加载，但由于 vue-office 组件会自动响应 src 变化
        // 我们只需要重置状态即可
        setTimeout(() => {
            loading.value = false;
        }, 100);
    }
};

// 监听 fileUrl 变化，重置状态
watch(
    () => props.fileUrl,
    (newUrl, oldUrl) => {
        if (newUrl && newUrl !== oldUrl) {
            loading.value = true;
            error.value = '';
        } else if (!newUrl) {
            // 如果 fileUrl 为空，重置状态
            loading.value = false;
            error.value = '';
        }
    },
    { immediate: true }
);
</script>

<style scoped lang="scss">
.table-preview-container {
    width: 100%;
    min-height: 100%;
    display: flex;
    flex-direction: column;
    overflow: hidden;
    .vue-office-excel {
        min-height: 850px;
    }
    .vue-office-pdf {
        min-height: 850px;
    }
    .loading-wrapper {
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        height: 100%;
        gap: 12px;
        color: #909399;

        .is-loading {
            font-size: 32px;
            animation: rotating 2s linear infinite;
        }

        .loading-text {
            font-size: 14px;
        }
    }

    .error-wrapper {
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        height: 100%;
        gap: 16px;
        padding: 20px;
        color: #f56c6c;

        .error-icon {
            font-size: 48px;
        }

        .error-text {
            font-size: 14px;
            text-align: center;
            margin: 0;
        }
    }

    .preview-content {
        width: 100%;
        height: 100%;
        overflow: auto;
        background: #f5f5f5;
    }
    :deep(.docx-wrapper) {
        background-color: #fff;
        padding: 10px;
        .docx {
            min-height: 900px;
            box-shadow: none;
            article {
                p {
                    line-height: 24px;
                    margin-bottom: 12px;
                }
            }
        }
    }
    .unsupported-wrapper {
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        height: 100%;
        gap: 12px;
        padding: 20px;
        color: #909399;

        .unsupported-icon {
            font-size: 48px;
        }

        .unsupported-text {
            font-size: 16px;
            font-weight: 500;
            margin: 0;
        }

        .unsupported-hint {
            font-size: 12px;
            margin: 0;
            text-align: center;
        }
    }
}

@keyframes rotating {
    from {
        transform: rotate(0deg);
    }
    to {
        transform: rotate(360deg);
    }
}
</style>
