package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Dicts;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.NoticeCreateRequest;
import com.example.scholarship.dto.NoticeItemVO;
import com.example.scholarship.dto.NoticeVO;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.Holiday;
import com.example.scholarship.entity.Notice;
import com.example.scholarship.entity.Objection;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ApplicationMapper;
import com.example.scholarship.mapper.HolidayMapper;
import com.example.scholarship.mapper.NoticeMapper;
import com.example.scholarship.mapper.ObjectionMapper;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.NoticeService;
import com.example.scholarship.service.NotificationService;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.PovertyService;
import com.example.scholarship.util.MaskUtil;
import com.example.scholarship.util.WorkdayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 公示批次业务实现。
 * 规则：项目级批次，一个项目同时只允许一个进行中的公示；
 *      结束日期 = 开始日期次日起累计 5 个工作日（跳过周末与 holiday 表）；
 *      列表按 R8 排序且脱敏（姓名 李**、学号后 4 位）。
 */
@Service
public class NoticeServiceImpl implements NoticeService {

    private static final Logger log = LoggerFactory.getLogger(NoticeServiceImpl.class);
    private static final int PUBLICITY_WORKDAYS = 5;
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final NoticeMapper noticeMapper;
    private final ObjectionMapper objectionMapper;
    private final ApplicationMapper applicationMapper;
    private final ProjectMapper projectMapper;
    private final UserMapper userMapper;
    private final HolidayMapper holidayMapper;
    private final OperationLogService operationLogService;
    private final PovertyService povertyService;
    private final NotificationService notificationService;

