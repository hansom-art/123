package com.example.scholarship.service;

import com.example.scholarship.dto.ObjectionCreateRequest;
import com.example.scholarship.dto.ObjectionHandleRequest;
import com.example.scholarship.dto.ObjectionVO;

import java.util.List;

/**
 * 申诉业务（阶段 4）
 */
public interface ObjectionService {

    /** 学生提交申诉：本人申请、状态公示中、公示期内、同一申请无待处理申诉 */
    ObjectionVO create(ObjectionCreateRequest request);

    /** 辅导员查询本系申诉（可按状态过滤） */
    List<ObjectionVO> list(Integer status);

    /** 本系辅导员处理申诉：1 维持原判 / 2 改判（3→5 驳回并回退名额） */
    ObjectionVO handle(Long id, ObjectionHandleRequest request);
}
