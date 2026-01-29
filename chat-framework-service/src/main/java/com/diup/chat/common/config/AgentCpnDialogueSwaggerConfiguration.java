package com.diup.chat.common.config;

import com.diup.chat.common.constant.CommonConstant;
import lombok.AllArgsConstructor;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger配置类
 * @author WCP
 */
@Configuration(proxyBeanMethods = false)
@AllArgsConstructor
public class AgentCpnDialogueSwaggerConfiguration {

	/**
	 * 创建一个GroupedOpenApi Bean，用于配置和暴露OpenAPI接口。
	 *
	 * @return 返回配置好的GroupedOpenApi实例
	 */
	@Bean
	public GroupedOpenApi agentCpnDialogueApi() {
		return GroupedOpenApi.builder()
				.group(CommonConstant.CPN_CN_NAME)
				.packagesToScan(CommonConstant.PACKAGES)
				.build();
	}

}
