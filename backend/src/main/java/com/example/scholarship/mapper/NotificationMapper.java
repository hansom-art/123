package com.example.scholarship.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.scholarship.entity.Notification;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NotificationMapper extends BaseMapper<Notification> {

    /** 批量写入站内消息（单条 SQL），用于事务提交后的消息落库 */
    @Insert("<script>"
            + "INSERT INTO notification (user_id, type, title, content, biz_type, biz_id, read_flag) VALUES "
            + "<foreach collection='list' item='n' separator=','>"
            + "(#{n.userId}, #{n.type}, #{n.title}, #{n.content}, #{n.bizType}, #{n.bizId}, #{n.readFlag})"
            + "</foreach>"
            + "</script>")
    int insertBatch(@Param("list") List<Notification> list);
}
