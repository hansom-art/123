package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ProjectOptionSaveRequest;
import com.example.scholarship.dto.ProjectOptionVO;
import com.example.scholarship.entity.ProjectOption;
import com.example.scholarship.mapper.ProjectOptionMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProjectOptionServiceImplTest {

    @Mock
    private ProjectOptionMapper projectOptionMapper;

    private ProjectOptionServiceImpl service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, ProjectOption.class);
        service = new ProjectOptionServiceImpl(projectOptionMapper);
        UserContext.set(new UserContext.LoginUser(1L, "admin01", "管理员", Roles.ADMIN));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void listRequiresAdminAndValidatesType() {
        when(projectOptionMapper.selectList(any())).thenReturn(List.of(option(1L, 1, "国家奖学金", null, 10)));

        List<ProjectOptionVO> result = service.list(1);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getLabel()).isEqualTo("国家奖学金");
        assertThat(service.list(null)).hasSize(1);

        assertThatThrownBy(() -> service.list(3))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("选项类型");

        UserContext.set(new UserContext.LoginUser(2L, "2224012101", "学生", Roles.STUDENT));
        assertThatThrownBy(() -> service.list(1))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("无权");
    }

    @Test
    void createCategoryTrimsLabelIgnoresAmountAndAppendsSort() {
        when(projectOptionMapper.selectCount(any())).thenReturn(0L);
        when(projectOptionMapper.selectList(any())).thenReturn(List.of(
                option(1L, 1, "国家奖学金", null, 10),
                option(2L, 1, "校级奖学金", null, 20)));
        when(projectOptionMapper.insert(any())).thenAnswer(inv -> {
            ProjectOption option = inv.getArgument(0);
            option.setId(9L);
            return 1;
        });
        when(projectOptionMapper.selectById(9L)).thenReturn(option(9L, 1, "国家励志奖学金", null, 30));

        ProjectOptionSaveRequest request = new ProjectOptionSaveRequest();
        request.setOptionType(1);
        request.setLabel("  国家励志奖学金  ");
        request.setAmount(new BigDecimal("100"));
        ProjectOptionVO vo = service.create(request);

        ArgumentCaptor<ProjectOption> captor = ArgumentCaptor.forClass(ProjectOption.class);
        verify(projectOptionMapper).insert(captor.capture());
        assertThat(captor.getValue().getLabel()).isEqualTo("国家励志奖学金");
        assertThat(captor.getValue().getAmount()).isNull();
        assertThat(captor.getValue().getSortNo()).isEqualTo(30);
        assertThat(vo.getId()).isEqualTo(9L);
    }

    @Test
    void createAmountRequiresNonNegativeAmount() {
        when(projectOptionMapper.selectCount(any())).thenReturn(0L);
        ProjectOptionSaveRequest missing = new ProjectOptionSaveRequest();
        missing.setOptionType(2);
        missing.setLabel("国家助学金一等");
        assertThatThrownBy(() -> service.create(missing))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("必须填写金额");

        ProjectOptionSaveRequest negative = new ProjectOptionSaveRequest();
        negative.setOptionType(2);
        negative.setLabel("国家助学金一等");
        negative.setAmount(new BigDecimal("-1"));
        assertThatThrownBy(() -> service.create(negative))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不能为负数");
    }

    @Test
    void createRejectsInvalidTypeBlankLabelAndDuplicate() {
        ProjectOptionSaveRequest badType = new ProjectOptionSaveRequest();
        badType.setLabel("国家奖学金");
        badType.setOptionType(3);
        assertThatThrownBy(() -> service.create(badType))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("选项类型");

        ProjectOptionSaveRequest blank = new ProjectOptionSaveRequest();
        blank.setOptionType(1);
        blank.setLabel("   ");
        assertThatThrownBy(() -> service.create(blank))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不能为空");

        when(projectOptionMapper.selectCount(any())).thenReturn(1L);
        ProjectOptionSaveRequest duplicate = new ProjectOptionSaveRequest();
        duplicate.setOptionType(1);
        duplicate.setLabel("国家奖学金");
        assertThatThrownBy(() -> service.create(duplicate))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("已存在");
        verify(projectOptionMapper, never()).insert(any(ProjectOption.class));
    }

    @Test
    void updateKeepsTypeAndValidatesAmount() {
        when(projectOptionMapper.selectById(5L)).thenReturn(option(5L, 2, "国家助学金二等", new BigDecimal("3300"), 40));
        when(projectOptionMapper.selectCount(any())).thenReturn(0L);
        ProjectOption updated = option(5L, 2, "国家助学金二等", new BigDecimal("3500"), 40);
        when(projectOptionMapper.selectById(5L)).thenReturn(
                option(5L, 2, "国家助学金二等", new BigDecimal("3300"), 40),
                updated);

        ProjectOptionSaveRequest request = new ProjectOptionSaveRequest();
        request.setLabel(" 国家助学金二等 ");
        request.setAmount(new BigDecimal("3500"));
        ProjectOptionVO vo = service.update(5L, request);

        ArgumentCaptor<ProjectOption> captor = ArgumentCaptor.forClass(ProjectOption.class);
        verify(projectOptionMapper).updateById(captor.capture());
        assertThat(captor.getValue().getOptionType()).isEqualTo(2);
        assertThat(captor.getValue().getLabel()).isEqualTo("国家助学金二等");
        assertThat(vo.getAmount()).isEqualByComparingTo("3500");

        ProjectOptionSaveRequest noAmount = new ProjectOptionSaveRequest();
        noAmount.setLabel("国家助学金二等");
        assertThatThrownBy(() -> service.update(5L, noAmount))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("必须填写金额");

        assertThatThrownBy(() -> service.update(99L, request))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不存在");
    }

    @Test
    void deleteLogicallyRemovesExistingOption() {
        when(projectOptionMapper.selectById(7L)).thenReturn(option(7L, 1, "校级奖学金", null, 40));

        service.delete(7L);
        verify(projectOptionMapper).deleteById(7L);

        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不存在");
    }

    private static ProjectOption option(Long id, int type, String label, BigDecimal amount, int sortNo) {
        ProjectOption option = new ProjectOption();
        option.setId(id);
        option.setOptionType(type);
        option.setLabel(label);
        option.setAmount(amount);
        option.setSortNo(sortNo);
        return option;
    }
}
