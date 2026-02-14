package com.jd.reconciliation.config;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jd.reconciliation.entity.ReconciliationConfig;
import com.jd.reconciliation.entity.ReconciliationSql;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MyMetaObjectHandlerTest {

    private final MyMetaObjectHandler handler = new MyMetaObjectHandler();

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        assistant.setCurrentNamespace("test");
        TableInfoHelper.initTableInfo(assistant, ReconciliationSql.class);
        TableInfoHelper.initTableInfo(assistant, ReconciliationConfig.class);
    }

    @Test
    void insertFill_shouldPopulateGeneratedTimeForReconciliationSql() {
        ReconciliationSql sql = new ReconciliationSql();
        MetaObject metaObject = SystemMetaObject.forObject(sql);

        handler.insertFill(metaObject);

        assertNotNull(sql.getGeneratedTime());
    }

    @Test
    void insertFill_shouldKeepExistingGeneratedTime() {
        ReconciliationSql sql = new ReconciliationSql();
        LocalDateTime existingTime = LocalDateTime.of(2026, 2, 10, 10, 20, 30);
        sql.setGeneratedTime(existingTime);
        MetaObject metaObject = SystemMetaObject.forObject(sql);

        handler.insertFill(metaObject);

        assertEquals(existingTime, sql.getGeneratedTime());
    }
}
