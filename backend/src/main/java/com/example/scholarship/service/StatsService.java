package com.example.scholarship.service;

import com.example.scholarship.dto.StatsVO;

/**
 * 统计看板业务（套餐 B）：只读，不写库、不占名额。
 */
public interface StatsService {

    /**
     * 看板数据：管理员全院 / 辅导员本系。
     *
     * @param projectId 评审项目 id；为空表示跨项目汇总
     */
    StatsVO dashboard(Long projectId);
}
