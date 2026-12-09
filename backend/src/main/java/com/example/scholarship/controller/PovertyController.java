package com.example.scholarship.controller;

import com.example.scholarship.common.Result;
import com.example.scholarship.dto.PovertyCertVO;
import com.example.scholarship.service.PovertyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 困难认定接口（1 个）
 * GET /api/poverty/mine  学生查本人最近一条认定结果（没有返回 data=null）
 */
@RestController
@RequestMapping("/api/poverty")
public class PovertyController {

    private final PovertyService povertyService;

    public PovertyController(PovertyService povertyService) {
        this.povertyService = povertyService;
    }

    @GetMapping("/mine")
    public Result<PovertyCertVO> mine() {
        return Result.success(povertyService.mine());
    }
}
