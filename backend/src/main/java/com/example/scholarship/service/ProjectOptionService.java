package com.example.scholarship.service;

import com.example.scholarship.dto.ProjectOptionSaveRequest;
import com.example.scholarship.dto.ProjectOptionVO;

import java.util.List;

/**
 * 项目选项（项目类别、金额档位）配置服务（CR-2026-016）。
 */
public interface ProjectOptionService {

    List<ProjectOptionVO> list(Integer optionType);

    ProjectOptionVO create(ProjectOptionSaveRequest request);

    ProjectOptionVO update(Long id, ProjectOptionSaveRequest request);

    void delete(Long id);
}
