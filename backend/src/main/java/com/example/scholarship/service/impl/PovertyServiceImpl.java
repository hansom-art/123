package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Dicts;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.PovertyCertVO;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.PovertyCert;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.PovertyCertMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.PovertyService;
import com.example.scholarship.util.AcademicYearUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 困难认定业务实现。
 * 结果只在「公示结束」后写入：审核通过不算最终认定。
 */
@Service
public class PovertyServiceImpl implements PovertyService {

    private final PovertyCertMapper povertyCertMapper;
    private final UserMapper userMapper;
    private final OperationLogService operationLogService;

    public PovertyServiceImpl(PovertyCertMapper povertyCertMapper, UserMapper userMapper,
                              OperationLogService operationLogService) {
        this.povertyCertMapper = povertyCertMapper;
        this.userMapper = userMapper;
        this.operationLogService = operationLogService;
    }

    @Override
    public PovertyCertVO mine() {
        Roles.check(UserContext.getRole(), Roles.STUDENT);
        PovertyCert cert = latestCert(UserContext.getUserId());
        if (cert == null) {
            return null;
        }
        User student = userMapper.selectById(cert.getStudentId());
        PovertyCertVO vo = new PovertyCertVO();
        vo.setId(cert.getId());
        vo.setStudentId(cert.getStudentId());
        vo.setRealName(student == null ? "" : student.getRealName());
        vo.setStudentNo(student == null ? "" : student.getStudentNo());
        vo.setClassName(student == null ? "" : student.getClassName());
        vo.setAcademicYear(cert.getAcademicYear());
        vo.setLevel(cert.getLevel());
        vo.setLevelText(Dicts.difficulty(cert.getLevel()));
        vo.setCertifiedAt(cert.getCertifiedAt());
        return vo;
    }

    @Override
    public PovertyCert latestCert(Long studentId) {
        if (studentId == null) {
            return null;
        }
        return povertyCertMapper.selectOne(Wrappers.<PovertyCert>lambdaQuery()
                .eq(PovertyCert::getStudentId, studentId)
                .orderByDesc(PovertyCert::getAcademicYear)
                .orderByDesc(PovertyCert::getId)
                .last("LIMIT 1"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void certify(Application application, Project project) {
        if (application == null || project == null) {
            return;
        }
        // 最终认定等级以老师审核时录入的 finalLevel 为准；兼容老数据回退到诉求等级
        Integer level = application.getFinalLevel() != null
                ? application.getFinalLevel() : application.getDifficultyLevel();
        if (level == null || level < 1 || level > 3) {
            // 没有有效的最终等级时不生成结果，避免写入无效认定
            return;
        }
        String academicYear = AcademicYearUtil.of(project.getApplyStart());
        if (academicYear.isEmpty()) {
            return;
        }

        PovertyCert exists = povertyCertMapper.selectOne(Wrappers.<PovertyCert>lambdaQuery()
                .eq(PovertyCert::getStudentId, application.getStudentId())
                .eq(PovertyCert::getAcademicYear, academicYear));
        if (exists == null) {
            PovertyCert cert = new PovertyCert();
            cert.setStudentId(application.getStudentId());
            cert.setAcademicYear(academicYear);
            cert.setLevel(level);
            cert.setSourceApplicationId(application.getId());
            cert.setCertifiedAt(LocalDateTime.now());
            povertyCertMapper.insert(cert);
        } else {
            exists.setLevel(level);
            exists.setSourceApplicationId(application.getId());
            exists.setCertifiedAt(LocalDateTime.now());
            povertyCertMapper.updateById(exists);
        }

        operationLogService.record("建档认定", "APPLICATION", application.getId(), null, null,
                "学年 " + academicYear + "，等级 " + Dicts.difficulty(level));
    }
}
