package com.example.scholarship.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.scholarship.entity.Project;
import org.apache.ibatis.annotations.Mapper;

/**
 * 评审项目 Mapper
 */
@Mapper
public interface ProjectMapper extends BaseMapper<Project> {
}
