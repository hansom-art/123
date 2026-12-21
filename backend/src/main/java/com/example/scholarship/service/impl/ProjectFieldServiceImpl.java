package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.dto.ProjectFieldRequest;
import com.example.scholarship.dto.ProjectFieldVO;
import com.example.scholarship.entity.ProjectField;
import com.example.scholarship.mapper.ProjectFieldMapper;
import com.example.scholarship.service.ProjectFieldService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 项目申请表单配置实现。
 * 内置字段：reason / gpa / rank / difficulty / material；自定义字段 code 由服务端生成 c_ 前缀。
 * mode：0 隐藏 / 1 选填 / 2 必填。
 */
@Service
public class ProjectFieldServiceImpl implements ProjectFieldService {

    /** 内置字段：code -> 默认名称 + 类型 */
    private static final Map<String, String[]> BUILTIN = new LinkedHashMap<>();

    static {
        BUILTIN.put("reason", new String[]{"申请理由", "text"});
        BUILTIN.put("gpa", new String[]{"绩点", "number"});
        BUILTIN.put("rank", new String[]{"班级排名", "number"});
        BUILTIN.put("difficulty", new String[]{"困难等级", "text"});
        BUILTIN.put("material", new String[]{"证明材料", "file"});
    }

    private static final Set<String> CUSTOM_TYPES = Set.of("text", "textarea", "number", "date", "select");
    private static final int MAX_OPTIONS = 20;
    private static final int MAX_OPTION_LENGTH = 30;

    private final ProjectFieldMapper projectFieldMapper;
    private final ObjectMapper objectMapper;

