package com.example.scholarship.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.scholarship.entity.Application;
import org.apache.ibatis.annotations.Mapper;

/**
 * 申请 Mapper
 */
@Mapper
public interface ApplicationMapper extends BaseMapper<Application> {
}
