package com.jd.reconciliation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jd.reconciliation.entity.Domain;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 业务域Mapper
 *
 * @author reconciliation-platform
 */
@Mapper
public interface DomainMapper extends BaseMapper<Domain> {

    /**
     * 查询域树结构
     */
    @Select("SELECT * FROM domain ORDER BY parent_id, id")
    List<Domain> selectTree();
}
