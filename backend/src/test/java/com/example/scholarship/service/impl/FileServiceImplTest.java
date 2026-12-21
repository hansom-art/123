package com.example.scholarship.service.impl;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileServiceImplTest {

    @TempDir
    Path tempDir;

    private FileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new FileServiceImpl(tempDir.toString());
        UserContext.set(new UserContext.LoginUser(10L, "2224052102", "测试学生", Roles.STUDENT));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void uploadAcceptsValidPdf() {
        String path = service.upload(file("材料.pdf", "application/pdf", pdfBytes()));
        assertThat(path).endsWith(".pdf");
        assertThat(Files.exists(tempDir.resolve(path))).isTrue();
    }

    @Test
    void uploadAcceptsValidPngJpgDocxAndDoc() {
        assertThat(service.upload(file("a.png", "image/png", pngBytes()))).endsWith(".png");
        assertThat(service.upload(file("a.jpg", "image/jpeg", jpgBytes()))).endsWith(".jpg");
        assertThat(service.upload(file("a.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                docxBytes()))).endsWith(".docx");
        assertThat(service.upload(file("a.doc", "application/msword", docBytes()))).endsWith(".doc");
    }

    @Test
    void uploadRejectsFakeExtension() {
        MockMultipartFile fake = file("fake.pdf", "application/pdf", pngBytes());
        assertThatThrownBy(() -> service.upload(fake))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("文件内容与扩展名不匹配");
    }

    @Test
    void uploadRejectsOctetStream() {
        MockMultipartFile octet = file("a.pdf", "application/octet-stream", pdfBytes());
        assertThatThrownBy(() -> service.upload(octet))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("文件类型校验未通过");
    }

    @Test
    void uploadRejectsOversizeFile() {
        byte[] big = new byte[10 * 1024 * 1024 + 1];
        System.arraycopy(pdfBytes(), 0, big, 0, pdfBytes().length);
        MockMultipartFile oversize = file("big.pdf", "application/pdf", big);
        assertThatThrownBy(() -> service.upload(oversize))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不能超过 10MB");
    }

    @Test
    void uploadRejectsIllegalExtension() {
        MockMultipartFile exe = file("run.exe", "application/pdf", pdfBytes());
        assertThatThrownBy(() -> service.upload(exe))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只支持");
    }

    private static MockMultipartFile file(String name, String contentType, byte[] bytes) {
        return new MockMultipartFile("file", name, contentType, bytes);
    }

    private static byte[] pdfBytes() {
        return "%PDF-1.4\n1 0 obj\n".getBytes();
    }

    private static byte[] pngBytes() {
        return new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00};
    }

    private static byte[] jpgBytes() {
        return new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
    }

    private static byte[] docxBytes() {
        return new byte[]{0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x06, 0x00};
    }

    private static byte[] docBytes() {
        return new byte[]{(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0,
                (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1, 0x00, 0x00};
    }
}
