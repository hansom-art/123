package com.example.scholarship.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.scholarship.entity.Department;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 系 Mapper
 */
@Mapper
public interface DepartmentMapper extends BaseMapper<Department> {

    /** 空系物理删除：释放 name 唯一键，便于以后重新创建同名系 */
    @Delete("DELETE FROM department WHERE id = #{id}")
    int deletePhysical(@Param("id") Long id);
}
