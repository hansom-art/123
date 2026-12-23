package com.example.scholarship.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.PageResult;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.BatchResetPasswordRequest;
import com.example.scholarship.dto.BatchResetResultVO;
import com.example.scholarship.dto.BatchStatusRequest;
import com.example.scholarship.dto.BatchStatusResultVO;
import com.example.scholarship.dto.ImportResultVO;
import com.example.scholarship.dto.ResetPasswordRequest;
import com.example.scholarship.dto.StudentImportRow;
import com.example.scholarship.dto.UserClassRequest;
import com.example.scholarship.dto.UserStatusRequest;
import com.example.scholarship.dto.UserVO;
import com.example.scholarship.entity.ClassInfo;
import com.example.scholarship.entity.Department;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ApplicationMapper;
import com.example.scholarship.mapper.ClassInfoMapper;
import com.example.scholarship.mapper.DepartmentMapper;
import com.example.scholarship.mapper.ObjectionMapper;
import com.example.scholarship.mapper.PovertyCertMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.UserService;
import com.example.scholarship.util.PasswordPolicy;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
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
    private final ApplicationMapper applicationMapper;
    private final ObjectionMapper objectionMapper;
    private final PovertyCertMapper povertyCertMapper;
    private final DepartmentMapper departmentMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final OperationLogService operationLogService;
    private final TransactionTemplate transactionTemplate;

    public UserServiceImpl(UserMapper userMapper, ClassInfoMapper classInfoMapper,
                           ApplicationMapper applicationMapper, ObjectionMapper objectionMapper,
                           PovertyCertMapper povertyCertMapper, DepartmentMapper departmentMapper,
                           BCryptPasswordEncoder passwordEncoder,
                           OperationLogService operationLogService,
                           PlatformTransactionManager transactionManager) {
        this.userMapper = userMapper;
        this.classInfoMapper = classInfoMapper;
        this.applicationMapper = applicationMapper;
        this.objectionMapper = objectionMapper;
        this.povertyCertMapper = povertyCertMapper;
        this.departmentMapper = departmentMapper;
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
            user.setMustChangePassword(1);
            user.setPwdVersion(0);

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

    @Override
    public PageResult<UserVO> pageAccounts(String keyword, String className, Integer status,
                                           Integer role, long page, long size) {
        Integer callerRole = UserContext.getRole();
        Roles.check(callerRole, Roles.ADMIN, Roles.COUNSELOR);
        int targetRole = role == null ? Roles.STUDENT : role;
        if (targetRole != Roles.STUDENT && targetRole != Roles.COUNSELOR) {
            throw new BizException("只支持查询学生或辅导员账号");
        }
        boolean student = targetRole == Roles.STUDENT;
        boolean counselorCaller = callerRole == Roles.COUNSELOR;
        long current = Math.max(page, 1);
        long pageSize = Math.min(Math.max(size, 1), 100);

        List<String> deptClassNames = List.of();
        if (counselorCaller) {
            if (targetRole != Roles.STUDENT) {
                throw new BizException(403, "辅导员只能查询本系学生");
            }
            Long deptId = requireCallerDepartment();
            deptClassNames = classNamesOfDepartment(deptId);
            if (StringUtils.hasText(className) && !deptClassNames.contains(className.trim())) {
                throw new BizException(403, "只能查看本系学生");
            }
            if (deptClassNames.isEmpty()) {
                return PageResult.of(0, current, pageSize, List.of());
            }
        }

        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<User> qw =
                Wrappers.<User>lambdaQuery()
                        .eq(User::getRole, targetRole)
                        .eq(student && StringUtils.hasText(className), User::getClassName, className)
                        .in(counselorCaller, User::getClassName, deptClassNames)
                        .eq(status != null, User::getStatus, status);
        if (student) {
            qw.orderByAsc(User::getClassName).orderByAsc(User::getStudentNo);
        } else {
            qw.orderByAsc(User::getUsername);
        }
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            qw.and(w -> w.like(User::getUsername, value)
                    .or().like(User::getRealName, value)
                    .or().like(User::getStudentNo, value));
        }

        Page<User> result = userMapper.selectPage(new Page<>(current, pageSize), qw);
        List<UserVO> records = result.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(result.getTotal(), current, pageSize, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO transferClass(Long id, UserClassRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        User user = requireStudentAccount(id);
        String target = request.getClassName().trim();
        if (target.equals(user.getClassName())) {
            return toVO(user);
        }
        Long exists = classInfoMapper.selectCount(Wrappers.<ClassInfo>lambdaQuery()
                .eq(ClassInfo::getClassName, target));
        if (exists == null || exists == 0) {
            throw new BizException("目标班级不存在，请先在组织架构登记");
        }
        String before = user.getClassName();
        user.setClassName(target);
        userMapper.updateById(user);
        operationLogService.record("学生转班", "USER", id, null, null,
                (before == null ? "未分班" : before) + " -> " + target);
        return toVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO updateStatus(Long id, UserStatusRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        User user = requireStudentAccount(id);
        int before = user.getStatus() == null ? 0 : user.getStatus();
        user.setStatus(request.getStatus());
        userMapper.updateById(user);
        operationLogService.record(request.getStatus() == 1 ? "停用学生" : "启用学生",
                "USER", id, before, request.getStatus(), null);
        return toVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteStudent(Long id) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        User user = requireStudentAccount(id);

        long applications = applicationMapper.selectCount(Wrappers.<com.example.scholarship.entity.Application>lambdaQuery()
                .eq(com.example.scholarship.entity.Application::getStudentId, id));
        long objections = objectionMapper.selectCount(Wrappers.<com.example.scholarship.entity.Objection>lambdaQuery()
                .eq(com.example.scholarship.entity.Objection::getStudentId, id));
        long certs = povertyCertMapper.selectCount(Wrappers.<com.example.scholarship.entity.PovertyCert>lambdaQuery()
                .eq(com.example.scholarship.entity.PovertyCert::getStudentId, id));
        if (applications + objections + certs > 0) {
            throw new BizException("该学生已有申请/异议/认定记录，不能删除；请改为“停用”");
        }

        userMapper.deletePhysical(id);
        operationLogService.record("删除学生", "USER", id, null, null, user.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO resetPassword(Long id, ResetPasswordRequest request) {
        Integer callerRole = UserContext.getRole();
        Roles.check(callerRole, Roles.ADMIN, Roles.COUNSELOR);
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException("账号不存在");
        }
        if (callerRole == Roles.COUNSELOR) {
            if (user.getRole() == null || user.getRole() != Roles.STUDENT) {
                throw new BizException(403, "只能重置本系学生的密码");
            }
            Long deptId = requireCallerDepartment();
            if (!belongsToDepartment(user.getClassName(), deptId)) {
                throw new BizException(403, "只能重置本系学生的密码");
            }
        } else {
            Integer role = user.getRole();
            if (role == null || (role != Roles.STUDENT && role != Roles.COUNSELOR)) {
                throw new BizException("只能重置学生或辅导员账号的密码");
            }
        }
        String custom = request == null ? null : request.getNewPassword();
        boolean useDefault = !StringUtils.hasText(custom);
        String newPassword = useDefault ? PasswordPolicy.DEFAULT_PASSWORD : custom.trim();
        if (!useDefault) {
            String reason = PasswordPolicy.validate(newPassword, user.getUsername(), user.getStudentNo());
            if (reason != null) {
                throw new BizException(reason);
            }
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(1);
        user.setPwdVersion((user.getPwdVersion() == null ? 0 : user.getPwdVersion()) + 1);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userMapper.updateById(user);
        operationLogService.record("重置密码", "USER", id, null, null,
                useDefault ? "重置为默认密码" : "重置为指定密码");
        return toVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchResetResultVO resetPasswordBatch(BatchResetPasswordRequest request) {
        Integer callerRole = UserContext.getRole();
        Roles.check(callerRole, Roles.ADMIN, Roles.COUNSELOR);
        String className = request == null || request.getClassName() == null
                ? "" : request.getClassName().trim();
        if (!StringUtils.hasText(className)) {
            throw new BizException("请选择班级");
        }
        ClassInfo clazz = classInfoMapper.selectOne(Wrappers.<ClassInfo>lambdaQuery()
                .eq(ClassInfo::getClassName, className));
        if (clazz == null) {
            throw new BizException("班级不存在，请先在组织架构登记");
        }
        if (callerRole == Roles.COUNSELOR) {
            Long deptId = requireCallerDepartment();
            if (!deptId.equals(clazz.getDepartmentId())) {
                throw new BizException(403, "只能重置本系学生的密码");
            }
        }
        List<User> students = userMapper.selectList(Wrappers.<User>lambdaQuery()
                .eq(User::getRole, Roles.STUDENT)
                .eq(User::getClassName, className));
        if (students.isEmpty()) {
            throw new BizException("该班级没有学生");
        }
        String hash = passwordEncoder.encode(PasswordPolicy.DEFAULT_PASSWORD);
        for (User student : students) {
            student.setPassword(hash);
            student.setMustChangePassword(1);
            student.setPwdVersion((student.getPwdVersion() == null ? 0 : student.getPwdVersion()) + 1);
            student.setFailedAttempts(0);
            student.setLockedUntil(null);
            userMapper.updateById(student);
        }
        operationLogService.record("批量重置密码", "CLASS", clazz.getId(), null, null,
                className + "：重置 " + students.size() + " 人密码");
        return new BatchResetResultVO(className, students.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchStatusResultVO batchUpdateStatus(BatchStatusRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        String className = request == null || request.getClassName() == null
                ? "" : request.getClassName().trim();
        if (!StringUtils.hasText(className)) {
            throw new BizException("请选择班级");
        }
        Integer status = request.getStatus();
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("状态只能是 0 或 1");
        }
        ClassInfo clazz = classInfoMapper.selectOne(Wrappers.<ClassInfo>lambdaQuery()
                .eq(ClassInfo::getClassName, className));
        if (clazz == null) {
            throw new BizException("班级不存在，请先在组织架构登记");
        }
        List<User> students = userMapper.selectList(Wrappers.<User>lambdaQuery()
                .eq(User::getRole, Roles.STUDENT)
                .eq(User::getClassName, className));
        if (students.isEmpty()) {
            throw new BizException("该班级没有学生");
        }
        int changed = 0;
        for (User student : students) {
            if (!status.equals(student.getStatus())) {
                student.setStatus(status);
                userMapper.updateById(student);
                changed++;
            }
        }
        String action = status == 1 ? "批量停用学生" : "批量启用学生";
        operationLogService.record(action, "CLASS", clazz.getId(), null, null,
                className + "：" + changed + " 人（班级共 " + students.size() + " 人）");
        return new BatchStatusResultVO(className, status, changed);
    }

    /**
     * 当前登录辅导员的所属系；未登录/非辅导员/未绑定系统一在调用前已由 Roles.check 处理。
     */
    private Long requireCallerDepartment() {
        Long userId = UserContext.getUserId();
        User caller = userId == null ? null : userMapper.selectById(userId);
        if (caller == null || caller.getDepartmentId() == null) {
            throw new BizException(403, "辅导员账号未绑定系，请联系管理员");
        }
        return caller.getDepartmentId();
    }

    private List<String> classNamesOfDepartment(Long departmentId) {
        return classInfoMapper.selectList(Wrappers.<ClassInfo>lambdaQuery()
                        .eq(ClassInfo::getDepartmentId, departmentId))
                .stream()
                .map(ClassInfo::getClassName)
                .toList();
    }

    private boolean belongsToDepartment(String className, Long departmentId) {
        if (!StringUtils.hasText(className)) {
            return false;
        }
        ClassInfo clazz = classInfoMapper.selectOne(Wrappers.<ClassInfo>lambdaQuery()
                .eq(ClassInfo::getClassName, className));
        return clazz != null && departmentId.equals(clazz.getDepartmentId());
    }

    private User requireStudentAccount(Long id) {
        User user = userMapper.selectById(id);
        if (user == null || user.getRole() == null || user.getRole() != Roles.STUDENT) {
            throw new BizException("学生账号不存在");
        }
        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO unlockAccount(Long id) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        User user = id == null ? null : userMapper.selectById(id);
        if (user == null) {
            throw new BizException("账号不存在");
        }
        boolean wasLocked = user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now());
        int previousFailures = user.getFailedAttempts() == null ? 0 : user.getFailedAttempts();
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userMapper.updateById(user);
        if (wasLocked || previousFailures > 0) {
            operationLogService.record("解锁账号", "USER", user.getId(), null, null, user.getUsername());
        }
        return toVO(user);
    }

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setStudentNo(user.getStudentNo());
        vo.setClassName(user.getClassName());
        int status = user.getStatus() == null ? 0 : user.getStatus();
        vo.setStatus(status);
        vo.setStatusText(status == 1 ? "停用" : "正常");
        vo.setFailedAttempts(user.getFailedAttempts() == null ? 0 : user.getFailedAttempts());
        vo.setLockedUntil(user.getLockedUntil());
        vo.setLocked(user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now()));
        if (user.getDepartmentId() != null) {
            Department dept = departmentMapper.selectById(user.getDepartmentId());
            vo.setDepartmentName(dept == null ? null : dept.getName());
        }
        vo.setCreatedAt(user.getCreatedAt());
        return vo;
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
