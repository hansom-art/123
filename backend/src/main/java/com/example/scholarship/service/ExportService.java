package com.example.scholarship.service;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 导出业务（阶段 4）：按项目导出 Excel（脱敏）
 */
public interface ExportService {

    /** 导出该项目公示中(3) + 已通过(4) 的申请，按 R8 排名，写回 HTTP 响应 */
    void export(Long projectId, HttpServletResponse response);
}
