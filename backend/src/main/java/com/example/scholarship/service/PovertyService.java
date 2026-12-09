package com.example.scholarship.service;

import com.example.scholarship.dto.PovertyCertVO;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.PovertyCert;
import com.example.scholarship.entity.Project;

/**
 * 困难认定业务（阶段 5）：建档申请复用 application，本服务只管认定结果的读写
 */
public interface PovertyService {

    /** 学生本人最近一条认定结果；没有返回 null */
    PovertyCertVO mine();

    /** 取学生最近一条认定结果（内部用，供励志奖学金资格校验），没有返回 null */
    PovertyCert latestCert(Long studentId);

    /** 公示结束且申请状态 3→4 后写入认定结果（同一学生同一学年覆盖） */
    void certify(Application application, Project project);
}
