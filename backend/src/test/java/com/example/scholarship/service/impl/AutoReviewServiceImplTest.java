package com.example.scholarship.service.impl;

import com.example.scholarship.entity.Application;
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
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutoReviewServiceImplTest {

    @Mock
    private ProjectFieldService projectFieldService;
    @Mock
    private PovertyService povertyService;
    @Mock
    private OrgService orgService;
    @Mock
    private ApplicationMapper applicationMapper;
    @Mock
    private QuotaMapper quotaMapper;

    private AutoReviewServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AutoReviewServiceImpl(projectFieldService, povertyService, orgService,
                applicationMapper, quotaMapper, new ObjectMapper());
    }

    @Test
    void scholarshipPassesWhenRulesSatisfied() {
        when(projectFieldService.map(1L)).thenReturn(config(field("reason", "申请理由", 2)));
        when(orgService.departmentOfStudent(10L)).thenReturn(1L);
        when(quotaMapper.selectOne(any())).thenReturn(quota(5, 1));

        Application app = application("理由");
        AutoReviewService.AutoReviewResult result = service.review(app, project(0, 0), student());

        assertThat(result.status()).isEqualTo(1);
        assertThat(result.reason()).isNull();
        assertThat(app.getAutoReviewStatus()).isEqualTo(1);
    }

    @Test
    void scholarshipWarnsWhenQuotaUsedUp() {
        when(projectFieldService.map(1L)).thenReturn(config(field("reason", "申请理由", 2)));
        when(orgService.departmentOfStudent(10L)).thenReturn(1L);
        when(quotaMapper.selectOne(any())).thenReturn(quota(2, 2));

        AutoReviewService.AutoReviewResult result = service.review(application("理由"), project(0, 0), student());

        assertThat(result.status()).isEqualTo(2);
        assertThat(result.reason()).contains("名额已用完");
    }

    @Test
    void scholarshipFailsWhenMaterialExtensionInvalid() {
        when(projectFieldService.map(1L)).thenReturn(config(
                field("reason", "申请理由", 2),
                field("material", "证明材料", 1)));
        when(orgService.departmentOfStudent(10L)).thenReturn(1L);
        when(quotaMapper.selectOne(any())).thenReturn(quota(5, 1));
        Application app = application("理由");
        app.setMaterialPath("202612/fake.exe");

        AutoReviewService.AutoReviewResult result = service.review(app, project(0, 0), student());

        assertThat(result.status()).isEqualTo(3);
        assertThat(result.reason()).contains("扩展名");
    }

    @Test
    void scholarshipFailsWhenRequiredCustomFieldMissing() {
        when(projectFieldService.map(1L)).thenReturn(config(
                field("reason", "申请理由", 2),
                field("c_phone", "联系电话", 2)));
        when(orgService.departmentOfStudent(10L)).thenReturn(1L);
        when(quotaMapper.selectOne(any())).thenReturn(quota(5, 1));

        AutoReviewService.AutoReviewResult result = service.review(application("理由"), project(0, 0), student());

        assertThat(result.status()).isEqualTo(3);
        assertThat(result.reason()).contains("联系电话");
    }

    @Test
    void povertyProjectFailsWhenNoCert() {
        when(projectFieldService.map(1L)).thenReturn(config(field("reason", "申请理由", 2)));
        when(orgService.departmentOfStudent(10L)).thenReturn(1L);
        when(quotaMapper.selectOne(any())).thenReturn(quota(5, 1));
        when(povertyService.latestCert(10L)).thenReturn(null);

        AutoReviewService.AutoReviewResult result = service.review(application("理由"), project(0, 1), student());

        assertThat(result.status()).isEqualTo(3);
        assertThat(result.reason()).contains("建档认定");
    }

    @Test
    void scholarshipFailsWhenDuplicateActiveApplication() {
        when(projectFieldService.map(1L)).thenReturn(config(field("reason", "申请理由", 2)));
        when(applicationMapper.selectCount(any())).thenReturn(1L);

        AutoReviewService.AutoReviewResult result = service.review(application("理由"), project(0, 0), student());

        assertThat(result.status()).isEqualTo(3);
        assertThat(result.reason()).contains("有效申请");
    }

    @Test
    void povertyProjectIsNotReviewed() {
        Application app = application("理由");
        AutoReviewService.AutoReviewResult result = service.review(app, project(1, 0), student());

        assertThat(result.status()).isZero();
        assertThat(app.getAutoReviewStatus()).isZero();
    }

    private static Project project(int projectType, int requirePoverty) {
        Project project = new Project();
        project.setId(1L);
        project.setProjectType(projectType);
        project.setRequirePoverty(requirePoverty);
        return project;
    }

    private static User student() {
        User user = new User();
        user.setId(10L);
        user.setRealName("测试学生");
        return user;
    }

    private static Application application(String reason) {
        Application app = new Application();
        app.setStudentId(10L);
        app.setProjectId(1L);
        app.setReason(reason);
        return app;
    }

    private static Quota quota(int quotaNum, int usedNum) {
        Quota quota = new Quota();
        quota.setQuotaNum(quotaNum);
        quota.setUsedNum(usedNum);
        return quota;
    }

    private static ProjectField field(String code, String label, int mode) {
        ProjectField field = new ProjectField();
        field.setFieldCode(code);
        field.setFieldLabel(label);
        field.setMode(mode);
        return field;
    }

    private static Map<String, ProjectField> config(ProjectField... fields) {
        Map<String, ProjectField> map = new LinkedHashMap<>();
        for (ProjectField field : fields) {
            map.put(field.getFieldCode(), field);
        }
        return map;
    }
}
