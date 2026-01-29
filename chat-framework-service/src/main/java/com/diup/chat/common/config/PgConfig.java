package com.diup.chat.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "pgvector")
@Data
public class PgConfig {

	private String host;

	private int port;

	private String database;

	private String user;

	private String password;

	private String tableInfo;

	private String ruleInfo;

	private int maxSegmentSizeChart;

	private int maxSegmentSizePrompt;

	private int minSegmentSizeChart;

	private int minSegmentSizePrompt;

	private String delimiter;

}
