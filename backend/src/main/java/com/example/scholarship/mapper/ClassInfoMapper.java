package com.example.scholarship.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.scholarship.entity.ClassInfo;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 班级 Mapper
 */
@Mapper
public interface ClassInfoMapper extends BaseMapper<ClassInfo> {

    /** 空班级物理删除：释放 class_name 唯一键，便于以后重新创建同名班级 */
    @Delete("DELETE FROM class_info WHERE id = #{id}")
    int deletePhysical(@Param("id") Long id);
}
