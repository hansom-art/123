package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.scholarship.common.BizException;
import com.example.scholarship.dto.ProjectFieldRequest;
import com.example.scholarship.dto.ProjectFieldVO;
import com.example.scholarship.entity.ProjectField;
import com.example.scholarship.mapper.ProjectFieldMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProjectFieldServiceImplTest {

    @Mock
    private ProjectFieldMapper projectFieldMapper;

    private ProjectFieldServiceImpl service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, ProjectField.class);
        service = new ProjectFieldServiceImpl(projectFieldMapper, new ObjectMapper());
    }

    @Test
    void listMapAndToVo() {
        ProjectField field = field("c_phone", "联系电话", "text", 2);
        when(projectFieldMapper.selectList(any())).thenReturn(List.of(field));

        assertThat(service.list(1L)).hasSize(1);
        assertThat(service.map(1L)).containsKey("c_phone");
        List<ProjectFieldVO> vos = service.toVO(1L);
        assertThat(vos).hasSize(1);
        assertThat(vos.get(0).getLabel()).isEqualTo("联系电话");
    }

    @Test
    void saveNullUsesDefaultReason() {
        service.save(1L, null, false, false);

        verify(projectFieldMapper).deleteByProjectId(1L);
        ArgumentCaptor<ProjectField> captor = ArgumentCaptor.forClass(ProjectField.class);
        verify(projectFieldMapper).insert(captor.capture());
        assertThat(captor.getValue().getFieldCode()).isEqualTo("reason");
        assertThat(captor.getValue().getMode()).isEqualTo(2);
    }

    @Test
    void savePovertyDefaultAddsDifficultyAndMaterial() {
        service.save(1L, null, true, false);

        verify(projectFieldMapper, times(3)).insert(any(ProjectField.class));
    }

    @Test
    void saveCustomFieldGeneratesCode() {
        ProjectFieldRequest request = new ProjectFieldRequest();
        request.setLabel("家庭人数");
        request.setType("number");
        request.setMode(1);

        service.save(1L, List.of(request), false, false);

        ArgumentCaptor<ProjectField> captor = ArgumentCaptor.forClass(ProjectField.class);
        verify(projectFieldMapper).insert(captor.capture());
        assertThat(captor.getValue().getFieldCode()).startsWith("c_");
        assertThat(captor.getValue().getFieldType()).isEqualTo("number");
    }

    @Test
    void saveRejectsInvalidCustomField() {
        ProjectFieldRequest badType = new ProjectFieldRequest();
        badType.setLabel("字段");
        badType.setType("password");
        assertThatThrownBy(() -> service.save(1L, List.of(badType), false, false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("text / textarea / number / date / select");

        ProjectFieldRequest noLabel = new ProjectFieldRequest();
        noLabel.setCode(null);
        assertThatThrownBy(() -> service.save(1L, List.of(noLabel), false, false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("名称不能为空");

        ProjectFieldRequest longLabel = new ProjectFieldRequest();
        longLabel.setLabel("一二三四五六七八九十一二三四五六七八九十一二三四五六七八九十多");
        longLabel.setType("text");
        assertThatThrownBy(() -> service.save(1L, List.of(longLabel), false, false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不能超过 30 个字符");

        ProjectFieldRequest badCode = new ProjectFieldRequest();
        badCode.setCode("bad-code");
        badCode.setLabel("字段");
        badCode.setType("text");
        assertThatThrownBy(() -> service.save(1L, List.of(badCode), false, false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("字母、数字和下划线");
    }

    @Test
    void saveSelectOptionsStoredAsJsonAndRoundTrip() {
        ProjectFieldRequest request = new ProjectFieldRequest();
        request.setLabel("政治面貌");
        request.setType("select");
        request.setMode(1);
        request.setOptions(List.of("群众", "共青团员", "中共党员"));

        service.save(1L, List.of(request), false, false);

        ArgumentCaptor<ProjectField> captor = ArgumentCaptor.forClass(ProjectField.class);
        verify(projectFieldMapper).insert(captor.capture());
        ProjectField saved = captor.getValue();
        assertThat(saved.getFieldType()).isEqualTo("select");
        assertThat(saved.getOptionsJson()).contains("共青团员");
        assertThat(service.parseOptions(saved.getOptionsJson())).containsExactly("群众", "共青团员", "中共党员");

        when(projectFieldMapper.selectList(any())).thenReturn(List.of(saved));
        List<ProjectFieldVO> vos = service.toVO(1L);
        assertThat(vos.get(0).getOptions()).containsExactly("群众", "共青团员", "中共党员");
    }

    @Test
    void saveSelectRejectsInvalidOptions() {
        ProjectFieldRequest empty = selectRequest(List.of());
        assertThatThrownBy(() -> service.save(1L, List.of(empty), false, false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("至少需要 1 个选项");

        List<String> tooMany = new java.util.ArrayList<>();
        for (int i = 0; i < 21; i++) {
            tooMany.add("选项" + i);
        }
        ProjectFieldRequest many = selectRequest(tooMany);
        assertThatThrownBy(() -> service.save(1L, List.of(many), false, false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("最多 20 个选项");

        ProjectFieldRequest blank = selectRequest(List.of("A", " "));
        assertThatThrownBy(() -> service.save(1L, List.of(blank), false, false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("选项不能为空");

        ProjectFieldRequest duplicate = selectRequest(List.of("A", "A"));
        assertThatThrownBy(() -> service.save(1L, List.of(duplicate), false, false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("选项重复");

        ProjectFieldRequest longOption = selectRequest(List.of("一二三四五六七八九十一二三四五六七八九十一二三四五六七八九十多"));
        assertThatThrownBy(() -> service.save(1L, List.of(longOption), false, false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("选项不能超过 30 个字符");
    }

    private static ProjectFieldRequest selectRequest(List<String> options) {
        ProjectFieldRequest request = new ProjectFieldRequest();
        request.setLabel("下拉");
        request.setType("select");
        request.setMode(1);
        request.setOptions(options);
        return request;
    }

    @Test
    void copyCopiesAllFields() {
        when(projectFieldMapper.selectList(any())).thenReturn(List.of(field("reason", "申请理由", "text", 2)));

        service.copy(1L, 2L);

        ArgumentCaptor<ProjectField> captor = ArgumentCaptor.forClass(ProjectField.class);
        verify(projectFieldMapper).insert(captor.capture());
        assertThat(captor.getValue().getProjectId()).isEqualTo(2L);
        assertThat(captor.getValue().getFieldCode()).isEqualTo("reason");
    }

    private static ProjectField field(String code, String label, String type, int mode) {
        ProjectField field = new ProjectField();
        field.setProjectId(1L);
        field.setFieldCode(code);
        field.setFieldLabel(label);
        field.setFieldType(type);
        field.setMode(mode);
        field.setBuiltin(0);
        field.setSortNo(10);
        return field;
    }
}
