package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Dicts;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ObjectionCreateRequest;
import com.example.scholarship.dto.ObjectionHandleRequest;
import com.example.scholarship.dto.ObjectionVO;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.Notice;
import com.example.scholarship.entity.Objection;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.Quota;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ApplicationMapper;
import com.example.scholarship.mapper.NoticeMapper;
import com.example.scholarship.mapper.ObjectionMapper;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.QuotaMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.ObjectionService;
import com.example.scholarship.service.NotificationService;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.OrgService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 申诉业务实现。
 * 规则：仅公示期内、本人公示中的申请可提；同一申请只能有一条待处理申诉；
 *      仅学生所在系辅导员（role=2）可查看与处理，跨系 403；管理员不再处理申诉；
 *      处理结果 1 维持原判（申请不变）/ 2 改判（3→5 驳回、回退名额、意见写入 reject_reason）。
 */
@Service
public class ObjectionServiceImpl implements ObjectionService {

    private static final Logger log = LoggerFactory.getLogger(ObjectionServiceImpl.class);
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final ObjectionMapper objectionMapper;
    private final ApplicationMapper applicationMapper;
    private final NoticeMapper noticeMapper;
    private final ProjectMapper projectMapper;
    private final UserMapper userMapper;
    private final QuotaMapper quotaMapper;
    private final OperationLogService operationLogService;
    private final OrgService orgService;
    private final NotificationService notificationService;

