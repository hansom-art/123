package com.example.scholarship.service.impl;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ApplicationVO;
import com.example.scholarship.service.FileService;
import com.example.scholarship.util.MaskUtil;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 材料文件实现。
 * 规则：白名单 pdf/doc/docx/jpg/jpeg/png；≤10MB；落盘名不含原始文件名；
 *      下载只按库里的相对路径取文件，绝不接受前端传路径。
 */
@Service
public class FileServiceImpl implements FileService {

    private static final Set<String> ALLOWED_EXT =
            Set.of("pdf", "doc", "docx", "jpg", "jpeg", "png");
    private static final long MAX_SIZE = 10L * 1024 * 1024;
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyyMM");

    private final Path baseDir;

    public FileServiceImpl(@Value("${app.upload-dir:uploads}") String uploadDir) {
        this.baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public String upload(MultipartFile file) {
        Roles.check(UserContext.getRole(), Roles.STUDENT);
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要上传的文件");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException("单个文件不能超过 10MB");
        }

        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = StringUtils.getFilenameExtension(original);
        if (!StringUtils.hasText(ext)) {
            throw new BizException("文件必须带扩展名（pdf/doc/docx/jpg/jpeg/png）");
        }
        ext = ext.toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException("只支持 pdf / doc / docx / jpg / jpeg / png 格式");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        boolean typeOk = contentType.startsWith("application/pdf")
                || contentType.startsWith("application/msword")
                || contentType.startsWith("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                || contentType.startsWith("image/jpeg")
                || contentType.startsWith("image/png");
        if (!typeOk) {
            throw new BizException("文件类型校验未通过，请上传 pdf / Word / 图片");
        }
        if (!magicMatches(file, ext)) {
            throw new BizException("文件内容与扩展名不匹配，请上传真实的 pdf / Word / 图片 文件");
        }

        String month = LocalDate.now().format(MONTH_FMT);
        String name = UserContext.getUserId() + "_" + System.currentTimeMillis() + "_"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 12) + "." + ext;
        try {
            Path dir = baseDir.resolve(month);
            Files.createDirectories(dir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new BizException(500, "材料保存失败，请稍后重试");
        }
        return month + "/" + name;
    }

    @Override
    public void download(ApplicationVO application, int index, HttpServletResponse response) {
        List<String> paths = application.getMaterialPaths();
        if (paths == null || paths.isEmpty()) {
            throw new BizException("该申请没有上传材料");
        }
        if (index < 0 || index >= paths.size()) {
            throw new BizException("材料序号超出范围");
        }

        String relative = paths.get(index);
        Path target = baseDir.resolve(relative).normalize();
        // 防路径穿越：解析后必须仍在 baseDir 之内
        if (!target.startsWith(baseDir)) {
            throw new BizException(403, "非法的材料路径");
        }
        if (!Files.exists(target)) {
            throw new BizException(404, "材料文件已丢失，请联系管理员");
        }

        String ext = StringUtils.getFilenameExtension(target.getFileName().toString());
        String downloadName = application.getRealName() + "_"
                + MaskUtil.studentNoForFile(application.getStudentNo()) + "_"
                + (index + 1) + (StringUtils.hasText(ext) ? "." + ext : "");
        try {
            String encoded = URLEncoder.encode(downloadName, StandardCharsets.UTF_8).replace("+", "%20");
            response.setContentType(contentTypeOf(ext));
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
            response.setContentLengthLong(Files.size(target));
            Files.copy(target, response.getOutputStream());
            response.flushBuffer();
        } catch (IOException e) {
            throw new BizException(500, "材料下载失败，请稍后重试");
        }
    }

    @Override
    public void zipMaterials(ApplicationVO application, HttpServletResponse response) {
        List<String> paths = application == null ? null : application.getMaterialPaths();
        if (paths == null || paths.isEmpty()) {
            throw new BizException("该申请没有上传材料");
        }
        // 先校验全部路径，避免写出响应头后才发现错误
        List<Path> targets = new ArrayList<>(paths.size());
        for (String relative : paths) {
            Path target = baseDir.resolve(relative).normalize();
            if (!target.startsWith(baseDir)) {
                throw new BizException(403, "非法的材料路径");
            }
            if (!Files.exists(target)) {
                throw new BizException(404, "材料文件已丢失，请联系管理员");
            }
            targets.add(target);
        }

        String safeStudentNo = MaskUtil.studentNoForFile(application.getStudentNo());
        String zipName = application.getRealName() + "_" + safeStudentNo + "_材料.zip";
        try {
            String encoded = URLEncoder.encode(zipName, StandardCharsets.UTF_8).replace("+", "%20");
            response.setContentType("application/zip");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
            try (ZipOutputStream zos = new ZipOutputStream(response.getOutputStream(), StandardCharsets.UTF_8)) {
                byte[] buffer = new byte[8192];
                for (int i = 0; i < targets.size(); i++) {
                    Path target = targets.get(i);
                    String ext = StringUtils.getFilenameExtension(target.getFileName().toString());
                    String entryName = application.getRealName() + "_" + safeStudentNo + "_"
                            + (i + 1) + (StringUtils.hasText(ext) ? "." + ext : "");
                    zos.putNextEntry(new ZipEntry(entryName));
                    try (InputStream in = Files.newInputStream(target)) {
                        int len;
                        while ((len = in.read(buffer)) != -1) {
                            zos.write(buffer, 0, len);
                        }
                    }
                    zos.closeEntry();
                }
                zos.finish();
            }
            response.flushBuffer();
        } catch (IOException e) {
            throw new BizException(500, "材料打包失败，请稍后重试");
        }
    }

    /** 文件头魔数校验，防止改扩展名或伪造 Content-Type 绕过白名单 */
    private boolean magicMatches(MultipartFile file, String ext) {
        byte[] head = new byte[8];
        int len;
        try (InputStream in = file.getInputStream()) {
            len = in.readNBytes(head, 0, head.length);
        } catch (IOException e) {
            throw new BizException("文件读取失败，请重新选择文件");
        }
        if (len <= 0) {
            return false;
        }
        return switch (ext) {
            case "pdf" -> startsWith(head, len, 0x25, 0x50, 0x44, 0x46);
            case "png" -> startsWith(head, len, 0x89, 0x50, 0x4E, 0x47);
            case "jpg", "jpeg" -> startsWith(head, len, 0xFF, 0xD8, 0xFF);
            case "docx" -> startsWith(head, len, 0x50, 0x4B);
            case "doc" -> startsWith(head, len, 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1);
            default -> false;
        };
    }

    private boolean startsWith(byte[] data, int len, int... magic) {
        if (len < magic.length) {
            return false;
        }
        for (int i = 0; i < magic.length; i++) {
            if ((data[i] & 0xFF) != magic[i]) {
                return false;
            }
        }
        return true;
    }

    private String contentTypeOf(String ext) {
        if (!StringUtils.hasText(ext)) {
            return "application/octet-stream";
        }
        return switch (ext.toLowerCase(Locale.ROOT)) {
            case "pdf" -> "application/pdf";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            default -> "application/octet-stream";
        };
    }
}
