package com.example.scholarship.service;

import com.example.scholarship.dto.ProjectCopyRequest;
import com.example.scholarship.dto.ProjectSaveRequest;
import com.example.scholarship.dto.ProjectVO;

import java.util.List;

/**
 * 评审项目业务
 */
public interface ProjectService {

    /** 项目列表，可按 category / status 过滤（登录即可查看） */
    List<ProjectVO> list(String category, Integer status);

    /** 新建项目（管理员），初始状态固定为 0 未开始 */
    ProjectVO create(ProjectSaveRequest request);

    /** 修改项目（管理员，仅未开始可改字段；申请中只能结束申请） */
    ProjectVO update(Long id, ProjectSaveRequest request);

    /** 复制项目（管理员）：沿用类别/金额/名额/流程开关与各班人数，新项目状态 0、已用名额清零 */
    ProjectVO copy(Long sourceId, ProjectCopyRequest request);
}