    public ObjectionServiceImpl(ObjectionMapper objectionMapper, ApplicationMapper applicationMapper,
                                NoticeMapper noticeMapper, ProjectMapper projectMapper,
                                UserMapper userMapper, QuotaMapper quotaMapper,
                                OperationLogService operationLogService, OrgService orgService,
                                NotificationService notificationService) {
        this.orgService = orgService;
        this.objectionMapper = objectionMapper;
        this.applicationMapper = applicationMapper;
        this.noticeMapper = noticeMapper;
        this.projectMapper = projectMapper;
        this.userMapper = userMapper;
        this.quotaMapper = quotaMapper;
        this.operationLogService = operationLogService;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ObjectionVO create(ObjectionCreateRequest request) {
        Roles.check(UserContext.getRole(), Roles.STUDENT);
        Long me = UserContext.getUserId();

        Application application = applicationMapper.selectById(request.getApplicationId());
        if (application == null) {
            throw new BizException("申请不存在");
        }
        if (!application.getStudentId().equals(me)) {
            throw new BizException(403, "只能对本人的申请提出申诉");
        }
        if (application.getStatus() == null || application.getStatus() != 3) {
            throw new BizException("申请当前状态为「" + Dicts.applicationStatus(application.getStatus())
                    + "」，只有「公示中」可以提申诉");
        }
        Notice notice = application.getNoticeId() == null ? null
                : noticeMapper.selectById(application.getNoticeId());
        if (notice == null) {
            throw new BizException("该申请未进入公示批次");
        }
        if (notice.getStatus() != null && notice.getStatus() == 1) {
            throw new BizException("公示已结束，不能提申诉");
        }
        LocalDate today = LocalDate.now(ZONE);
        if (notice.getStartDate() != null && today.isBefore(notice.getStartDate())) {
            throw new BizException("公示尚未开始");
        }
        if (notice.getEndDate() != null && today.isAfter(notice.getEndDate())) {
            throw new BizException("公示已结束，不能提申诉");
        }

        Long pending = objectionMapper.selectCount(Wrappers.<Objection>lambdaQuery()
                .eq(Objection::getApplicationId, application.getId())
                .eq(Objection::getStatus, 0));
        if (pending != null && pending > 0) {
            throw new BizException("该申请已有待处理申诉，请等待处理结果");
        }

        Objection objection = new Objection();
        objection.setApplicationId(application.getId());
        objection.setStudentId(me);
        objection.setContent(request.getContent().trim());
        objection.setStatus(0);
        objectionMapper.insert(objection);

        operationLogService.record("提交申诉", "OBJECTION", objection.getId(), null, 0,
                request.getContent().trim());
        notifyCounselors(application, objection, request.getContent().trim());
        return toVO(objectionMapper.selectById(objection.getId()));
    }

    @Override
    public List<ObjectionVO> list(Integer status) {
        User counselor = requireCounselor();
        Long deptId = counselor.getDepartmentId();
        List<Objection> objections = objectionMapper.selectList(Wrappers.<Objection>lambdaQuery()
                .eq(status != null, Objection::getStatus, status)
                .orderByDesc(Objection::getCreatedAt));
        return objections.stream()
                .filter(o -> deptId.equals(orgService.departmentOfStudent(o.getStudentId())))
                .map(this::toVO)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ObjectionVO handle(Long id, ObjectionHandleRequest request) {
        User counselor = requireCounselor();
        Objection objection = objectionMapper.selectById(id);
        if (objection == null) {
            throw new BizException("申诉不存在");
        }
        Application application = applicationMapper.selectById(objection.getApplicationId());
        if (application == null) {
            throw new BizException("申诉对应的申请不存在");
        }
        Long studentDept = orgService.departmentOfStudent(application.getStudentId());
        if (studentDept == null) {
            throw new BizException("该学生所在班级未挂系，请联系管理员维护组织架构");
        }
        if (!counselor.getDepartmentId().equals(studentDept)) {
            throw new BizException(403, "只能处理本系学生的申诉");
        }
        if (objection.getStatus() == null || objection.getStatus() != 0) {
            throw new BizException("该申诉已处理，不能重复处理");
        }

        int result = request.getResult();
        String opinion = request.getOpinion().trim();

        if (result == 2) {
            if (application.getStatus() == null || application.getStatus() != 3) {
                throw new BizException("申请当前状态为「" + Dicts.applicationStatus(application.getStatus())
                        + "」，不能改判");
            }
            // 改判：3 → 5 驳回，释放唯一性并回退名额
            applicationMapper.update(null, Wrappers.<Application>lambdaUpdate()
                    .eq(Application::getId, application.getId())
                    .eq(Application::getStatus, 3)
                    .set(Application::getStatus, 5)
                    .set(Application::getActiveFlag, null)
                    .set(Application::getRejectReason, opinion));
            releaseQuota(application);
        }

        objection.setStatus(result);
        objection.setHandleOpinion(opinion);
        objection.setHandledAt(LocalDateTime.now(ZONE));
        objectionMapper.updateById(objection);

        operationLogService.record(result == 2 ? "处理申诉-改判" : "处理申诉-维持原判",
                "OBJECTION", id, 0, result, opinion);
        if (result == 2) {
            operationLogService.record("申诉改判", "APPLICATION", objection.getApplicationId(), 3, 5, opinion);
        }
        try {
            String content = result == 2
                    ? "你的申诉已改判：申请被驳回并回退名额；处理意见：" + opinion
                    : "你的申诉已处理：维持原判；处理意见：" + opinion;
            notificationService.send(objection.getStudentId(), "OBJECTION_HANDLED", "申诉处理结果",
                    content, "OBJECTION", objection.getId());
        } catch (Exception e) {
            log.warn("申诉处理通知发送失败: {}", e.getMessage());
        }

        return toVO(objectionMapper.selectById(id));
    }

    // ------------------------------------------------------------------ 站内通知（失败不影响主业务）

    /** 学生提交申诉后通知学生所在系全部未停用辅导员（role=2） */
    private void notifyCounselors(Application application, Objection objection, String content) {
        try {
            Long deptId = orgService.departmentOfStudent(application.getStudentId());
            if (deptId == null) {
                return;
            }
            List<User> counselors = userMapper.selectList(Wrappers.<User>lambdaQuery()
                    .eq(User::getRole, Roles.COUNSELOR));
            if (counselors == null || counselors.isEmpty()) {
                return;
            }
            List<Long> ids = counselors.stream()
                    .filter(u -> deptId.equals(u.getDepartmentId()))
                    .filter(u -> u.getStatus() == null || u.getStatus() != 1)
                    .map(User::getId)
                    .toList();
            if (ids.isEmpty()) {
                return;
            }
            Project project = projectMapper.selectById(application.getProjectId());
            String projectName = project == null ? "评审项目" : project.getName();
            UserContext.LoginUser login = UserContext.get();
            String studentName = login == null ? "学生" : login.realName();
            notificationService.sendToUsers(ids, "OBJECTION_SUBMITTED", "新的申诉待处理",
                    "学生 " + studentName + " 对「" + projectName + "」提出申诉：" + content,
                    "OBJECTION", objection.getId());
        } catch (Exception e) {
            log.warn("提交申诉通知发送失败: {}", e.getMessage());
        }
    }

    // ------------------------------------------------------------------ 内部方法

    /** 当前登录辅导员（role=2）且必须已绑定系；管理员/学生 403 */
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

    /** 改判回退名额：按学生所在系回退，条件更新 used_num > 0 才 -1 */
    private void releaseQuota(Application application) {
        Long departmentId = orgService.departmentOfStudent(application.getStudentId());
        if (departmentId == null) {
            return;
        }
        Quota quota = quotaMapper.selectOne(Wrappers.<Quota>lambdaQuery()
                .eq(Quota::getProjectId, application.getProjectId())
                .eq(Quota::getDepartmentId, departmentId));
        if (quota == null) {
            return;
        }
        quotaMapper.update(null, Wrappers.<Quota>lambdaUpdate()
                .eq(Quota::getId, quota.getId())
                .gt(Quota::getUsedNum, 0)
                .setSql("used_num = used_num - 1"));
    }

    private ObjectionVO toVO(Objection objection) {
        ObjectionVO vo = new ObjectionVO();
        vo.setId(objection.getId());
        vo.setApplicationId(objection.getApplicationId());
        vo.setStudentId(objection.getStudentId());
        vo.setContent(objection.getContent());
        vo.setStatus(objection.getStatus());
        vo.setStatusText(Dicts.objectionStatus(objection.getStatus()));
        vo.setHandleOpinion(objection.getHandleOpinion());
        vo.setHandledAt(objection.getHandledAt());
        vo.setCreatedAt(objection.getCreatedAt());

        User student = userMapper.selectById(objection.getStudentId());
        if (student != null) {
            vo.setRealName(student.getRealName());
            vo.setStudentNo(student.getStudentNo());
            vo.setClassName(student.getClassName());
        }
        Application application = applicationMapper.selectById(objection.getApplicationId());
        if (application != null) {
            Project project = projectMapper.selectById(application.getProjectId());
            vo.setProjectName(project == null ? "" : project.getName());
        }
        return vo;
    }
}
