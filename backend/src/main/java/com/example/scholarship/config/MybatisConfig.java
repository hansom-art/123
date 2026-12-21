package com.example.scholarship.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis Mapper 扫描配置：从启动类拆出，避免 @WebMvcTest 切片测试因 MapperScan 尝试创建 Mapper 而加载失败。
 */
@Configuration
@MapperScan("com.example.scholarship.mapper")
public class MybatisConfig {
}
