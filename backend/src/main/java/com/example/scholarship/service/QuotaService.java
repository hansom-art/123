package com.example.scholarship.service;

import com.example.scholarship.dto.QuotaBatchRequest;
import com.example.scholarship.dto.QuotaVO;

import java.util.List;

/**
 * 名额业务
 */
public interface QuotaService {

    /** 按系手工下达名额（管理员）：合计必须等于项目总名额，覆盖写入 */
    List<QuotaVO> batch(QuotaBatchRequest request);

    /** 查询某项目的各系名额（管理员看全部，辅导员只看本系） */
    List<QuotaVO> list(Long projectId);
}
