package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ProjectCopyRequest;
import com.example.scholarship.dto.ProjectSaveRequest;
import com.example.scholarship.dto.ProjectVO;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.Quota;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.QuotaMapper;
import com.example.scholarship.service.ProjectFieldService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProjectServiceImplTest {

    @Mock
    private ProjectMapper projectMapper;
    @Mock
    private QuotaMapper quotaMapper;
    @Mock
    private ProjectFieldService projectFieldService;

    private ProjectServiceImpl service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Project.class);
        TableInfoHelper.initTableInfo(assistant, Quota.class);
        service = new ProjectServiceImpl(projectMapper, quotaMapper, projectFieldService);
        UserContext.set(new UserContext.LoginUser(1L, "admin01", "管理员", Roles.ADMIN));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void listReturnsProjectsAndRequiresLogin() {
        when(projectMapper.selectList(any())).thenReturn(List.of(project(1L, 0)));
        when(projectFieldService.toVO(1L)).thenReturn(List.of());

        assertThat(service.list(null, null)).hasSize(1);

        UserContext.clear();
        assertThatThrownBy(() -> service.list(null, null))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("未登录");
    }

    @Test
    void createStartsFromNotStartedAndSavesFields() {
        when(projectMapper.insert(any())).thenAnswer(inv -> {
            Project project = inv.getArgument(0);
            project.setId(1L);
            return 1;
        });
        when(projectMapper.selectById(1L)).thenReturn(project(1L, 0));
        when(projectFieldService.toVO(1L)).thenReturn(List.of());

        ProjectVO result = service.create(request(0));

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getStatus()).isZero();
        verify(projectFieldService).save(any(), any(), any(Boolean.class), any(Boolean.class));
    }

    @Test
    void createDefaultsPublicityDaysAndNeedPublicity() {
        when(projectMapper.insert(any())).thenAnswer(inv -> {
            Project project = inv.getArgument(0);
            project.setId(1L);
            return 1;
        });
        when(projectMapper.selectById(1L)).thenReturn(project(1L, 0));
        when(projectFieldService.toVO(1L)).thenReturn(List.of());

        service.create(request(0));

        ArgumentCaptor<Project> captor = ArgumentCaptor.forClass(Project.class);
        verify(projectMapper).insert(captor.capture());
        assertThat(captor.getValue().getPublicityDays()).isEqualTo(5);
        assertThat(captor.getValue().getNeedPublicity()).isEqualTo(1);
    }

    @Test
    void createAndUpdateValidatePublicityConfig() {
        ProjectSaveRequest badDays = request(0);
        badDays.setPublicityDays(16);
        assertThatThrownBy(() -> service.create(badDays))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("1-15");

        ProjectSaveRequest badZero = request(0);
        badZero.setPublicityDays(0);
        assertThatThrownBy(() -> service.create(badZero))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("1-15");

        ProjectSaveRequest badNeed = request(0);
        badNeed.setNeedPublicity(2);
        assertThatThrownBy(() -> service.create(badNeed))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("0 或 1");

        Project project = project(1L, 0);
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(projectFieldService.toVO(1L)).thenReturn(List.of());
        ProjectSaveRequest update = request(1);
        update.setPublicityDays(3);
        update.setNeedPublicity(0);
        ProjectVO result = service.update(1L, update);
        assertThat(result.getPublicityDays()).isEqualTo(3);
        assertThat(result.getNeedPublicity()).isZero();
    }

    @Test
    void copyKeepsPublicityConfig() {
        Project source = project(1L, 1);
        source.setPublicityDays(4);
        source.setNeedPublicity(0);
        when(projectMapper.selectById(1L)).thenReturn(source);
        when(projectMapper.insert(any())).thenAnswer(inv -> {
            Project project = inv.getArgument(0);
            project.setId(2L);
            return 1;
        });
        when(quotaMapper.selectList(any())).thenReturn(List.of());
        when(projectMapper.selectById(2L)).thenReturn(project(2L, 0));
        when(projectFieldService.toVO(2L)).thenReturn(List.of());

        ProjectCopyRequest request = new ProjectCopyRequest();
        request.setName("复制项目");
        request.setApplyStart(LocalDateTime.now().plusDays(1));
        request.setApplyEnd(LocalDateTime.now().plusDays(10));
        service.copy(1L, request);

        ArgumentCaptor<Project> captor = ArgumentCaptor.forClass(Project.class);
        verify(projectMapper).insert(captor.capture());
        assertThat(captor.getValue().getPublicityDays()).isEqualTo(4);
        assertThat(captor.getValue().getNeedPublicity()).isZero();
    }

    @Test
    void createRejectsInvalidTimeRangeAndFlags() {
        ProjectSaveRequest badTime = request(0);
        badTime.setApplyEnd(badTime.getApplyStart());
        assertThatThrownBy(() -> service.create(badTime))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("开始时间必须早于");

        ProjectSaveRequest badFlag = request(0);
        badFlag.setProjectType(1);
        badFlag.setRequirePoverty(1);
        assertThatThrownBy(() -> service.create(badFlag))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("互斥");
    }

    @Test
    void updateFromNotStartedCanSetApplying() {
        Project project = project(1L, 0);
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(projectFieldService.toVO(1L)).thenReturn(List.of());

        ProjectSaveRequest request = request(1);
        ProjectVO result = service.update(1L, request);

        assertThat(result.getStatus()).isEqualTo(1);
        verify(projectMapper).updateById(project);
        verify(projectFieldService).save(any(), any(), any(Boolean.class), any(Boolean.class));
    }

    @Test
    void updateFromApplyingOnlyAllowsFinish() {
        Project project = project(1L, 1);
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(projectFieldService.toVO(1L)).thenReturn(List.of());

        assertThatThrownBy(() -> service.update(1L, request(0)))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只能结束申请");

        ProjectVO result = service.update(1L, request(4));
        assertThat(result.getStatus()).isEqualTo(4);
    }

    @Test
    void updateRejectsFinishedProject() {
        when(projectMapper.selectById(1L)).thenReturn(project(1L, 2));

        assertThatThrownBy(() -> service.update(1L, request(0)))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不允许修改");
    }

    @Test
    void copyClearsUsedQuotaAndCopiesFields() {
        Project source = project(1L, 1);
        when(projectMapper.selectById(1L)).thenReturn(source);
        when(projectMapper.insert(any())).thenAnswer(inv -> {
            Project project = inv.getArgument(0);
            project.setId(2L);
            return 1;
        });
        Quota quota = new Quota();
        quota.setDepartmentId(1L);
        quota.setQuotaNum(5);
        quota.setUsedNum(2);
        when(quotaMapper.selectList(any())).thenReturn(List.of(quota));
        when(projectMapper.selectById(2L)).thenReturn(project(2L, 0));
        when(projectFieldService.toVO(2L)).thenReturn(List.of());

        ProjectCopyRequest request = new ProjectCopyRequest();
        request.setName("复制项目");
        request.setApplyStart(LocalDateTime.now().plusDays(1));
        request.setApplyEnd(LocalDateTime.now().plusDays(10));
        ProjectVO result = service.copy(1L, request);

        assertThat(result.getId()).isEqualTo(2L);
        verify(quotaMapper).insert(any(Quota.class));
        verify(projectFieldService).copy(1L, 2L);
    }

    @Test
    void createAndCopyKeepAmountLabelTrimmed() {
        when(projectMapper.insert(any())).thenAnswer(inv -> {
            Project project = inv.getArgument(0);
            project.setId(1L);
            return 1;
        });
        Project saved = project(1L, 0);
        saved.setAmountLabel("国家助学金一等");
        when(projectMapper.selectById(1L)).thenReturn(saved);
        when(projectFieldService.toVO(1L)).thenReturn(List.of());

        ProjectSaveRequest request = request(0);
        request.setAmountLabel("  国家助学金一等  ");
        ProjectVO created = service.create(request);
        assertThat(created.getAmountLabel()).isEqualTo("国家助学金一等");

        Project source = project(1L, 1);
        source.setAmountLabel("国家助学金一等");
        when(projectMapper.selectById(1L)).thenReturn(source);
        when(projectMapper.selectById(2L)).thenReturn(project(2L, 0));
        when(projectFieldService.toVO(2L)).thenReturn(List.of());
        ProjectCopyRequest copyRequest = new ProjectCopyRequest();
        copyRequest.setName("复制项目");
        copyRequest.setApplyStart(LocalDateTime.now().plusDays(1));
        copyRequest.setApplyEnd(LocalDateTime.now().plusDays(10));
        service.copy(1L, copyRequest);

        ArgumentCaptor<Project> captor = ArgumentCaptor.forClass(Project.class);
        verify(projectMapper, org.mockito.Mockito.atLeast(2)).insert(captor.capture());
        assertThat(captor.getAllValues().get(captor.getAllValues().size() - 1).getAmountLabel())
                .isEqualTo("国家助学金一等");
    }

    @Test
    void blankAmountLabelIsStoredAsNull() {
        when(projectMapper.insert(any())).thenAnswer(inv -> {
            Project project = inv.getArgument(0);
            project.setId(1L);
            return 1;
        });
        when(projectMapper.selectById(1L)).thenReturn(project(1L, 0));
        when(projectFieldService.toVO(1L)).thenReturn(List.of());

        ProjectSaveRequest request = request(0);
        request.setAmountLabel("   ");
        service.create(request);

        ArgumentCaptor<Project> captor = ArgumentCaptor.forClass(Project.class);
        verify(projectMapper, org.mockito.Mockito.atLeastOnce()).insert(captor.capture());
        assertThat(captor.getAllValues().get(captor.getAllValues().size() - 1).getAmountLabel()).isNull();
    }

    private static Project project(Long id, int status) {
        Project project = new Project();
        project.setId(id);
        project.setName("测试项目");
        project.setCategory("国家奖学金");
        project.setAmount(BigDecimal.TEN);
        project.setTotalQuota(5);
        project.setApplyStart(LocalDateTime.now().minusDays(1));
        project.setApplyEnd(LocalDateTime.now().plusDays(1));
        project.setStatus(status);
        project.setProjectType(0);
        project.setRequirePoverty(0);
        return project;
    }

    private static ProjectSaveRequest request(int status) {
        ProjectSaveRequest request = new ProjectSaveRequest();
        request.setName("测试项目");
        request.setCategory("国家奖学金");
        request.setAmount(BigDecimal.TEN);
        request.setTotalQuota(5);
        request.setApplyStart(LocalDateTime.now().plusDays(1));
        request.setApplyEnd(LocalDateTime.now().plusDays(10));
        request.setProjectType(0);
        request.setRequirePoverty(0);
        request.setStatus(status);
        return request;
    }
}
