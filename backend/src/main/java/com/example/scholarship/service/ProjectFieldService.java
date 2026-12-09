package com.example.scholarship.service;

import com.example.scholarship.dto.ProjectFieldRequest;
import com.example.scholarship.dto.ProjectFieldVO;
import com.example.scholarship.entity.ProjectField;

import java.util.List;
import java.util.Map;

/**
 * 项目申请表单配置：内置 5 个字段 + 管理员自定义字段
 */
public interface ProjectFieldService {

    List<ProjectField> list(Long projectId);

    /** code -> 字段配置，供提交校验用 */
    Map<String, ProjectField> map(Long projectId);

    List<ProjectFieldVO> toVO(Long projectId);

    /**
     * 整体覆盖保存。
     * 业务强制：建档项目（projectType=1）诉求等级与材料必须必填；要求已建档的项目等级由系统带出（隐藏）。
     */
    void save(Long projectId, List<ProjectFieldRequest> fields, boolean povertyProject, boolean requirePoverty);

    /** 复制配置（复制项目时用） */
    void copy(Long fromProjectId, Long toProjectId);
}
