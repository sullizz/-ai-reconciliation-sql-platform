package com.jd.reconciliation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jd.reconciliation.entity.ReconciliationTable;
import org.apache.ibatis.annotations.Mapper;

/**
 * 核对涉及的表Mapper
 *
 * @author reconciliation-platform
 */
@Mapper
public interface ReconciliationTableMapper extends BaseMapper<ReconciliationTable> {
}
