package com.example.scholarship.service;

import com.example.scholarship.dto.ClassVO;
import com.example.scholarship.dto.DepartmentVO;
import com.example.scholarship.dto.OrgSaveRequest;

import java.util.List;

/**
 * 组织架构（系 → 班）业务：管理员维护，登录用户可读
 */
public interface OrgService {

    List<DepartmentVO> departments();

    DepartmentVO createDepartment(OrgSaveRequest request);

    DepartmentVO renameDepartment(Long id, OrgSaveRequest request);

    List<ClassVO> classes(Long departmentId);

    ClassVO createClass(OrgSaveRequest request);

    ClassVO updateClass(Long id, OrgSaveRequest request);

    /** 删除空班级：班内必须没有学生；物理删除，释放班级名唯一键 */
    void deleteClass(Long id);

    /** 删除空系：系下必须没有班级、没有名额、没有辅导员；物理删除 */
    void deleteDepartment(Long id);

    // ---------------- 内部查询：权限过滤用 ----------------

    /** 班级所属系；班级未登记返回 null */
    Long departmentOfClass(String className);

    /** 某系下的全部班级名 */
    List<String> classNamesOfDepartment(Long departmentId);

    /** 学生所属系；学生未登记班级或班级未挂系返回 null */
    Long departmentOfStudent(Long studentId);

    /** 系名称；不存在返回空串 */
    String departmentName(Long departmentId);
}