    public ProjectFieldServiceImpl(ProjectFieldMapper projectFieldMapper, ObjectMapper objectMapper) {
        this.projectFieldMapper = projectFieldMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<ProjectField> list(Long projectId) {
        if (projectId == null) {
            return List.of();
        }
        return projectFieldMapper.selectList(Wrappers.<ProjectField>lambdaQuery()
                .eq(ProjectField::getProjectId, projectId)
                .orderByAsc(ProjectField::getSortNo)
                .orderByAsc(ProjectField::getId));
    }

    @Override
    public Map<String, ProjectField> map(Long projectId) {
        Map<String, ProjectField> result = new LinkedHashMap<>();
        for (ProjectField field : list(projectId)) {
            result.put(field.getFieldCode(), field);
        }
        return result;
    }

    @Override
    public List<ProjectFieldVO> toVO(Long projectId) {
        return list(projectId).stream().map(field -> {
            ProjectFieldVO vo = new ProjectFieldVO();
            vo.setCode(field.getFieldCode());
            vo.setLabel(field.getFieldLabel());
            vo.setType(field.getFieldType());
            vo.setMode(field.getMode());
            vo.setBuiltin(field.getBuiltin());
            vo.setSortNo(field.getSortNo());
            vo.setOptions(parseOptions(field.getOptionsJson()));
            return vo;
        }).toList();
    }

    /** 解析 options_json；为空或非法时返回空列表，兼容历史数据 */
    public List<String> parseOptions(String optionsJson) {
        if (!StringUtils.hasText(optionsJson)) {
            return List.of();
        }
        try {
            List<String> list = objectMapper.readValue(optionsJson, new TypeReference<List<String>>() {
            });
            return list == null ? List.of() : list;
        } catch (Exception e) {
            return List.of();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(Long projectId, List<ProjectFieldRequest> fields, boolean povertyProject,
                     boolean requirePoverty) {
        List<ProjectFieldRequest> requests = fields == null || fields.isEmpty()
                ? defaultFields(povertyProject) : fields;
        if (requests.size() > 12) {
            throw new BizException("表单字段最多 12 个");
        }

        Set<String> seen = new HashSet<>();
        List<ProjectField> toSave = new ArrayList<>();
        int sort = 10;
        for (ProjectFieldRequest request : requests) {
            String code = request.getCode() == null ? "" : request.getCode().trim();
            boolean builtin = BUILTIN.containsKey(code);
            if (builtin && !seen.add(code)) {
                throw new BizException("内置字段「" + BUILTIN.get(code)[0] + "」重复配置");
            }

            String label;
            String type;
            String optionsJson = null;
            if (builtin) {
                label = BUILTIN.get(code)[0];
                type = BUILTIN.get(code)[1];
            } else {
                label = request.getLabel() == null ? "" : request.getLabel().trim();
                if (!StringUtils.hasText(label)) {
                    throw new BizException("自定义字段名称不能为空");
                }
                if (label.length() > 30) {
                    throw new BizException("字段名称不能超过 30 个字符");
                }
                type = request.getType() == null ? "text" : request.getType().trim();
                if (!CUSTOM_TYPES.contains(type)) {
                    throw new BizException("自定义字段类型只能是 text / textarea / number / date / select");
                }
                if ("select".equals(type)) {
                    optionsJson = validateAndSerializeOptions(label, request.getOptions());
                }
                if (StringUtils.hasText(code)) {
                    // 编辑已有自定义字段：保留原编码，避免已有申请值失联
                    if (!code.matches("[A-Za-z0-9_]+")) {
                        throw new BizException("字段编码只能包含字母、数字和下划线");
                    }
                    if (!code.startsWith("c_")) {
                        throw new BizException("自定义字段编码不合法");
                    }
                    if (!seen.add(code)) {
                        throw new BizException("字段「" + label + "」重复");
                    }
                } else {
                    code = "c_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
                    seen.add(code);
                }
            }

            int mode = request.getMode() == null ? 1 : request.getMode();
            if (mode < 0 || mode > 2) {
                throw new BizException("字段「" + label + "」的填写方式只能是 隐藏/选填/必填");
            }

            // 业务强制：建档要等级 + 材料；要求已建档的项目等级由系统带出，不能让学生填
            if ("difficulty".equals(code)) {
                mode = requirePoverty ? 0 : (povertyProject ? 2 : mode);
            }
            if ("material".equals(code) && povertyProject) {
                mode = 2;
            }

            ProjectField field = new ProjectField();
            field.setProjectId(projectId);
            field.setFieldCode(code);
            field.setFieldLabel(label);
            field.setFieldType(type);
            field.setMode(mode);
            field.setBuiltin(builtin ? 1 : 0);
            field.setOptionsJson(optionsJson);
            field.setSortNo(sort);
            sort += 10;
            toSave.add(field);
        }

        projectFieldMapper.deleteByProjectId(projectId);
        for (ProjectField field : toSave) {
            projectFieldMapper.insert(field);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void copy(Long fromProjectId, Long toProjectId) {
        List<ProjectField> source = list(fromProjectId);
        if (source.isEmpty()) {
            return;
        }
        for (ProjectField field : source) {
            ProjectField copy = new ProjectField();
            copy.setProjectId(toProjectId);
            copy.setFieldCode(field.getFieldCode());
            copy.setFieldLabel(field.getFieldLabel());
            copy.setFieldType(field.getFieldType());
            copy.setMode(field.getMode());
            copy.setBuiltin(field.getBuiltin());
            copy.setOptionsJson(field.getOptionsJson());
            copy.setSortNo(field.getSortNo());
            projectFieldMapper.insert(copy);
        }
    }

    /** 校验 select 选项：1–20 个、非空、不重复、每个 ≤30 字；返回 JSON 数组 */
    private String validateAndSerializeOptions(String label, List<String> input) {
        if (input == null || input.isEmpty()) {
            throw new BizException("下拉字段「" + label + "」至少需要 1 个选项");
        }
        if (input.size() > MAX_OPTIONS) {
            throw new BizException("下拉字段「" + label + "」最多 20 个选项");
        }
        List<String> options = new ArrayList<>();
        Set<String> seenOptions = new HashSet<>();
        for (String raw : input) {
            String option = raw == null ? "" : raw.trim();
            if (!StringUtils.hasText(option)) {
                throw new BizException("下拉字段「" + label + "」的选项不能为空");
            }
            if (option.length() > MAX_OPTION_LENGTH) {
                throw new BizException("下拉字段「" + label + "」的选项不能超过 30 个字符");
            }
            if (!seenOptions.add(option)) {
                throw new BizException("下拉字段「" + label + "」的选项重复：" + option);
            }
            options.add(option);
        }
        try {
            return objectMapper.writeValueAsString(options);
        } catch (Exception e) {
            throw new BizException("下拉选项保存失败，请重试");
        }
    }

    /** 没配置时的默认：理由必填；建档再加强制等级与材料 */
    private List<ProjectFieldRequest> defaultFields(boolean povertyProject) {
        List<ProjectFieldRequest> list = new ArrayList<>();
        ProjectFieldRequest reason = new ProjectFieldRequest();
        reason.setCode("reason");
        reason.setMode(2);
        list.add(reason);
        if (povertyProject) {
            ProjectFieldRequest difficulty = new ProjectFieldRequest();
            difficulty.setCode("difficulty");
            difficulty.setMode(2);
            list.add(difficulty);
            ProjectFieldRequest material = new ProjectFieldRequest();
            material.setCode("material");
            material.setMode(2);
            list.add(material);
        }
        return list;
    }
}
