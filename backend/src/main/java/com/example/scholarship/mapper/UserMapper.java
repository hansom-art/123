package com.example.scholarship.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.scholarship.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 Mapper，继承 MyBatis-Plus 的 BaseMapper 即可获得基础 CRUD。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
