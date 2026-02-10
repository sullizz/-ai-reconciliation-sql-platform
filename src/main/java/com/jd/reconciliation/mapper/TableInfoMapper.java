package com.jd.reconciliation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jd.reconciliation.entity.TableInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 表信息Mapper
 *
 * @author reconciliation-platform
 */
@Mapper
public interface TableInfoMapper extends BaseMapper<TableInfo> {

    /**
     * 根据域ID查询表列表
     */
    @Select("SELECT * FROM table_info WHERE domain_id = #{domainId} ORDER BY id")
    List<TableInfo> selectByDomainId(@Param("domainId") Long domainId);

    /**
     * 查询表详情（包含字段）
     */
    TableInfo selectDetailWithColumns(@Param("tableId") Long tableId);
}