    public NoticeServiceImpl(NoticeMapper noticeMapper, ObjectionMapper objectionMapper,
                             ApplicationMapper applicationMapper, ProjectMapper projectMapper,
                             UserMapper userMapper, HolidayMapper holidayMapper,
                             OperationLogService operationLogService, PovertyService povertyService,
                             NotificationService notificationService) {
        this.noticeMapper = noticeMapper;
        this.objectionMapper = objectionMapper;
        this.applicationMapper = applicationMapper;
        this.projectMapper = projectMapper;
        this.userMapper = userMapper;
        this.holidayMapper = holidayMapper;
        this.operationLogService = operationLogService;
        this.povertyService = povertyService;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public NoticeVO create(NoticeCreateRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);

        Project project = projectMapper.selectById(request.getProjectId());
        if (project == null) {
            throw new BizException("评审项目不存在");
        }
        if (project.getNeedPublicity() != null && project.getNeedPublicity() == 0) {
            throw new BizException("该项目设置为不需要公示，审核通过后直接生效");
        }
        Long active = noticeMapper.selectCount(Wrappers.<Notice>lambdaQuery()
                .eq(Notice::getProjectId, project.getId())
                .eq(Notice::getStatus, 0));
        if (active != null && active > 0) {
            throw new BizException("该项目已有进行中的公示，请先结束");
        }

        List<Application> approved = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getProjectId, project.getId())
                .eq(Application::getStatus, 4));
        if (approved.isEmpty()) {
            throw new BizException("该项目没有已通过的申请，无法发起公示");
        }

        LocalDate start = request.getStartDate() == null ? LocalDate.now(ZONE) : request.getStartDate();
        LocalDate holidayFrom = start.plusDays(1);
        LocalDate holidayTo = start.plusDays(90);
        Set<LocalDate> holidays = holidayMapper.selectList(Wrappers.<Holiday>lambdaQuery()
                        .between(Holiday::getHolidayDate, holidayFrom, holidayTo))
                .stream().map(Holiday::getHolidayDate).collect(Collectors.toSet());
        int publicityDays = project.getPublicityDays() == null ? PUBLICITY_WORKDAYS : project.getPublicityDays();
        LocalDate end = WorkdayUtil.endDate(start, publicityDays, holidays);

        Notice notice = new Notice();
        notice.setProjectId(project.getId());
        notice.setStartDate(start);
        notice.setEndDate(end);
        notice.setStatus(0);
        noticeMapper.insert(notice);

        applicationMapper.update(null, Wrappers.<Application>lambdaUpdate()
                .eq(Application::getProjectId, project.getId())
                .eq(Application::getStatus, 4)
                .set(Application::getStatus, 3)
                .set(Application::getNoticeId, notice.getId()));

        String range = "公示期 " + start + " 至 " + end;
        operationLogService.record("发起公示", "NOTICE", notice.getId(), null, 0, range);
        for (Application application : approved) {
            operationLogService.record("发起公示", "APPLICATION", application.getId(), 4, 3,
                    "批次 #" + notice.getId());
        }
        try {
            List<Long> studentIds = approved.stream().map(Application::getStudentId).toList();
            notificationService.sendToUsers(studentIds, "NOTICE_START", "公示开始",
                    "「" + project.getName() + "」已开始公示，可在公示公告查看，公示期 " + start + " 至 " + end,
                    "NOTICE", notice.getId());
        } catch (Exception e) {
            log.warn("发起公示通知发送失败: {}", e.getMessage());
        }

        return toVO(noticeMapper.selectById(notice.getId()), true);
    }

    @Override
    public List<NoticeVO> list(Long projectId) {
        if (UserContext.getUserId() == null) {
            throw new BizException(401, "未登录，请先登录");
        }
        List<Notice> notices = noticeMapper.selectList(Wrappers.<Notice>lambdaQuery()
                .eq(projectId != null, Notice::getProjectId, projectId)
                .orderByDesc(Notice::getCreatedAt));
        return notices.stream().map(n -> toVO(n, true)).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int close(Long id) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        Notice notice = noticeMapper.selectById(id);
        if (notice == null) {
            throw new BizException("公示批次不存在");
        }
        if (notice.getStatus() != null && notice.getStatus() == 1) {
            throw new BizException("该公示已结束");
        }

        Long pending = countPendingObjections(id);
        if (pending > 0) {
            throw new BizException("存在 " + pending + " 条待处理申诉，不能结束公示");
        }
        return doClose(notice, "结束公示");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int autoCloseExpired() {
        LocalDate today = LocalDate.now(ZONE);
        List<Notice> expired = noticeMapper.selectList(Wrappers.<Notice>lambdaQuery()
                .eq(Notice::getStatus, 0)
                .lt(Notice::getEndDate, today));
        int closed = 0;
        for (Notice notice : expired) {
            // 有待处理申诉的批次不自动结束，避免把申诉“关”在公示期之外
            if (countPendingObjections(notice.getId()) > 0) {
                continue;
            }
            doClose(notice, "自动结束公示");
            closed++;
        }
        return closed;
    }

    /** 待处理申诉条数：按该公示批次下的申请统计 */
    private Long countPendingObjections(Long noticeId) {
        List<Long> applicationIds = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                        .eq(Application::getNoticeId, noticeId)
                        .eq(Application::getStatus, 3)
                        .select(Application::getId))
                .stream().map(Application::getId).toList();
        if (applicationIds.isEmpty()) {
            return 0L;
        }
        Long pending = objectionMapper.selectCount(Wrappers.<Objection>lambdaQuery()
                .in(Objection::getApplicationId, applicationIds)
                .eq(Objection::getStatus, 0));
        return pending == null ? 0L : pending;
    }

    /** 真正结束公示：3→4、批次置已结束、写日志；建档项目写认定结果 */
    private int doClose(Notice notice, String action) {
        List<Application> toClose = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getNoticeId, notice.getId())
                .eq(Application::getStatus, 3));

        int updated = applicationMapper.update(null, Wrappers.<Application>lambdaUpdate()
                .eq(Application::getNoticeId, notice.getId())
                .eq(Application::getStatus, 3)
                .set(Application::getStatus, 4));

        notice.setStatus(1);
        noticeMapper.updateById(notice);
        operationLogService.record(action, "NOTICE", notice.getId(), 0, 1, null);
        for (Application application : toClose) {
            operationLogService.record(action, "APPLICATION", application.getId(), 3, 4, null);
            // 建档项目公示结束即认定生效；奖学金项目不走这里
            Project project = projectMapper.selectById(application.getProjectId());
            if (project != null && project.getProjectType() != null && project.getProjectType() == 1) {
                povertyService.certify(application, project);
            }
            try {
                String projectName = project == null ? "评审项目" : project.getName();
                notificationService.send(application.getStudentId(), "NOTICE_END", "公示结束",
                        "「" + projectName + "」公示已结束，结果已确定", "NOTICE", notice.getId());
            } catch (Exception e) {
                log.warn("结束公示通知发送失败: {}", e.getMessage());
            }
        }
        return updated;
    }

    // ------------------------------------------------------------------ 内部方法

    private NoticeVO toVO(Notice notice, boolean withItems) {
        NoticeVO vo = new NoticeVO();
        vo.setId(notice.getId());
        vo.setProjectId(notice.getProjectId());
        Project project = projectMapper.selectById(notice.getProjectId());
        vo.setProjectName(project == null ? "" : project.getName());
        vo.setStartDate(notice.getStartDate());
        vo.setEndDate(notice.getEndDate());
        vo.setStatus(notice.getStatus());
        vo.setStatusText(Dicts.noticeStatus(notice.getStatus()));
        vo.setCreatedAt(notice.getCreatedAt());
        vo.setItems(withItems ? items(notice.getId()) : List.of());
        vo.setTotal(vo.getItems().size());
        return vo;
    }

    private List<NoticeItemVO> items(Long noticeId) {
        List<Application> applications = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getNoticeId, noticeId));
        if (applications.isEmpty()) {
            return List.of();
        }
        Set<Long> studentIds = applications.stream().map(Application::getStudentId).collect(Collectors.toSet());
        Map<Long, User> students = userMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        boolean isStudent = UserContext.getRole() != null && UserContext.getRole() == Roles.STUDENT;
        Long me = UserContext.getUserId();

        // R8：最终认定等级 A→B→C（未认定最后） → 学号升序
        Comparator<Application> order = Comparator
                .comparingInt((Application a) -> Dicts.difficultyRank(a.getFinalLevel()))
                .thenComparing(a -> {
                    User u = students.get(a.getStudentId());
                    return u == null || u.getStudentNo() == null ? "" : u.getStudentNo();
                });

        return applications.stream().sorted(order).map(a -> {
            User student = students.get(a.getStudentId());
            NoticeItemVO item = new NoticeItemVO();
            item.setApplicationId(a.getId());
            item.setRealName(student == null ? "" : student.getRealName());
            item.setStudentNo(MaskUtil.studentNo(student == null ? null : student.getStudentNo()));
            item.setClassName(student == null ? "" : student.getClassName());
            item.setFinalLevel(a.getFinalLevel());
            item.setFinalLevelText(Dicts.difficulty(a.getFinalLevel()));
            item.setStatus(a.getStatus());
            item.setStatusText(Dicts.applicationStatus(a.getStatus()));
            item.setMine(isStudent && me != null && me.equals(a.getStudentId()));
            return item;
        }).toList();
    }
}
