package com.example.scholarship.service;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 导出业务（CR-2026-011）：按筛选导出申请、导出公示名单，均仅管理员
 */
public interface ExportService {

    /** 按项目 + 可选状态/班级筛选导出申请 Excel（脱敏），写回 HTTP 响应 */
    void export(Long projectId, Integer status, String className, HttpServletResponse response);

    /** 导出公示批次名单 Excel（脱敏），写回 HTTP 响应 */
    void exportNotice(Long noticeId, HttpServletResponse response);
}
