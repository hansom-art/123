package com.example.scholarship.service;

import com.example.scholarship.dto.ApplicationVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

/**
 * 材料文件业务：本地存储 + 鉴权下载（不暴露静态目录）
 */
public interface FileService {

    /** 学生上传证明材料，返回相对路径（供提交申请时带上） */
    String upload(MultipartFile file);

    /** 按申请的材料列表下载第 index 个（从 0 开始），调用前已完成权限校验 */
    void download(ApplicationVO application, int index, HttpServletResponse response);

    /** 将申请的全部材料流式打包为 ZIP；无材料时抛 400 业务异常 */
    void zipMaterials(ApplicationVO application, HttpServletResponse response);
}
