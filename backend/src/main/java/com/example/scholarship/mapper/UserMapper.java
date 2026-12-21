package com.example.scholarship.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.scholarship.entity.User;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 Mapper，继承 MyBatis-Plus 的 BaseMapper 即可获得基础 CRUD。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    /** 仅用于“无任何业务数据”的错误账号物理删除，业务删除走 status=1 */
    @Delete("DELETE FROM user WHERE id = #{id}")
    int deletePhysical(Long id);
}
