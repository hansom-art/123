package com.example.scholarship.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.scholarship.entity.Holiday;
import org.apache.ibatis.annotations.Mapper;

/**
 * 节假日 Mapper（阶段 2 暂不使用，仅建表配套）
 */
@Mapper
public interface HolidayMapper extends BaseMapper<Holiday> {
}
