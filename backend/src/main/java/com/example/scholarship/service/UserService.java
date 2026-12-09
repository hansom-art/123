package com.example.scholarship.service;

import com.example.scholarship.dto.ImportResultVO;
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
}
