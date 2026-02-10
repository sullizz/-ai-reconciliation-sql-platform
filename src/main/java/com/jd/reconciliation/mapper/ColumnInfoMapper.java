package com.jd.reconciliation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jd.reconciliation.entity.ColumnInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 字段信息Mapper
 *
 * @author reconciliation-platform
 */
@Mapper
public interface ColumnInfoMapper extends BaseMapper<ColumnInfo> {

    /**
     * 根据表ID查询字段列表
     */
    @Select("SELECT * FROM column_info WHERE table_id = #{tableId} ORDER BY sort_order, id")
    List<ColumnInfo> selectByTableId(@Param("tableId") Long tableId);

    /**
     * 查询表的分区字段
     */
    @Select("SELECT column_name FROM column_info WHERE table_id = #{tableId} AND is_partition = 1")
    List<String> selectPartitionsByTableId(@Param("tableId") Long tableId);
}
