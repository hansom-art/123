package com.example.scholarship.service.impl;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.QuotaBatchRequest;
import com.example.scholarship.dto.QuotaVO;
import com.example.scholarship.entity.Department;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.Quota;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.DepartmentMapper;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.QuotaMapper;
import com.example.scholarship.mapper.UserMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuotaServiceImplTest {

    @Mock
    private QuotaMapper quotaMapper;
    @Mock
    private ProjectMapper projectMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private DepartmentMapper departmentMapper;

    private QuotaServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new QuotaServiceImpl(quotaMapper, projectMapper, userMapper, departmentMapper);
        UserContext.set(new UserContext.LoginUser(1L, "admin01", "管理员", Roles.ADMIN));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void batchRejectsWhenSumNotEqualToTotal() {
        when(projectMapper.selectById(1L)).thenReturn(project(5, 1));
        when(departmentMapper.selectById(anyLong())).thenAnswer(inv -> department(inv.getArgument(0)));

        QuotaBatchRequest request = request(item(1L, 4), item(2L, 0));

        assertThatThrownBy(() -> service.batch(request))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("合计必须等于项目总名额 5");
    }

    @Test
    void batchRejectsWhenBelowUsed() {
        when(projectMapper.selectById(1L)).thenReturn(project(5, 1));
        when(departmentMapper.selectById(anyLong())).thenAnswer(inv -> department(inv.getArgument(0)));
        Quota existing = new Quota();
        existing.setProjectId(1L);
        existing.setDepartmentId(1L);
        existing.setQuotaNum(5);
        existing.setUsedNum(2);
        when(quotaMapper.selectOne(any())).thenReturn(existing);

        QuotaBatchRequest request = request(item(1L, 1), item(2L, 4));

        assertThatThrownBy(() -> service.batch(request))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("已使用 2 个名额");
        verify(quotaMapper, never()).updateById(any());
    }

    @Test
    void batchSavesManualValuesAndInsertsNewDepartment() {
        when(projectMapper.selectById(1L)).thenReturn(project(5, 1));
        when(departmentMapper.selectById(anyLong())).thenAnswer(inv -> department(inv.getArgument(0)));
        Quota existing = new Quota();
        existing.setProjectId(1L);
        existing.setDepartmentId(2L);
        existing.setQuotaNum(0);
        existing.setUsedNum(0);
        when(quotaMapper.selectOne(any())).thenReturn(null, existing);
        when(quotaMapper.selectList(any())).thenReturn(List.of());

        List<QuotaVO> result = service.batch(request(item(1L, 3), item(2L, 2)));

        assertThat(result).isEmpty();
        verify(quotaMapper).insert(any(Quota.class));
        verify(quotaMapper).updateById(existing);
        assertThat(existing.getQuotaNum()).isEqualTo(2);
    }

    @Test
    void batchRejectsNonAdmin() {
        UserContext.set(new UserContext.LoginUser(2L, "student", "学生", Roles.STUDENT));

        assertThatThrownBy(() -> service.batch(request(item(1L, 5))))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("无权");
    }

    @Test
    void batchRejectsFinishedProject() {
        when(projectMapper.selectById(1L)).thenReturn(project(5, 2));

        assertThatThrownBy(() -> service.batch(request(item(1L, 5))))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不能再下达名额");
    }

    @Test
    void batchRejectsDuplicateNegativeAndUnknownDepartment() {
        when(projectMapper.selectById(1L)).thenReturn(project(5, 1));
        when(departmentMapper.selectById(anyLong())).thenAnswer(inv -> {
            Long id = inv.getArgument(0);
            return id == 99L ? null : department(id);
        });

        assertThatThrownBy(() -> service.batch(request(item(1L, 5), item(1L, 0))))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("重复");
        assertThatThrownBy(() -> service.batch(request(item(1L, -1))))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不能为负数");
        assertThatThrownBy(() -> service.batch(request(item(99L, 5))))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("系不存在");
    }

    @Test
    void listForCounselorFiltersDepartment() {
        UserContext.set(new UserContext.LoginUser(5L, "teacher01", "辅导员", Roles.COUNSELOR));
        User me = new User();
        me.setId(5L);
        me.setDepartmentId(2L);
        when(userMapper.selectById(5L)).thenReturn(me);
        when(quotaMapper.selectList(any())).thenReturn(List.of());

        assertThat(service.list(1L)).isEmpty();
    }

    @Test
    void listRejectsMissingProjectId() {
        assertThatThrownBy(() -> service.list(null))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("projectId 不能为空");
    }

    private static Project project(int total, int status) {
        Project project = new Project();
        project.setId(1L);
        project.setName("测试项目");
        project.setTotalQuota(total);
        project.setStatus(status);
        project.setProjectType(0);
        return project;
    }

    private static Department department(Long id) {
        Department department = new Department();
        department.setId(id);
        department.setName("系" + id);
        return department;
    }

    private static QuotaBatchRequest.Item item(Long departmentId, int quotaNum) {
        QuotaBatchRequest.Item item = new QuotaBatchRequest.Item();
        item.setDepartmentId(departmentId);
        item.setQuotaNum(quotaNum);
        return item;
    }

    private static QuotaBatchRequest request(QuotaBatchRequest.Item... items) {
        QuotaBatchRequest request = new QuotaBatchRequest();
        request.setProjectId(1L);
        request.setItems(List.of(items));
        return request;
    }
}
