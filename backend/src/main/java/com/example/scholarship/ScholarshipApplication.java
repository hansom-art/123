package com.example.scholarship;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 奖助学金评审流程管理系统 - 启动类
 * @EnableScheduling：公示到期自动结束（每天 01:00）
 */
@SpringBootApplication
@EnableScheduling
@MapperScan("com.example.scholarship.mapper")
public class ScholarshipApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScholarshipApplication.class, args);
    }
}
