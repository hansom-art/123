package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ClassVO;
import com.example.scholarship.dto.DepartmentVO;
import com.example.scholarship.dto.OrgSaveRequest;
import com.example.scholarship.entity.ClassInfo;
import com.example.scholarship.entity.Department;
import com.example.scholarship.entity.Quota;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ClassInfoMapper;
import com.example.scholarship.mapper.DepartmentMapper;
import com.example.scholarship.mapper.QuotaMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.OrgService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 组织架构实现。
 * 规则：系名称、班级名称各自唯一；班级必须挂在已存在的系下；
 *      系/班的增改只允许管理员，读取放开给登录用户（下拉框要用）。
 */
@Service
public class OrgServiceImpl implements OrgService {

    private final DepartmentMapper departmentMapper;
    private final ClassInfoMapper classInfoMapper;
    private final UserMapper userMapper;
    private final QuotaMapper quotaMapper;
    private final OperationLogService operationLogService;

    public OrgServiceImpl(DepartmentMapper departmentMapper, ClassInfoMapper classInfoMapper,
                          UserMapper userMapper, QuotaMapper quotaMapper,
                          OperationLogService operationLogService) {
        this.departmentMapper = departmentMapper;
        this.classInfoMapper = classInfoMapper;
        this.userMapper = userMapper;
        this.quotaMapper = quotaMapper;
        this.operationLogService = operationLogService;
    }

