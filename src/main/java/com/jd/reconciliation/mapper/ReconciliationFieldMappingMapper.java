package com.jd.reconciliation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jd.reconciliation.entity.ReconciliationFieldMapping;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 核对字段映射Mapper
 *
 * @author reconciliation-platform
 */
@Mapper
public interface ReconciliationFieldMappingMapper extends BaseMapper<ReconciliationFieldMapping> {

    /**
     * 根据配置ID查询字段映射（带字段名）
     */
    @Select("SELECT m.*, " +
            "c1.column_name AS source_field_name, " +
            "c2.column_name AS target_field_name " +
            "FROM reconciliation_field_mapping m " +
            "LEFT JOIN column_info c1 ON m.source_field_id = c1.id " +
            "LEFT JOIN column_info c2 ON m.target_field_id = c2.id " +
            "WHERE m.config_id = #{configId} " +
            "ORDER BY m.sort_order, m.id")
    List<ReconciliationFieldMapping> selectByConfigIdWithFieldNames(@Param("configId") Long configId);
}
