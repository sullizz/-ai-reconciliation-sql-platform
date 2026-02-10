package com.jd.reconciliation.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.FileCopyUtils;

import javax.sql.DataSource;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * H2数据库初始化
 *
 * @author reconciliation-platform
 */
@Configuration
public class H2InitConfig {

    private static final Logger log = LoggerFactory.getLogger(H2InitConfig.class);

    @Autowired
    private DataSource dataSource;

    @Bean
    public CommandLineRunner initDatabase() {
        return args -> {
            try {
                JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

                // 读取并执行初始化脚本
                ClassPathResource resource = new ClassPathResource("sql/h2-init.sql");
                if (resource.exists()) {
                    String sql = FileCopyUtils.copyToString(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));
                    // 分割SQL语句并执行
                    String[] statements = sql.split(";");
                    for (String statement : statements) {
                        statement = Arrays.stream(statement.split("\\R"))
                                .map(String::trim)
                                .filter(line -> !line.isEmpty() && !line.startsWith("--"))
                                .collect(Collectors.joining(" "))
                                .trim();
                        if (!statement.isEmpty()) {
                            try {
                                jdbcTemplate.execute(statement);
                                log.info("执行SQL成功: {}", statement.substring(0, Math.min(50, statement.length())));
                            } catch (Exception e) {
                                log.warn("执行SQL失败（可能已存在）: {}", statement.substring(0, Math.min(50, statement.length())));
                            }
                        }
                    }

                    // 为已有库补齐domain_relation新增字段（幂等执行）
                    try {
                        jdbcTemplate.execute("ALTER TABLE domain_relation ADD COLUMN source_handle VARCHAR(20)");
                    } catch (Exception ignored) {
                    }
                    try {
                        jdbcTemplate.execute("ALTER TABLE domain_relation ADD COLUMN target_handle VARCHAR(20)");
                    } catch (Exception ignored) {
                    }
                    try {
                        jdbcTemplate.execute("ALTER TABLE domain_relation ADD COLUMN relation_direction VARCHAR(20)");
                    } catch (Exception ignored) {
                    }

                    // MySQL语法兜底（若是MySQL数据库）
                    try {
                        jdbcTemplate.execute("ALTER TABLE domain_relation ADD COLUMN source_handle VARCHAR(20) NULL");
                    } catch (Exception ignored) {
                    }
                    try {
                        jdbcTemplate.execute("ALTER TABLE domain_relation ADD COLUMN target_handle VARCHAR(20) NULL");
                    } catch (Exception ignored) {
                    }
                    try {
                        jdbcTemplate.execute("ALTER TABLE domain_relation ADD COLUMN relation_direction VARCHAR(20) NULL");
                    } catch (Exception ignored) {
                    }

                    // 兜底创建AI对话历史表（MySQL/H2均可执行）
                    try {
                        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS ai_conversation (" +
                                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                                "conversation_id VARCHAR(64) NOT NULL, " +
                                "role VARCHAR(20) NOT NULL, " +
                                "content TEXT, " +
                                "config_id BIGINT, " +
                                "created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                                ")");
                    } catch (Exception ignored) {
                    }
                    try {
                        jdbcTemplate.execute("CREATE INDEX idx_conversation_id ON ai_conversation(conversation_id)");
                    } catch (Exception ignored) {
                    }
                    try {
                        jdbcTemplate.execute("CREATE INDEX idx_config_id ON ai_conversation(config_id)");
                    } catch (Exception ignored) {
                    }

                    log.info("H2数据库初始化完成");
                }
            } catch (Exception e) {
                log.error("H2数据库初始化失败", e);
            }
        };
    }
}
