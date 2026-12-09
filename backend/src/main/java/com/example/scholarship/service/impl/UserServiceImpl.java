package com.example.scholarship.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ImportResultVO;
import com.example.scholarship.dto.StudentImportRow;
import com.example.scholarship.entity.ClassInfo;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ClassInfoMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.UserService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 学生名单导入：账号 = 学号，默认密码 123456，角色学生。
 * 逐行独立事务，允许部分成功；已存在的账号跳过，不覆盖现有资料。
 */
@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);
    private static final int MAX_ROWS = 500;
    private static final long MAX_FILE_SIZE = 2 * 1024 * 1024L;
    private static final String DEFAULT_PASSWORD = "123456";
    private static final String TEMPLATE_NAME = "学生名单导入模板";

    private final UserMapper userMapper;
    private final ClassInfoMapper classInfoMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final OperationLogService operationLogService;
    private final TransactionTemplate transactionTemplate;

    public UserServiceImpl(UserMapper userMapper, ClassInfoMapper classInfoMapper,
                           BCryptPasswordEncoder passwordEncoder,
                           OperationLogService operationLogService,
                           PlatformTransactionManager transactionManager) {
        this.userMapper = userMapper;
        this.classInfoMapper = classInfoMapper;
        this.passwordEncoder = passwordEncoder;
        this.operationLogService = operationLogService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public void writeImportTemplate(HttpServletResponse response) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        try {
            String fileName = URLEncoder.encode(TEMPLATE_NAME, StandardCharsets.UTF_8).replace("+", "%20");
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + fileName + ".xlsx");
            EasyExcel.write(response.getOutputStream(), StudentImportRow.class)
                    .sheet("学生名单")
                    .doWrite(List.of());
        } catch (IOException e) {
            throw new BizException(500, "模板下载失败，请重试");
        }
    }

    @Override
    public ImportResultVO importStudents(MultipartFile file) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        validateFile(file);

        RowCollector collector = readRows(file);
        if (collector.headers.isEmpty() || !collector.headers.contains("学号")
                || !collector.headers.contains("姓名") || !collector.headers.contains("班级")) {
            throw new BizException("模板表头不正确，请重新下载模板（学号 / 姓名 / 班级 / 手机号）");
        }
        if (collector.rows.isEmpty()) {
            throw new BizException("Excel 里没有可导入的数据");
        }
        if (collector.rows.size() > MAX_ROWS) {
            throw new BizException("单次最多导入 " + MAX_ROWS + " 行，请拆分文件");
        }

        Set<String> classNames = classInfoMapper.selectList(null).stream()
                .map(ClassInfo::getClassName)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());

        List<String> usernames = collector.rows.stream()
                .map(row -> normalize(row.data().getStudentNo()))
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        Set<String> existing = new HashSet<>();
        if (!usernames.isEmpty()) {
            userMapper.selectList(Wrappers.<User>lambdaQuery().in(User::getUsername, usernames))
                    .forEach(user -> existing.add(user.getUsername()));
        }

        // 同一批默认密码只加密一次，避免 500 次 BCrypt 拖慢导入
        String passwordHash = passwordEncoder.encode(DEFAULT_PASSWORD);
        Set<String> seen = new HashSet<>();
        ImportResultVO result = new ImportResultVO();
        result.setTotal(collector.rows.size());
        int success = 0;
        int skipped = 0;
        int failed = 0;

        for (RowData row : collector.rows) {
            String studentNo = normalize(row.data().getStudentNo());
            String realName = normalize(row.data().getRealName());
            String className = normalize(row.data().getClassName());
            String phone = normalize(row.data().getPhone());

            String reason = validate(studentNo, realName, className, phone, classNames);
            if (reason != null) {
                failed++;
                result.getFailed().add(new ImportResultVO.RowIssue(
                        row.rowNum(), studentNo, realName, reason));
                continue;
            }
            if (!seen.add(studentNo)) {
                failed++;
                result.getFailed().add(new ImportResultVO.RowIssue(
                        row.rowNum(), studentNo, realName, "Excel 内学号重复"));
                continue;
            }
            if (existing.contains(studentNo)) {
                skipped++;
                result.getSkipped().add(new ImportResultVO.RowIssue(
                        row.rowNum(), studentNo, realName, "账号已存在，已跳过"));
                continue;
            }

            User user = new User();
            user.setUsername(studentNo);
            user.setPassword(passwordHash);
            user.setRealName(realName);
            user.setRole(Roles.STUDENT);
            user.setStudentNo(studentNo);
            user.setClassName(className);
            user.setPhone(StringUtils.hasText(phone) ? phone : null);

            try {
                transactionTemplate.executeWithoutResult(status -> {
                    userMapper.insert(user);
                    operationLogService.record("导入学生", "USER", user.getId(), null, null,
                            "第 " + row.rowNum() + " 行：" + className);
                });
                success++;
                existing.add(studentNo);
            } catch (DuplicateKeyException e) {
                skipped++;
                result.getSkipped().add(new ImportResultVO.RowIssue(
                        row.rowNum(), studentNo, realName, "账号已存在，已跳过"));
            } catch (Exception e) {
                log.warn("导入学生失败：row={}, studentNo={}", row.rowNum(), studentNo, e);
                failed++;
                result.getFailed().add(new ImportResultVO.RowIssue(
                        row.rowNum(), studentNo, realName, "保存失败，请重试"));
            }
        }

        result.setSuccessCount(success);
        result.setSkippedCount(skipped);
        result.setFailedCount(failed);
        return result;
    }

    // ------------------------------------------------------------------ 内部方法

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要导入的 Excel 文件");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BizException("Excel 文件不能超过 2MB");
        }
        String name = file.getOriginalFilename();
        String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".xlsx") && !lower.endsWith(".xls")) {
            throw new BizException("只支持 .xlsx / .xls 格式");
        }
    }

    private RowCollector readRows(MultipartFile file) {
        RowCollector collector = new RowCollector();
        try (InputStream in = file.getInputStream()) {
            EasyExcel.read(in, StudentImportRow.class, collector).sheet().doRead();
            return collector;
        } catch (Exception e) {
            log.warn("Excel 解析失败：{}", e.getMessage());
            throw new BizException("Excel 解析失败，请使用下载的模板填写");
        }
    }

    private String validate(String studentNo, String realName, String className, String phone,
                            Set<String> classNames) {
        if (!StringUtils.hasText(studentNo)) {
            return "学号不能为空";
        }
        if (studentNo.length() > 20) {
            return "学号不能超过 20 位";
        }
        if (!studentNo.matches("[0-9A-Za-z_-]+")) {
            return "学号只能包含数字、字母、下划线或短横线";
        }
        if (!StringUtils.hasText(realName)) {
            return "姓名不能为空";
        }
        if (realName.length() > 50) {
            return "姓名不能超过 50 个字符";
        }
        if (!StringUtils.hasText(className)) {
            return "班级不能为空";
        }
        if (!classNames.contains(className)) {
            return "班级「" + className + "」未在组织架构登记";
        }
        if (StringUtils.hasText(phone) && phone.length() > 20) {
            return "手机号不能超过 20 位";
        }
        return null;
    }

    /** 去空白 / 不间断空格，并把 Excel 数值单元格的 1.38E10、2224012001.0 归一化 */
    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        String text = value.replace('\u00A0', ' ').trim();
        if (text.isEmpty()) {
            return "";
        }
        if (text.matches("\\d+(\\.\\d+)?[eE]\\+?\\d+")) {
            try {
                text = new BigDecimal(text).toPlainString();
            } catch (NumberFormatException ignored) {
                // 保持原样，交给后续校验
            }
        }
        if (text.endsWith(".0") && text.length() > 2) {
            text = text.substring(0, text.length() - 2);
        }
        return text;
    }

    private record RowData(int rowNum, StudentImportRow data) {
    }

    private static class RowCollector extends AnalysisEventListener<StudentImportRow> {

        private final List<RowData> rows = new ArrayList<>();
        private final Set<String> headers = new HashSet<>();

        @Override
        public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
            for (String value : headMap.values()) {
                if (value != null) {
                    headers.add(value.trim());
                }
            }
        }

        @Override
        public void invoke(StudentImportRow data, AnalysisContext context) {
            int rowNum = context.readRowHolder().getRowIndex() + 1;
            rows.add(new RowData(rowNum, data));
        }

        @Override
        public void doAfterAllAnalysed(AnalysisContext context) {
            // 读完即止，无额外处理
        }
    }
}
