package com.diup.chat.utils;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import com.diup.component.common.entity.ToolResult;
import com.diup.component.common.enums.ToolStatus;
import dev.langchain4j.data.document.splitter.DocumentByRegexSplitter;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.query.Query;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;

import java.util.List;
import java.util.regex.Pattern;

public class AgentUtil {
    private AgentUtil() {
        // 不实例化
    }

    /**
     * 进行ai问询
     *
     * @param url     请求路径
     * @param message 用户输入的消息
     * @return 包含识别结果的JSONObject对象
     *
     * 示例用法:
     * String result = AgentUtil.queryBlocking("http://localhost:8080/api/sceneMatch", "我想查询数据目录");
     */
    public static String queryBlocking(String url, String message) {
        JSONObject jsonObject = new JSONObject();
        jsonObject.set("prompt", message);
        String data = jsonObject.toStringPretty();
        HttpResponse response = HttpRequest.post(url)
                .timeout(3000000)
                .body(data)
                .execute();
        return response.body();
    }

	public static ToolResult getToolResult(PgVectorEmbeddingStore embeddingStore, EmbeddingModel embeddingModel, String prompt) {
		ContentRetriever retriever = EmbeddingStoreContentRetriever.builder()
			.embeddingStore(embeddingStore)
			.embeddingModel(embeddingModel)
			//设置最小匹配分数为0.5，低于此分数的结果将被过滤
			.minScore(0.5)
			//设置最大返回结果数量为1
			.build();
		List<Content> retrieve = retriever.retrieve(Query.from(prompt));
		String text;
		ToolResult toolResult = new ToolResult();
		if (!retrieve.isEmpty()) {
			Content content = retrieve.get(0);
			text = content.textSegment().text();
			toolResult.setResult(text);
			toolResult.setStatus(ToolStatus.SUCCESS);
			return toolResult;
		}
		toolResult.setResult(null);
		toolResult.setStatus(ToolStatus.ERROR);
		return toolResult;
	}

	/**
	 * 根据分割参数对字符串进行分片处理后保存进向量数据库
	 *
	 * @param maxLength     最大长度
	 * @param stringBuilder 需要分片的字符串构建器
	 * @return 分片后的字符串数组
	 */
	public static void getStrings(String maxLength, StringBuilder stringBuilder,String delimiter,EmbeddingModel embeddingModel,PgVectorEmbeddingStore pg) {
		// 声明结果字符串数组
		String[] result;
		// 判断分割符是否为空
		// 分割符不为空，则创建正则表达式分割器
		DocumentByRegexSplitter documentByRegexSplitter = new DocumentByRegexSplitter(Pattern.quote(delimiter),
			delimiter,
			Integer.parseInt(maxLength),
			0);
		// 获取待分割的字符串
		String string = stringBuilder.toString();
		// 调用分割器的split方法对字符串进行分片处理
		result = documentByRegexSplitter.split(string);
		// 返回分片处理结果
		for (String s : result) {
			// 判断当前分片是否非空（使用工具类判断）
			if (StrUtil.isNotBlank(s)) {
				// 调用嵌入模型将文本转换为向量
				Response<Embedding> embed = embeddingModel.embed(s);
				// 创建文本片段对象
				TextSegment textSegment = TextSegment.textSegment(s);
				// 将向量和文本片段存储到向量数据库中
				pg.add(embed.content(), textSegment);
			}
		}
	}

}
