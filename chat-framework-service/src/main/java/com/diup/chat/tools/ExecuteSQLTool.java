package com.diup.chat.tools;

import com.diup.component.common.entity.ToolResult;
import com.diup.component.common.enums.ToolStatus;
import com.diup.component.common.service.InteractTool;
import com.diup.component.depend.annotation.ToolType;
import com.diup.component.depend.enums.ToolTypeEnum;
import com.diup.component.util.utils.SpringContextUtil;
import lombok.Data;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

@Data
@Component
public class ExecuteSQLTool implements InteractTool {

	@Override
	@ToolType(type = ToolTypeEnum.NORMAL, keyword = "tools-dialogue-normal-question")
	@Tool(description = """
		当需要验证SQL语句时，请使用此工具。
		该工具返回表中内容
		""")
	public ToolResult execute(@ToolParam(description = "需要执行的sql语句") String sql) {
		DataSource dataSource = SpringContextUtil.getBean(DataSource.class);
		try (
			Connection connection = DataSourceUtils.getConnection(dataSource);
			PreparedStatement ignored = connection.prepareStatement(sql)
		) {
			// 构造包含SQL语句和表名的结果字符串
			ToolResult success = ToolResult.success(sql);
			// 设置Agent状态为已完成
			success.setStatus(ToolStatus.SUCCESS);
			return success;
		} catch (SQLException e) {
			// 构造包含SQL语句和表名的结果字符串
			ToolResult success = ToolResult.error("错误信息："+e.getMessage());
			// 设置Agent状态为已完成
			success.setStatus(ToolStatus.ERROR);
			return success;
		}
	}
}
