package com.example.scholarship.service;

import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.User;

/**
 * 机器规则预审（CR-2026-002）：只对奖学金项目执行，结果仅提示，不阻断人工审核。
 */
public interface AutoReviewService {

    /**
     * 执行预审并把结果写回 application（不落库，由调用方持久化）。
     */
    AutoReviewResult review(Application application, Project project, User student);

    record AutoReviewResult(int status, String reason) {
    }
}