    @Override
    public List<DepartmentVO> departments() {
        requireLogin();
        return departmentMapper.selectList(Wrappers.<Department>lambdaQuery().orderByAsc(Department::getId))
                .stream().map(dept -> {
                    int classCount = countClasses(dept.getId());
                    int quotaCount = countQuotas(dept.getId());
                    int counselorCount = countCounselors(dept.getId());
                    DepartmentVO vo = new DepartmentVO();
                    vo.setId(dept.getId());
                    vo.setName(dept.getName());
                    vo.setClassCount(classCount);
                    String reason = null;
                    if (classCount > 0) {
                        reason = "系下还有 " + classCount + " 个班级";
                    } else if (quotaCount > 0) {
                        reason = "系下还有 " + quotaCount + " 条名额";
                    } else if (counselorCount > 0) {
                        reason = "系下还有 " + counselorCount + " 名辅导员";
                    }
                    vo.setCanDelete(reason == null);
                    vo.setDeleteBlockReason(reason);
                    return vo;
                }).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DepartmentVO createDepartment(OrgSaveRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        String name = requireName(request.getName());
        Long exists = departmentMapper.selectCount(Wrappers.<Department>lambdaQuery()
                .eq(Department::getName, name));
        if (exists != null && exists > 0) {
            throw new BizException("系「" + name + "」已存在");
        }
        Department department = new Department();
        department.setName(name);
        try {
            departmentMapper.insert(department);
        } catch (DuplicateKeyException e) {
            throw new BizException("系「" + name + "」已存在");
        }
        operationLogService.record("新增系", "DEPARTMENT", department.getId(), null, null, name);
        DepartmentVO vo = new DepartmentVO();
        vo.setId(department.getId());
        vo.setName(department.getName());
        vo.setClassCount(0);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DepartmentVO renameDepartment(Long id, OrgSaveRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        Department department = requireDepartment(id);
        String name = requireName(request.getName());
        Long exists = departmentMapper.selectCount(Wrappers.<Department>lambdaQuery()
                .eq(Department::getName, name)
                .ne(Department::getId, id));
        if (exists != null && exists > 0) {
            throw new BizException("系「" + name + "」已存在");
        }
        department.setName(name);
        departmentMapper.updateById(department);
        operationLogService.record("修改系", "DEPARTMENT", id, null, null, name);
        DepartmentVO vo = new DepartmentVO();
        vo.setId(department.getId());
        vo.setName(department.getName());
        return vo;
    }

    @Override
    public List<ClassVO> classes(Long departmentId) {
        requireLogin();
        return classInfoMapper.selectList(Wrappers.<ClassInfo>lambdaQuery()
                        .eq(departmentId != null, ClassInfo::getDepartmentId, departmentId)
                        .orderByAsc(ClassInfo::getDepartmentId)
                        .orderByAsc(ClassInfo::getClassName))
                .stream().map(this::toClassVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClassVO createClass(OrgSaveRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        String className = requireName(request.getName());
        if (request.getDepartmentId() == null) {
            throw new BizException("所属系不能为空");
        }
        requireDepartment(request.getDepartmentId());
        Long exists = classInfoMapper.selectCount(Wrappers.<ClassInfo>lambdaQuery()
                .eq(ClassInfo::getClassName, className));
        if (exists != null && exists > 0) {
            throw new BizException("班级「" + className + "」已存在");
        }
        ClassInfo info = new ClassInfo();
        info.setClassName(className);
        info.setDepartmentId(request.getDepartmentId());
        try {
            classInfoMapper.insert(info);
        } catch (DuplicateKeyException e) {
            throw new BizException("班级「" + className + "」已存在");
        }
        operationLogService.record("新增班级", "CLASS", info.getId(), null, null,
                className + " → 系 " + request.getDepartmentId());
        return toClassVO(classInfoMapper.selectById(info.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClassVO updateClass(Long id, OrgSaveRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        ClassInfo info = classInfoMapper.selectById(id);
        if (info == null) {
            throw new BizException("班级不存在");
        }
        String className = requireName(request.getName());
        if (request.getDepartmentId() == null) {
            throw new BizException("所属系不能为空");
        }
        requireDepartment(request.getDepartmentId());
        Long exists = classInfoMapper.selectCount(Wrappers.<ClassInfo>lambdaQuery()
                .eq(ClassInfo::getClassName, className)
                .ne(ClassInfo::getId, id));
        if (exists != null && exists > 0) {
            throw new BizException("班级「" + className + "」已存在");
        }
        info.setClassName(className);
        info.setDepartmentId(request.getDepartmentId());
        classInfoMapper.updateById(info);
        operationLogService.record("修改班级", "CLASS", id, null, null,
                className + " → 系 " + request.getDepartmentId());
        return toClassVO(classInfoMapper.selectById(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteClass(Long id) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        ClassInfo info = id == null ? null : classInfoMapper.selectById(id);
        if (info == null) {
            throw new BizException("班级不存在");
        }
        Long students = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getClassName, info.getClassName()));
        if (students != null && students > 0) {
            throw new BizException("班级下还有 " + students + " 名学生，请先转班或删除账号");
        }
        int deleted = classInfoMapper.deletePhysical(id);
        if (deleted == 0) {
            throw new BizException("班级不存在");
        }
        operationLogService.record("删除班级", "CLASS", id, null, null, info.getClassName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDepartment(Long id) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        Department department = id == null ? null : departmentMapper.selectById(id);
        if (department == null) {
            throw new BizException("系不存在");
        }
        int classCount = countClasses(id);
        if (classCount > 0) {
            throw new BizException("系下还有 " + classCount + " 个班级，不能删除");
        }
        int quotaCount = countQuotas(id);
        if (quotaCount > 0) {
            throw new BizException("系下还有 " + quotaCount + " 条名额，不能删除");
        }
        int counselorCount = countCounselors(id);
        if (counselorCount > 0) {
            throw new BizException("系下还有 " + counselorCount + " 名辅导员，不能删除");
        }
        int deleted = departmentMapper.deletePhysical(id);
        if (deleted == 0) {
            throw new BizException("系不存在");
        }
        operationLogService.record("删除系", "DEPARTMENT", id, null, null, department.getName());
    }

    @Override
    public Long departmentOfClass(String className) {
        if (!StringUtils.hasText(className)) {
            return null;
        }
        ClassInfo info = classInfoMapper.selectOne(Wrappers.<ClassInfo>lambdaQuery()
                .eq(ClassInfo::getClassName, className.trim()));
        return info == null ? null : info.getDepartmentId();
    }

    @Override
    public List<String> classNamesOfDepartment(Long departmentId) {
        if (departmentId == null) {
            return List.of();
        }
        return classInfoMapper.selectList(Wrappers.<ClassInfo>lambdaQuery()
                        .eq(ClassInfo::getDepartmentId, departmentId)
                        .select(ClassInfo::getClassName))
                .stream().map(ClassInfo::getClassName).toList();
    }

    @Override
    public Long departmentOfStudent(Long studentId) {
        if (studentId == null) {
            return null;
        }
        User student = userMapper.selectById(studentId);
        if (student == null) {
            return null;
        }
        return departmentOfClass(student.getClassName());
    }

    @Override
    public String departmentName(Long departmentId) {
        if (departmentId == null) {
            return "";
        }
        Department department = departmentMapper.selectById(departmentId);
        return department == null ? "" : department.getName();
    }

    // ------------------------------------------------------------------ 内部方法

    private void requireLogin() {
        if (UserContext.getUserId() == null) {
            throw new BizException(401, "未登录，请先登录");
        }
    }

    private Department requireDepartment(Long id) {
        Department department = id == null ? null : departmentMapper.selectById(id);
        if (department == null) {
            throw new BizException("系不存在");
        }
        return department;
    }

    private String requireName(String name) {
        if (!StringUtils.hasText(name)) {
            throw new BizException("名称不能为空");
        }
        return name.trim();
    }

    private int countClasses(Long departmentId) {
        Long count = classInfoMapper.selectCount(Wrappers.<ClassInfo>lambdaQuery()
                .eq(ClassInfo::getDepartmentId, departmentId));
        return count == null ? 0 : count.intValue();
    }

    private int countQuotas(Long departmentId) {
        Long count = quotaMapper.selectCount(Wrappers.<Quota>lambdaQuery()
                .eq(Quota::getDepartmentId, departmentId));
        return count == null ? 0 : count.intValue();
    }

    private int countCounselors(Long departmentId) {
        Long count = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getDepartmentId, departmentId)
                .eq(User::getRole, Roles.COUNSELOR));
        return count == null ? 0 : count.intValue();
    }

    private ClassVO toClassVO(ClassInfo info) {
        ClassVO vo = new ClassVO();
        vo.setId(info.getId());
        vo.setClassName(info.getClassName());
        vo.setDepartmentId(info.getDepartmentId());
        vo.setDepartmentName(departmentName(info.getDepartmentId()));
        Long students = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getClassName, info.getClassName())
                .eq(User::getRole, Roles.STUDENT));
        vo.setStudentCount(students == null ? 0 : students.intValue());
        return vo;
    }
}
