package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Dicts;
import com.example.scholarship.common.PageResult;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ApplicationSubmitRequest;
import com.example.scholarship.dto.ApplicationUpdateRequest;
import com.example.scholarship.dto.ApplicationVO;
import com.example.scholarship.dto.BatchReviewRequest;
import com.example.scholarship.dto.BatchReviewVO;
import com.example.scholarship.dto.FormValueVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.PovertyCert;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.ProjectField;
import com.example.scholarship.entity.Quota;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ApplicationMapper;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.QuotaMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.ApplicationService;
import com.example.scholarship.service.AutoReviewService;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.OrgService;
import com.example.scholarship.service.NotificationService;
import com.example.scholarship.service.PovertyService;
import com.example.scholarship.service.ProjectFieldService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 申请业务实现。
 * 关键规则：R1 同项目不重复申请（唯一索引兜底）、R2 申请期校验（提交与修改都要在期内）、
 *          R6 状态前置（只有 0 已提交 / 5 已驳回 可改，只有 0 可撤回）。
 */
@Service
public class ApplicationServiceImpl implements ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationServiceImpl.class);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long DEFAULT_PAGE_SIZE = 10;
    private static final long MAX_PAGE_SIZE = 100;

    private final ApplicationMapper applicationMapper;
    private final ProjectMapper projectMapper;
    private final UserMapper userMapper;
    private final QuotaMapper quotaMapper;
    private final OperationLogService operationLogService;
    private final PovertyService povertyService;
    private final OrgService orgService;
    private final ProjectFieldService projectFieldService;
    private final AutoReviewService autoReviewService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;
    /** 批量审核用：每条申请一个独立事务，避免一条失败拖垮整批 */
    private final TransactionTemplate transactionTemplate;

    public ApplicationServiceImpl(ApplicationMapper applicationMapper,
                                  ProjectMapper projectMapper,
                                  UserMapper userMapper,
                                  QuotaMapper quotaMapper,
                                  OperationLogService operationLogService,
                                  PovertyService povertyService,
                                  OrgService orgService,
                                  ProjectFieldService projectFieldService,
                                  AutoReviewService autoReviewService,
                                  NotificationService notificationService,
                                  ObjectMapper objectMapper,
                                  PlatformTransactionManager transactionManager) {
        this.applicationMapper = applicationMapper;
        this.projectMapper = projectMapper;
        this.userMapper = userMapper;
        this.quotaMapper = quotaMapper;
        this.operationLogService = operationLogService;
        this.povertyService = povertyService;
        this.orgService = orgService;
        this.projectFieldService = projectFieldService;
        this.autoReviewService = autoReviewService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ApplicationVO submit(ApplicationSubmitRequest request) {
        User student = requireStudent();
        Project project = requireProject(request.getProjectId());
        checkApplyWindow(project);

        Long exists = applicationMapper.selectCount(Wrappers.<Application>lambdaQuery()
                .eq(Application::getStudentId, student.getId())
                .eq(Application::getProjectId, project.getId())
                .ne(Application::getStatus, 5));
        if (exists != null && exists > 0) {
            throw new BizException("你已提交过该项目的申请，请勿重复提交");
        }

        FormValues form = validateForm(project, student, request.getReason(), request.getGpa(),
                request.getRankNo(), request.getDifficultyLevel(), request.getMaterialPaths(),
                request.getExtraFields());

        Application application = new Application();
        application.setProjectId(project.getId());
        application.setStudentId(student.getId());
        application.setReason(form.reason);
        application.setGpa(form.gpa);
        application.setRankNo(form.rankNo);
        application.setDifficultyLevel(form.difficultyLevel);
        application.setMaterialPath(form.materialPath);
        application.setExtraJson(form.extraJson);
        application.setStatus(0);
        application.setActiveFlag(1);
        // CR-2026-002：奖学金提交时执行规则预审；建档项目预审服务会置为未审
        autoReviewService.review(application, project, student);

        try {
            applicationMapper.insert(application);
        } catch (DuplicateKeyException e) {
            // 唯一索引 uk_stu_project_active 兜底，防止并发重复提交
            throw new BizException("你已提交过该项目的申请，请勿重复提交");
        }

        operationLogService.record("提交申请", "APPLICATION", application.getId(), null, 0, null);
        notifyCounselors(student, project, application.getId());
        return toVO(applicationMapper.selectById(application.getId()), project, student);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ApplicationVO update(Long id, ApplicationUpdateRequest request) {
        User student = requireStudent();
        Application application = applicationMapper.selectById(id);
        if (application == null) {
            throw new BizException("申请不存在");
        }
        if (!application.getStudentId().equals(student.getId())) {
            throw new BizException(403, "只能修改本人的申请");
        }
        if (application.getStatus() != 0 && application.getStatus() != 5) {
            throw new BizException("申请当前状态为「" + Dicts.applicationStatus(application.getStatus())
                    + "」，不允许修改");
        }

        Project project = requireProject(application.getProjectId());
        checkApplyWindow(project);

        boolean resubmit = application.getStatus() == 5;
        FormValues form = validateForm(project, student, request.getReason(), request.getGpa(),
                request.getRankNo(), request.getDifficultyLevel(), request.getMaterialPaths(),
                request.getExtraFields());

        Application reviewTarget = new Application();
        reviewTarget.setId(id);
        reviewTarget.setProjectId(application.getProjectId());
        reviewTarget.setStudentId(application.getStudentId());
        reviewTarget.setReason(form.reason);
        reviewTarget.setGpa(form.gpa);
        reviewTarget.setRankNo(form.rankNo);
        reviewTarget.setDifficultyLevel(form.difficultyLevel);
        reviewTarget.setMaterialPath(form.materialPath);
        reviewTarget.setExtraJson(form.extraJson);
        // 奖学金修改/重提后重新预审；建档项目保持未审
        autoReviewService.review(reviewTarget, project, student);

        // 用 LambdaUpdateWrapper 显式 set，保证把可选字段清空（如取消绩点）也能落库
        try {
            applicationMapper.update(null, Wrappers.<Application>lambdaUpdate()
                    .eq(Application::getId, id)
                    .set(Application::getReason, form.reason)
                    .set(Application::getGpa, form.gpa)
                    .set(Application::getRankNo, form.rankNo)
                    .set(Application::getDifficultyLevel, form.difficultyLevel)
                    .set(Application::getMaterialPath, form.materialPath)
                    .set(Application::getExtraJson, form.extraJson)
                    .set(Application::getAutoReviewStatus, reviewTarget.getAutoReviewStatus())
                    .set(Application::getAutoReviewReason, reviewTarget.getAutoReviewReason())
                    .set(Application::getAutoReviewedAt, reviewTarget.getAutoReviewedAt())
                    .set(resubmit, Application::getStatus, 0)
                    .set(resubmit, Application::getActiveFlag, 1)
                    .set(resubmit, Application::getRejectReason, null)
                    .set(resubmit, Application::getFinalLevel, null)
                    .set(resubmit, Application::getNoticeId, null));
        } catch (DuplicateKeyException e) {
            throw new BizException("该项目已存在有效申请，无法重复提交");
        }

        if (resubmit) {
            operationLogService.record("重新提交", "APPLICATION", id, 5, 0, null);
        }
        return toVO(applicationMapper.selectById(id), project, student);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdraw(Long id) {
        User student = requireStudent();
        Application application = applicationMapper.selectById(id);
        if (application == null) {
            throw new BizException("申请不存在");
        }
        if (!application.getStudentId().equals(student.getId())) {
            throw new BizException(403, "只能撤回本人的申请");
        }
        if (application.getStatus() != 0) {
            throw new BizException("只有「已提交」状态的申请可以撤回");
        }

        // 先释放唯一性辅助列，再逻辑删除，这样同一项目可以重新提交
        applicationMapper.update(null, Wrappers.<Application>lambdaUpdate()
                .eq(Application::getId, id)
                .set(Application::getActiveFlag, null));
        applicationMapper.deleteById(id);
        operationLogService.record("撤回申请", "APPLICATION", id, 0, null, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ApplicationVO startReview(Long id) {
        User counselor = requireCounselor();
        Application application = applicationMapper.selectById(id);
        if (application == null) {
            throw new BizException("申请不存在");
        }
        User student = requireSameDepartment(counselor, application);
        if (application.getStatus() == null || application.getStatus() != 0) {
            throw new BizException("申请当前状态为「" + Dicts.applicationStatus(application.getStatus())
                    + "」，只有「已提交」可以开始审核");
        }

        applicationMapper.update(null, Wrappers.<Application>lambdaUpdate()
                .eq(Application::getId, id)
                .set(Application::getStatus, 2));
        operationLogService.record("开始审核", "APPLICATION", id, 0, 2, null);
        return toVO(applicationMapper.selectById(id),
                projectMapper.selectById(application.getProjectId()), student);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ApplicationVO approve(Long id, Integer finalLevel) {
        return approveInternal(requireCounselor(), id, finalLevel);
    }

    private ApplicationVO approveInternal(User counselor, Long id, Integer finalLevel) {
        Application application = applicationMapper.selectById(id);
        if (application == null) {
            throw new BizException("申请不存在");
        }
        User student = requireSameDepartment(counselor, application);
        if (application.getStatus() == null || application.getStatus() != 2) {
            throw new BizException("申请当前状态为「" + Dicts.applicationStatus(application.getStatus())
                    + "」，只有「待审核」可以审核");
        }

        Project project = requireProject(application.getProjectId());
        boolean povertyProject = project.getProjectType() != null && project.getProjectType() == 1;
        if (povertyProject) {
            if (finalLevel == null || finalLevel < 1 || finalLevel > 3) {
                throw new BizException("建档项目通过时必须录入认定等级 A/B/C");
            }
        } else {
            finalLevel = null;
        }

        // R4：奖学金项目事务内先校验名额再占用，条件更新兜住并发；建档项目不占名额
        if (!povertyProject) {
            Long studentDept = orgService.departmentOfStudent(student.getId());
            if (studentDept == null) {
                throw new BizException("该学生所在班级未挂系，无法占用名额，请联系管理员维护组织架构");
            }
            Quota quota = quotaMapper.selectOne(Wrappers.<Quota>lambdaQuery()
                    .eq(Quota::getProjectId, application.getProjectId())
                    .eq(Quota::getDepartmentId, studentDept));
            if (quota == null) {
                throw new BizException("本系该项目尚未下达名额，不能通过");
            }
            int quotaNum = quota.getQuotaNum() == null ? 0 : quota.getQuotaNum();
            if (quotaNum <= 0) {
                throw new BizException("本系该项目名额为 0，不能通过");
            }
            int updated = quotaMapper.update(null, Wrappers.<Quota>lambdaUpdate()
                    .eq(Quota::getId, quota.getId())
                    .lt(Quota::getUsedNum, quotaNum)
                    .setSql("used_num = used_num + 1"));
            if (updated == 0) {
                throw new BizException("本系名额已用完（名额 " + quotaNum + "），不能通过");
            }
        }

        applicationMapper.update(null, Wrappers.<Application>lambdaUpdate()
                .eq(Application::getId, id)
                .set(Application::getStatus, 4)
                .set(Application::getFinalLevel, finalLevel)
                .set(Application::getRejectReason, null));
        operationLogService.record("审核通过", "APPLICATION", id, 2, 4,
                povertyProject ? Dicts.difficulty(finalLevel) : null);
        // 不需要公示的项目：建档审核通过即写入认定结果；奖学金项目通过即生效
        if (povertyProject && project.getNeedPublicity() != null && project.getNeedPublicity() == 0) {
            application.setFinalLevel(finalLevel);
            application.setStatus(4);
            povertyService.certify(application, project);
        }
        notifyApproved(application, project, finalLevel);
        return toVO(applicationMapper.selectById(id), project, student);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ApplicationVO autoReview(Long id) {
        User counselor = requireCounselor();
        Application application = applicationMapper.selectById(id);
        if (application == null) {
            throw new BizException("申请不存在");
        }
        User student = requireSameDepartment(counselor, application);
        Project project = requireProject(application.getProjectId());
        if (project.getProjectType() == null || project.getProjectType() != 0) {
            throw new BizException("建档项目不做机器预审");
        }
        AutoReviewService.AutoReviewResult result = autoReviewService.review(application, project, student);
        applicationMapper.update(null, Wrappers.<Application>lambdaUpdate()
                .eq(Application::getId, id)
                .set(Application::getAutoReviewStatus, result.status())
                .set(Application::getAutoReviewReason, result.reason())
                .set(Application::getAutoReviewedAt, LocalDateTime.now()));
        operationLogService.record("机器预审", "APPLICATION", id, null, null,
                Dicts.autoReviewStatus(result.status()));
        return toVO(applicationMapper.selectById(id), project, student);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ApplicationVO reject(Long id, String reason) {
        return rejectInternal(requireCounselor(), id, reason);
    }

    private ApplicationVO rejectInternal(User counselor, Long id, String reason) {
        Application application = applicationMapper.selectById(id);
        if (application == null) {
            throw new BizException("申请不存在");
        }
        User student = requireSameDepartment(counselor, application);
        if (application.getStatus() == null || application.getStatus() != 2) {
            throw new BizException("申请当前状态为「" + Dicts.applicationStatus(application.getStatus())
                    + "」，只有「待审核」可以驳回");
        }
        String opinion = reason == null ? "" : reason.trim();
        if (!StringUtils.hasText(opinion)) {
            throw new BizException("驳回必须填写意见");
        }

        // 状态 5 释放唯一性，学生可修改后重提回 0（5 → 0）
        applicationMapper.update(null, Wrappers.<Application>lambdaUpdate()
                .eq(Application::getId, id)
                .set(Application::getStatus, 5)
                .set(Application::getActiveFlag, null)
                .set(Application::getRejectReason, opinion));
        operationLogService.record("审核驳回", "APPLICATION", id, 2, 5, opinion);
        notifyRejected(application, opinion);
        return toVO(applicationMapper.selectById(id),
                projectMapper.selectById(application.getProjectId()), student);
    }

    @Override
    public BatchReviewVO batchReview(BatchReviewRequest request) {
        User counselor = requireCounselor();
        String action = request.getAction() == null ? "" : request.getAction().trim().toLowerCase();
        boolean approve = "approve".equals(action);
        boolean reject = "reject".equals(action);
        if (!approve && !reject) {
            throw new BizException("action 只能是 approve（通过）或 reject（驳回）");
        }
        String opinion = request.getReason() == null ? "" : request.getReason().trim();
        if (reject && !StringUtils.hasText(opinion)) {
            throw new BizException("批量驳回必须填写意见");
        }

        List<BatchReviewVO.Fail> failed = new ArrayList<>();
        int success = 0;
        for (Long id : request.getIds()) {
            try {
                transactionTemplate.executeWithoutResult(status -> {
                    if (approve) {
                        // 建档项目必须逐份录入认定等级，批量通过会因缺等级失败并回传明细
                        approveInternal(counselor, id, null);
                    } else {
                        rejectInternal(counselor, id, opinion);
                    }
                });
                success++;
            } catch (BizException e) {
                failed.add(new BatchReviewVO.Fail(id, e.getMessage()));
            } catch (Exception e) {
                failed.add(new BatchReviewVO.Fail(id, "处理失败，请重试"));
            }
        }
        return new BatchReviewVO(success, failed);
    }

    @Override
    public List<ApplicationVO> mine(Long projectId) {
        User student = requireStudent();
        List<Application> list = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getStudentId, student.getId())
                .eq(projectId != null, Application::getProjectId, projectId)
                .orderByDesc(Application::getCreatedAt));
        return assemble(list);
    }

    @Override
    public PageResult<ApplicationVO> page(Long projectId, Integer status, String className,
                                          long page, long size) {
        Integer role = UserContext.getRole();
        Roles.check(role, Roles.COUNSELOR, Roles.ADMIN);

        long safePage = page < 1 ? 1 : page;
        long safeSize = size < 1 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);

        // 辅导员按「系」强制过滤；管理员可任意筛选
        String classFilter = StringUtils.hasText(className) ? className.trim() : null;
        List<String> deptClasses = null;
        if (role == Roles.COUNSELOR) {
            User me = userMapper.selectById(UserContext.getUserId());
            if (me == null || me.getDepartmentId() == null) {
                throw new BizException("当前辅导员未绑定系，请联系管理员维护组织架构");
            }
            deptClasses = orgService.classNamesOfDepartment(me.getDepartmentId());
            classFilter = null;
        }

        LambdaQueryWrapper<Application> qw = Wrappers.<Application>lambdaQuery()
                .eq(projectId != null, Application::getProjectId, projectId)
                .eq(status != null, Application::getStatus, status)
                .orderByDesc(Application::getCreatedAt);

        if (deptClasses != null) {
            List<Long> studentIds = deptClasses.isEmpty() ? List.of() : studentIdsOfClasses(deptClasses);
            if (studentIds.isEmpty()) {
                return PageResult.of(0, safePage, safeSize, List.of());
            }
            qw.in(Application::getStudentId, studentIds);
        } else if (classFilter != null) {
            List<Long> studentIds = studentIdsOfClass(classFilter);
            if (studentIds.isEmpty()) {
                return PageResult.of(0, safePage, safeSize, List.of());
            }
            qw.in(Application::getStudentId, studentIds);
        }

        Page<Application> result = applicationMapper.selectPage(new Page<>(safePage, safeSize), qw);
        return PageResult.of(result.getTotal(), safePage, safeSize, assemble(result.getRecords()));
    }

    @Override
    public ApplicationVO detail(Long id) {
        Integer role = UserContext.getRole();
        if (role == null) {
            throw new BizException(401, "未登录，请先登录");
        }

        Application application = applicationMapper.selectById(id);
        if (application == null) {
            throw new BizException("申请不存在");
        }

        User me = userMapper.selectById(UserContext.getUserId());
        User student = userMapper.selectById(application.getStudentId());

        boolean owner = application.getStudentId().equals(UserContext.getUserId());
        boolean admin = role == Roles.ADMIN;
        boolean sameDept = role == Roles.COUNSELOR
                && me != null && me.getDepartmentId() != null
                && student != null && me.getDepartmentId().equals(orgService.departmentOfStudent(student.getId()));

        if (!owner && !admin && !sameDept) {
            throw new BizException(403, "无权查看该申请");
        }

        Project project = projectMapper.selectById(application.getProjectId());
        ApplicationVO vo = toVO(application, project, student);
        vo.setFormValues(buildFormValues(application, project));
        return vo;
    }

    // ------------------------------------------------------------------ 站内通知（失败不影响主业务）

    /** 学生提交申请后通知所在系辅导员（role=2、department_id 匹配、未停用） */
    private void notifyCounselors(User student, Project project, Long applicationId) {
        try {
            Long deptId = orgService.departmentOfStudent(student.getId());
            if (deptId == null) {
                return;
            }
            List<User> counselors = userMapper.selectList(Wrappers.<User>lambdaQuery()
                    .eq(User::getRole, Roles.COUNSELOR)
                    .eq(User::getDepartmentId, deptId));
            if (counselors == null || counselors.isEmpty()) {
                return;
            }
            List<Long> ids = counselors.stream()
                    .filter(u -> u.getStatus() == null || u.getStatus() != 1)
                    .map(User::getId)
                    .toList();
            notificationService.sendToUsers(ids, "APPLICATION_SUBMITTED", "新的申请待审核",
                    "学生 " + student.getRealName() + " 提交了「" + project.getName() + "」的申请",
                    "APPLICATION", applicationId);
        } catch (Exception e) {
            log.warn("提交申请通知发送失败: {}", e.getMessage());
        }
    }

    private void notifyApproved(Application application, Project project, Integer finalLevel) {
        try {
            String levelText = finalLevel == null ? "" : "，认定等级：" + Dicts.difficulty(finalLevel);
            notificationService.send(application.getStudentId(), "APPLICATION_APPROVED", "审核通过",
                    "你在「" + project.getName() + "」的申请已通过审核" + levelText,
                    "APPLICATION", application.getId());
        } catch (Exception e) {
            log.warn("审核通过通知发送失败: {}", e.getMessage());
        }
    }

    private void notifyRejected(Application application, String opinion) {
        try {
            Project project = projectMapper.selectById(application.getProjectId());
            String projectName = project == null ? "评审项目" : project.getName();
            notificationService.send(application.getStudentId(), "APPLICATION_REJECTED", "审核驳回",
                    "你在「" + projectName + "」的申请被驳回，原因：" + opinion,
                    "APPLICATION", application.getId());
        } catch (Exception e) {
            log.warn("审核驳回通知发送失败: {}", e.getMessage());
        }
    }

    // ------------------------------------------------------------------ 内部方法

    /** 当前登录用户必须是学生，且账号上要有班级（辅导员只能看本班，依赖这个字段） */
    private User requireStudent() {
        Roles.check(UserContext.getRole(), Roles.STUDENT);
        User user = userMapper.selectById(UserContext.getUserId());
        if (user == null) {
            throw new BizException(401, "用户不存在或已被删除");
        }
        if (!StringUtils.hasText(user.getClassName())) {
            throw new BizException("当前账号缺少班级信息，请联系管理员维护");
        }
        return user;
    }

    /** 审核人必须是辅导员，且绑定了系（只能审本系） */
    private User requireCounselor() {
        Roles.check(UserContext.getRole(), Roles.COUNSELOR);
        User user = userMapper.selectById(UserContext.getUserId());
        if (user == null) {
            throw new BizException(401, "用户不存在或已被删除");
        }
        if (user.getDepartmentId() == null) {
            throw new BizException("当前辅导员未绑定系，请联系管理员维护组织架构");
        }
        return user;
    }

    /** 申请学生必须属于审核人所在的系 */
    private User requireSameDepartment(User counselor, Application application) {
        User student = userMapper.selectById(application.getStudentId());
        if (student == null) {
            throw new BizException("申请学生不存在");
        }
        Long studentDept = orgService.departmentOfStudent(student.getId());
        if (studentDept == null) {
            throw new BizException("该学生所在班级未挂系，请联系管理员维护组织架构");
        }
        if (!counselor.getDepartmentId().equals(studentDept)) {
            throw new BizException(403, "只能审核本系学生的申请");
        }
        return student;
    }

    private Project requireProject(Long projectId) {
        if (projectId == null) {
            throw new BizException("projectId 不能为空");
        }
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BizException("评审项目不存在");
        }
        return project;
    }

    /** R2：状态必须是申请中，且当前时间落在申请起止之内，错误提示要说清原因 */
    private void checkApplyWindow(Project project) {
        Integer status = project.getStatus() == null ? 0 : project.getStatus();
        if (status == 0) {
            throw new BizException("项目尚未开始申请，开始时间："
                    + TIME_FMT.format(project.getApplyStart()));
        }
        if (status >= 4) {
            throw new BizException("项目已结束");
        }
        if (status >= 2) {
            throw new BizException("项目当前状态为「" + Dicts.projectStatus(status) + "」，不能再提交或修改申请");
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(project.getApplyStart())) {
            throw new BizException("申请尚未开始，开始时间：" + TIME_FMT.format(project.getApplyStart()));
        }
        if (now.isAfter(project.getApplyEnd())) {
            throw new BizException("申请已截止，截止时间：" + TIME_FMT.format(project.getApplyEnd()));
        }
    }

    /**
     * 按项目字段配置校验并归一化表单：
     * 隐藏字段一律置空；必填字段缺失报 400；自定义字段必须来自配置。
     */
    private FormValues validateForm(Project project, User student, String reason, BigDecimal gpa,
                                    Integer rankNo, Integer requestedDifficulty,
                                    List<String> materialPaths, Map<String, String> extraFields) {
        Map<String, ProjectField> config = projectFieldService.map(project.getId());

        String reasonValue = StringUtils.hasText(reason) ? reason.trim() : null;
        int reasonMode = modeOf(config, "reason", 2);
        if (reasonMode == 0) {
            reasonValue = null;
        } else if (reasonMode == 2 && reasonValue == null) {
            throw new BizException("请填写申请理由");
        }
        if (reasonValue != null && reasonValue.length() > 500) {
            throw new BizException("申请理由不能超过 500 个字符");
        }

        int gpaMode = modeOf(config, "gpa", 0);
        BigDecimal gpaValue = gpaMode == 0 ? null : gpa;
        if (gpaValue != null
                && (gpaValue.compareTo(BigDecimal.ZERO) < 0 || gpaValue.compareTo(new BigDecimal("5")) > 0)) {
            throw new BizException("绩点必须在 0 - 5 之间");
        }
        if (gpaValue == null && gpaMode == 2) {
            throw new BizException("请填写绩点");
        }

        int rankMode = modeOf(config, "rank", 0);
        Integer rankValue = rankMode == 0 ? null : rankNo;
        if (rankValue != null && rankValue < 1) {
            throw new BizException("班级排名必须大于 0");
        }
        if (rankValue == null && rankMode == 2) {
            throw new BizException("请填写班级排名");
        }

        int difficultyLevel = resolveDifficulty(project, student, requestedDifficulty, config);

        int materialMode = modeOf(config, "material",
                project.getProjectType() != null && project.getProjectType() == 1 ? 2 : 0);
        String materialPath = resolveMaterial(materialMode, materialPaths);

        String extraJson = resolveExtras(config, extraFields);

        return new FormValues(reasonValue, gpaValue, rankValue, difficultyLevel, materialPath, extraJson);
    }

    private int modeOf(Map<String, ProjectField> config, String code, int defaultMode) {
        ProjectField field = config.get(code);
        if (field == null || field.getMode() == null) {
            return defaultMode;
        }
        return field.getMode();
    }

    /** 困难等级：励志奖学金读建档认定结果；建档取诉求等级；其余按字段配置 */
    private int resolveDifficulty(Project project, User student, Integer requested,
                                  Map<String, ProjectField> config) {
        if (project.getRequirePoverty() != null && project.getRequirePoverty() == 1) {
            PovertyCert cert = povertyService.latestCert(student.getId());
            if (cert == null) {
                throw new BizException("尚未通过家庭经济困难认定（建档），不能申请该项目");
            }
            return cert.getLevel() == null ? 0 : cert.getLevel();
        }
        boolean povertyProject = project.getProjectType() != null && project.getProjectType() == 1;
        int mode = modeOf(config, "difficulty", povertyProject ? 2 : 0);
        if (mode == 0) {
            return 0;
        }
        boolean legal = povertyProject
                ? requested != null && requested >= 1 && requested <= 3
                : requested != null && requested >= 0 && requested <= 3;
        if (!legal) {
            if (mode == 2) {
                throw new BizException(povertyProject ? "建档申请必须选择诉求等级（A/B/C）" : "请选择困难等级");
            }
            return 0;
        }
        return requested;
    }

    /** 材料规则：隐藏→不接收；必填→1-3 个；选填→0-3 个 */
    private String resolveMaterial(int mode, List<String> paths) {
        List<String> list = paths == null ? List.of() : paths.stream()
                .filter(StringUtils::hasText).map(String::trim).toList();
        if (mode == 0) {
            if (!list.isEmpty()) {
                throw new BizException("该项目不需要上传材料");
            }
            return null;
        }
        if (list.size() > 3) {
            throw new BizException("证明材料最多 3 个");
        }
        if (mode == 2 && list.isEmpty()) {
            throw new BizException("请上传证明材料（1-3 个）");
        }
        if (list.isEmpty()) {
            return null;
        }
        String joined = String.join(",", list);
        if (joined.length() > 255) {
            throw new BizException("材料路径过长，请重新上传");
        }
        return joined;
    }

    /** 自定义字段：必须来自配置；必填缺失报错；number 类型校验数字 */
    private String resolveExtras(Map<String, ProjectField> config, Map<String, String> extraFields) {
        Map<String, String> submitted = extraFields == null ? Map.of() : extraFields;
        for (String code : submitted.keySet()) {
            ProjectField field = config.get(code);
            if (field == null || (field.getBuiltin() != null && field.getBuiltin() == 1)) {
                throw new BizException("存在未定义的字段：" + code);
            }
        }

        Map<String, String> values = new LinkedHashMap<>();
        for (ProjectField field : config.values()) {
            if (field.getBuiltin() != null && field.getBuiltin() == 1) {
                continue;
            }
            int mode = field.getMode() == null ? 1 : field.getMode();
            if (mode == 0) {
                continue;
            }
            String value = submitted.get(field.getFieldCode());
            value = StringUtils.hasText(value) ? value.trim() : null;
            if (value == null) {
                if (mode == 2) {
                    throw new BizException("请填写「" + field.getFieldLabel() + "」");
                }
                continue;
            }
            if ("number".equals(field.getFieldType())) {
                try {
                    new BigDecimal(value);
                } catch (NumberFormatException e) {
                    throw new BizException("「" + field.getFieldLabel() + "」必须是数字");
                }
            } else if ("date".equals(field.getFieldType())) {
                if (!value.matches("\\d{4}-\\d{2}-\\d{2}")) {
                    throw new BizException("「" + field.getFieldLabel() + "」必须是合法日期（yyyy-MM-dd）");
                }
                try {
                    LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
                } catch (DateTimeParseException e) {
                    throw new BizException("「" + field.getFieldLabel() + "」必须是合法日期（yyyy-MM-dd）");
                }
            } else if ("select".equals(field.getFieldType())) {
                List<String> options = parseOptions(field.getOptionsJson());
                if (!options.contains(value)) {
                    throw new BizException("「" + field.getFieldLabel() + "」必须从选项中选择");
                }
            }
            if (value.length() > 200) {
                throw new BizException("「" + field.getFieldLabel() + "」不能超过 200 个字符");
            }
            values.put(field.getFieldCode(), value);
            }
            if (values.isEmpty()) {
            return null;
            }
            try {
            return objectMapper.writeValueAsString(values);
            } catch (Exception e) {
            throw new BizException("自定义字段保存失败，请重试");
            }
            }

            /** 解析下拉字段的 options_json；为空或非法时返回空列表（历史数据兼容） */
            private List<String> parseOptions(String optionsJson) {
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

    /** 详情展示：按字段顺序拼出「名称 + 值」，隐藏字段不展示 */
    private List<FormValueVO> buildFormValues(Application application, Project project) {
        Map<String, ProjectField> config = projectFieldService.map(project.getId());
        List<FormValueVO> list = new ArrayList<>();
        addFormValue(list, config, "reason", application.getReason());
        addFormValue(list, config, "gpa", application.getGpa() == null ? null
                : application.getGpa().stripTrailingZeros().toPlainString());
        addFormValue(list, config, "rank", application.getRankNo() == null ? null
                : String.valueOf(application.getRankNo()));
        if (project.getRequirePoverty() != null && project.getRequirePoverty() == 1) {
            list.add(new FormValueVO("difficulty", "困难等级",
                    Dicts.difficulty(application.getDifficultyLevel())));
        } else {
            addFormValue(list, config, "difficulty",
                    application.getDifficultyLevel() == null || application.getDifficultyLevel() == 0
                            ? null : Dicts.difficulty(application.getDifficultyLevel()));
        }
        for (ProjectField field : config.values()) {
            if (field.getBuiltin() != null && field.getBuiltin() == 1) {
                continue;
            }
            String value = extraValue(application.getExtraJson(), field.getFieldCode());
            if (StringUtils.hasText(value)) {
                list.add(new FormValueVO(field.getFieldCode(), field.getFieldLabel(), value));
            }
        }
        return list;
    }

    private void addFormValue(List<FormValueVO> list, Map<String, ProjectField> config,
                              String code, String value) {
        ProjectField field = config.get(code);
        if (field != null && field.getMode() != null && field.getMode() == 0) {
            return;
        }
        if (StringUtils.hasText(value)) {
            String label = field == null ? code : field.getFieldLabel();
            list.add(new FormValueVO(code, label, value));
        }
    }

    private String extraValue(String extraJson, String code) {
        if (!StringUtils.hasText(extraJson)) {
            return null;
        }
        try {
            Map<?, ?> map = objectMapper.readValue(extraJson, Map.class);
            Object value = map.get(code);
            return value == null ? null : String.valueOf(value);
        } catch (Exception e) {
            return null;
        }
    }

    /** 校验后的表单值 */
    private static class FormValues {
        private final String reason;
        private final BigDecimal gpa;
        private final Integer rankNo;
        private final int difficultyLevel;
        private final String materialPath;
        private final String extraJson;

        FormValues(String reason, BigDecimal gpa, Integer rankNo, int difficultyLevel,
                   String materialPath, String extraJson) {
            this.reason = reason;
            this.gpa = gpa;
            this.rankNo = rankNo;
            this.difficultyLevel = difficultyLevel;
            this.materialPath = materialPath;
            this.extraJson = extraJson;
        }
    }

    private List<Long> studentIdsOfClass(String className) {
        return userMapper.selectList(Wrappers.<User>lambdaQuery()
                        .eq(User::getClassName, className)
                        .eq(User::getRole, Roles.STUDENT)
                        .select(User::getId))
                .stream().map(User::getId).toList();
    }

    private List<Long> studentIdsOfClasses(List<String> classNames) {
        if (classNames == null || classNames.isEmpty()) {
            return List.of();
        }
        return userMapper.selectList(Wrappers.<User>lambdaQuery()
                        .in(User::getClassName, classNames)
                        .eq(User::getRole, Roles.STUDENT)
                        .select(User::getId))
                .stream().map(User::getId).toList();
    }

    /** 批量补全 student / project 信息，避免 N+1 查询 */
    private List<ApplicationVO> assemble(List<Application> list) {
        if (list == null || list.isEmpty()) {
            return List.of();
        }
        Set<Long> studentIds = list.stream().map(Application::getStudentId).collect(Collectors.toSet());
        Set<Long> projectIds = list.stream().map(Application::getProjectId).collect(Collectors.toSet());

        Map<Long, User> students = userMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        Map<Long, Project> projects = projectMapper.selectBatchIds(projectIds).stream()
                .collect(Collectors.toMap(Project::getId, p -> p));

        List<ApplicationVO> result = new ArrayList<>(list.size());
        for (Application application : list) {
            result.add(toVO(application,
                    projects.get(application.getProjectId()),
                    students.get(application.getStudentId())));
        }
        return result;
    }

    private static ApplicationVO toVO(Application application, Project project, User student) {
        ApplicationVO vo = new ApplicationVO();
        vo.setId(application.getId());
        vo.setProjectId(application.getProjectId());
        vo.setProjectName(project == null ? "" : project.getName());
        vo.setProjectType(project == null ? 0 : project.getProjectType());
        vo.setStudentId(application.getStudentId());
        vo.setStudentNo(student == null ? "" : student.getStudentNo());
        vo.setRealName(student == null ? "" : student.getRealName());
        vo.setClassName(student == null ? "" : student.getClassName());
        vo.setReason(application.getReason());
        vo.setGpa(application.getGpa());
        vo.setRankNo(application.getRankNo());
        vo.setDifficultyLevel(application.getDifficultyLevel());
        vo.setDifficultyText(Dicts.difficulty(application.getDifficultyLevel()));
        vo.setMaterialPath(application.getMaterialPath());
        vo.setMaterialPaths(StringUtils.hasText(application.getMaterialPath())
                ? List.of(application.getMaterialPath().split(","))
                : List.of());
        vo.setFinalLevel(application.getFinalLevel());
        vo.setFinalLevelText(Dicts.difficulty(application.getFinalLevel()));
        vo.setAutoReviewStatus(application.getAutoReviewStatus() == null
                ? 0 : application.getAutoReviewStatus());
        vo.setAutoReviewStatusText(Dicts.autoReviewStatus(application.getAutoReviewStatus()));
        vo.setAutoReviewReason(application.getAutoReviewReason());
        vo.setAutoReviewedAt(application.getAutoReviewedAt());
        vo.setStatus(application.getStatus());
        vo.setStatusText(Dicts.applicationStatus(application.getStatus()));
        vo.setRejectReason(application.getRejectReason());
        vo.setCreatedAt(application.getCreatedAt());
        return vo;
    }
}
