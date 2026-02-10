package com.jd.reconciliation;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * AI辅助Hive表核对SQL生成平台
 *
 * @author reconciliation-platform
 */
@SpringBootApplication
@MapperScan("com.jd.reconciliation.mapper")
public class ReconciliationApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReconciliationApplication.class, args);
    }
}
