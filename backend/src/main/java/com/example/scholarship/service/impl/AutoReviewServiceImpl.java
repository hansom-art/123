package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.PovertyCert;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.ProjectField;
import com.example.scholarship.entity.Quota;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ApplicationMapper;
import com.example.scholarship.mapper.QuotaMapper;
import com.example.scholarship.service.AutoReviewService;
import com.example.scholarship.service.OrgService;
import com.example.scholarship.service.PovertyService;
import com.example.scholarship.service.ProjectFieldService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 机器规则预审实现：表单完整性、材料、资格、重复、名额。
 * 输出 1 通过 / 2 预警 / 3 不通过；预警与不通过都不阻断人工审核。
 */
@Service
public class AutoReviewServiceImpl implements AutoReviewService {

    private static final Set<String> MATERIAL_EXT = Set.of(
            "pdf", "doc", "docx", "jpg", "jpeg", "png");

    private final ProjectFieldService projectFieldService;
    private final PovertyService povertyService;
    private final OrgService orgService;
    private final ApplicationMapper applicationMapper;
    private final QuotaMapper quotaMapper;
    private final ObjectMapper objectMapper;

    public AutoReviewServiceImpl(ProjectFieldService projectFieldService,
                                 PovertyService povertyService,
                                 OrgService orgService,
                                 ApplicationMapper applicationMapper,
                                 QuotaMapper quotaMapper,
                                 ObjectMapper objectMapper) {
        this.projectFieldService = projectFieldService;
        this.povertyService = povertyService;
        this.orgService = orgService;
        this.applicationMapper = applicationMapper;
        this.quotaMapper = quotaMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public AutoReviewResult review(Application application, Project project, User student) {
        if (project == null || project.getProjectType() == null || project.getProjectType() != 0) {
            // 建档项目不做机器预审
            application.setAutoReviewStatus(0);
            application.setAutoReviewReason(null);
            application.setAutoReviewedAt(null);
            return new AutoReviewResult(0, null);
        }

        Map<String, ProjectField> config = projectFieldService.map(project.getId());
        List<String> fails = new ArrayList<>();
        List<String> warns = new ArrayList<>();

        checkBuiltinFields(application, config, fails);
        checkMaterial(application, config, fails);
        checkCustomFields(application, config, fails);
        checkPovertyQualification(application, project, student, fails);
        checkDuplicate(application, fails);
        checkQuota(application, project, student, warns);

        int status;
        if (!fails.isEmpty()) {
            status = 3;
        } else if (!warns.isEmpty()) {
            status = 2;
        } else {
            status = 1;
        }
        String reason = buildReason(fails, warns);
        application.setAutoReviewStatus(status);
        application.setAutoReviewReason(reason);
        application.setAutoReviewedAt(LocalDateTime.now());
        return new AutoReviewResult(status, reason);
    }

    private void checkBuiltinFields(Application app, Map<String, ProjectField> config, List<String> fails) {
        if (modeOf(config, "reason", 2) == 2 && !StringUtils.hasText(app.getReason())) {
            fails.add("申请理由为空");
        }
        if (modeOf(config, "gpa", 0) == 2 && app.getGpa() == null) {
            fails.add("绩点为空");
        }
        if (modeOf(config, "rank", 0) == 2 && app.getRankNo() == null) {
            fails.add("班级排名为空");
        }
        int difficultyMode = modeOf(config, "difficulty", 0);
        if (difficultyMode == 2 && (app.getDifficultyLevel() == null
                || app.getDifficultyLevel() < 1 || app.getDifficultyLevel() > 3)) {
            fails.add("困难等级未选择");
        }
    }

    private void checkMaterial(Application app, Map<String, ProjectField> config, List<String> fails) {
        int mode = modeOf(config, "material", 0);
        List<String> paths = materialPaths(app.getMaterialPath());
        if (mode == 2 && paths.isEmpty()) {
            fails.add("证明材料未上传");
        }
        if (mode == 0 && !paths.isEmpty()) {
            fails.add("该项目不需要上传材料");
        }
        if (paths.size() > 3) {
            fails.add("证明材料超过 3 个");
        }
        for (String path : paths) {
            String ext = extension(path);
            if (!MATERIAL_EXT.contains(ext)) {
                fails.add("材料扩展名不支持：" + (ext.isEmpty() ? "无扩展名" : ext));
            }
        }
    }

    private void checkCustomFields(Application app, Map<String, ProjectField> config, List<String> fails) {
        if (!StringUtils.hasText(app.getExtraJson())) {
            for (ProjectField field : config.values()) {
                if (isRequiredCustom(field)) {
                    fails.add("必填字段「" + field.getFieldLabel() + "」为空");
                }
            }
            return;
        }
        Map<String, String> values;
        try {
            values = objectMapper.readValue(app.getExtraJson(),
                    new TypeReference<Map<String, String>>() { });
        } catch (Exception e) {
            fails.add("自定义字段格式错误");
            return;
        }
        for (ProjectField field : config.values()) {
            if (isRequiredCustom(field)
                    && !StringUtils.hasText(values.get(field.getFieldCode()))) {
                fails.add("必填字段「" + field.getFieldLabel() + "」为空");
            }
        }
    }

    private boolean isRequiredCustom(ProjectField field) {
        return field.getFieldCode() != null
                && field.getFieldCode().startsWith("c_")
                && field.getMode() != null
                && field.getMode() == 2;
    }

    private void checkPovertyQualification(Application app, Project project, User student,
                                           List<String> fails) {
        if (project.getRequirePoverty() == null || project.getRequirePoverty() != 1) {
            return;
        }
        PovertyCert cert = povertyService.latestCert(student.getId());
        if (cert == null || cert.getLevel() == null) {
            fails.add("该项目要求已通过建档认定");
        }
    }

    private void checkDuplicate(Application app, List<String> fails) {
        if (app.getStudentId() == null || app.getProjectId() == null) {
            return;
        }
        Long count = applicationMapper.selectCount(Wrappers.<Application>lambdaQuery()
                .eq(Application::getStudentId, app.getStudentId())
                .eq(Application::getProjectId, app.getProjectId())
                .eq(Application::getActiveFlag, 1)
                .ne(app.getId() != null, Application::getId, app.getId()));
        if (count != null && count > 0) {
            fails.add("同一项目已有有效申请");
        }
    }

    private void checkQuota(Application app, Project project, User student, List<String> warns) {
        if (project.getProjectType() == null || project.getProjectType() != 0) {
            return;
        }
        Long deptId = orgService.departmentOfStudent(student.getId());
        if (deptId == null) {
            warns.add("学生班级未挂系，无法核对名额");
            return;
        }
        Quota quota = quotaMapper.selectOne(Wrappers.<Quota>lambdaQuery()
                .eq(Quota::getProjectId, project.getId())
                .eq(Quota::getDepartmentId, deptId));
        if (quota == null) {
            warns.add("本系尚未下达名额");
            return;
        }
        int quotaNum = quota.getQuotaNum() == null ? 0 : quota.getQuotaNum();
        int used = quota.getUsedNum() == null ? 0 : quota.getUsedNum();
        if (quotaNum <= 0) {
            warns.add("本系名额为 0");
        } else if (used >= quotaNum) {
            warns.add("本系名额已用完");
        }
    }

    private String buildReason(List<String> fails, List<String> warns) {
        List<String> parts = new ArrayList<>();
        fails.forEach(item -> parts.add("不通过：" + item));
        warns.forEach(item -> parts.add("预警：" + item));
        if (parts.isEmpty()) {
            return null;
        }
        String reason = String.join("；", parts);
        return reason.length() <= 500 ? reason : reason.substring(0, 500);
    }

    private int modeOf(Map<String, ProjectField> config, String code, int defaultMode) {
        ProjectField field = config.get(code);
        return field == null || field.getMode() == null ? defaultMode : field.getMode();
    }

    private List<String> materialPaths(String materialPath) {
        if (!StringUtils.hasText(materialPath)) {
            return List.of();
        }
        List<String> list = new ArrayList<>();
        for (String item : materialPath.split(",")) {
            if (StringUtils.hasText(item)) {
                list.add(item.trim());
            }
        }
        return list;
    }

    private String extension(String path) {
        int dot = path.lastIndexOf('.');
        return dot < 0 || dot == path.length() - 1 ? "" : path.substring(dot + 1).toLowerCase();
    }
}
