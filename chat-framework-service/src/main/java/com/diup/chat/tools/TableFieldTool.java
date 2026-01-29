package com.diup.chat.tools;

import com.diup.chat.utils.AgentUtil;
import com.diup.component.common.entity.ToolResult;
import com.diup.component.common.factory.PgVectorStoreFactory;
import com.diup.component.common.service.InteractTool;
import com.diup.component.depend.annotation.ToolType;
import com.diup.component.depend.enums.ToolTypeEnum;
import com.diup.component.util.utils.SpringContextUtil;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import lombok.Data;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Data
@Component
public class TableFieldTool implements InteractTool {

	final PgVectorStoreFactory factory;

	@Override
	@ToolType(type = ToolTypeEnum.NORMAL, keyword = "tools-dialogue-normal-question")
	@Tool(description = """
		当需要查询表的字段信息时，请使用此工具。
		该工具返回表的字段描述信息
		""")
	public ToolResult execute(@ToolParam(description = "需要查询表的字段信息的表名") String tableName) {
		EmbeddingModel embeddingModel = SpringContextUtil.getBean(EmbeddingModel.class);
		PgVectorEmbeddingStore tableFieldStore = factory.getStore("table_field_info");
		return AgentUtil.getToolResult(tableFieldStore, embeddingModel,tableName);
	}
}
