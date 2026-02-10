package com.jd.reconciliation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jd.reconciliation.entity.ReconciliationSql;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 生成的核对SQLMapper
 *
 * @author reconciliation-platform
 */
@Mapper
public interface ReconciliationSqlMapper extends BaseMapper<ReconciliationSql> {

    /**
     * 分页查询SQL列表（带配置信息）
     */
    IPage<ReconciliationSql> selectPageWithConfig(Page<ReconciliationSql> page, @Param("keyword") String keyword);
}
