package com.example.scholarship.controller;

import com.example.scholarship.common.Result;
import com.example.scholarship.dto.ObjectionCreateRequest;
import com.example.scholarship.dto.ObjectionHandleRequest;
import com.example.scholarship.dto.ObjectionVO;
import com.example.scholarship.service.ObjectionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 申诉接口（3 个）
 * POST /api/objections             学生提交申诉（仅公示期内、本人公示中的申请）
 * GET  /api/objections             辅导员查询本系申诉（可按 status 过滤）
 * PUT  /api/objections/{id}/handle 辅导员处理本系申诉（1 维持原判 / 2 改判）
 */
@RestController
@RequestMapping("/api/objections")
public class ObjectionController {

    private final ObjectionService objectionService;

    public ObjectionController(ObjectionService objectionService) {
        this.objectionService = objectionService;
    }

    @PostMapping
    public Result<ObjectionVO> create(@Valid @RequestBody ObjectionCreateRequest request) {
        return Result.success(objectionService.create(request));
    }

    @GetMapping
    public Result<List<ObjectionVO>> list(@RequestParam(required = false) Integer status) {
        return Result.success(objectionService.list(status));
    }

    @PutMapping("/{id}/handle")
    public Result<ObjectionVO> handle(@PathVariable Long id,
                                      @Valid @RequestBody ObjectionHandleRequest request) {
        return Result.success(objectionService.handle(id, request));
    }
}
