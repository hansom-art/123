package com.example.scholarship.service;

import com.example.scholarship.common.PageResult;
import com.example.scholarship.dto.BatchResetPasswordRequest;
import com.example.scholarship.dto.BatchResetResultVO;
import com.example.scholarship.dto.BatchStatusRequest;
import com.example.scholarship.dto.BatchStatusResultVO;
import com.example.scholarship.dto.ImportResultVO;
import com.example.scholarship.dto.ResetPasswordRequest;
import com.example.scholarship.dto.UserClassRequest;
import com.example.scholarship.dto.UserStatusRequest;
import com.example.scholarship.dto.UserVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户导入（2026-11-30）：只导学生，账号 = 学号，默认密码 123456。
 */
public interface UserService {

    /** 下载学生名单导入模板（只有表头） */
    void writeImportTemplate(HttpServletResponse response);

    /** 逐行导入学生名单，允许部分成功；已存在的账号跳过 */
    ImportResultVO importStudents(MultipartFile file);

    /** 管理员查询学生/辅导员账号；辅导员只能查本系学生（role=0），角色/范围越权 403 */
    PageResult<UserVO> pageAccounts(String keyword, String className, Integer status,
                                    Integer role, long page, long size);

    /** 学生转班：只改当前班级归属，历史申请不迁移 */
    UserVO transferClass(Long id, UserClassRequest request);

    /** 停用/启用学生账号：0 正常，1 停用 */
    UserVO updateStatus(Long id, UserStatusRequest request);

    /** 删除学生：仅允许无申请/异议/认定记录的错误账号；有历史数据返回 400 */
    void deleteStudent(Long id);

    /** 重置密码：管理员可重置学生/辅导员；辅导员只能重置本系学生；newPassword 留空=123456 */
    UserVO resetPassword(Long id, ResetPasswordRequest request);

    /** 按班级批量重置学生密码为默认 123456：管理员任意班，辅导员只能本系班 */
    BatchResetResultVO resetPasswordBatch(BatchResetPasswordRequest request);

    /** 按班级批量停用/启用学生（仅管理员）：status 0 启用 1 停用 */
    BatchStatusResultVO batchUpdateStatus(BatchStatusRequest request);

    /** 解锁被登录失败锁定的账号（仅管理员），清零失败次数并解除锁定 */
    UserVO unlockAccount(Long id);
}
