package com.jd.reconciliation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jd.reconciliation.entity.ReconciliationConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 核对配置Mapper
 *
 * @author reconciliation-platform
 */
@Mapper
public interface ReconciliationConfigMapper extends BaseMapper<ReconciliationConfig> {

    /**
     * 分页查询核对配置列表
     */
    IPage<ReconciliationConfig> selectPageWithDetail(Page<ReconciliationConfig> page, @Param("keyword") String keyword);
}
