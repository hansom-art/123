package com.example.scholarship.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.scholarship.entity.ProjectField;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 项目字段配置 Mapper。
 * 配置按「整体覆盖」保存，物理删除旧行，避免逻辑删除与唯一键冲突。
 */
@Mapper
public interface ProjectFieldMapper extends BaseMapper<ProjectField> {

    @Delete("DELETE FROM project_field WHERE project_id = #{projectId}")
    int deleteByProjectId(@Param("projectId") Long projectId);
}
