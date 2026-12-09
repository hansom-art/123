package com.example.scholarship.util;

/**
 * 公示/导出脱敏：姓名按 2026-11-23 决策全显，学号隐藏前 6 位、保留后 4 位。
 * 例：2224052102 → ******2102
 */
public final class MaskUtil {

    private MaskUtil() {
    }

    /** 公示 / 导出用：前 6 位用 * 代替，保留后 4 位 */
    public static String studentNo(String studentNo) {
        if (studentNo == null || studentNo.isEmpty()) {
            return "";
        }
        int len = studentNo.length();
        if (len <= 4) {
            return "*".repeat(len);
        }
        return "*".repeat(len - 4) + studentNo.substring(len - 4);
    }

    /**
     * 材料下载文件名用：Windows 文件名不允许 *，把掩码换成 x。
     * 例：2224052102 → xxxxxx2102
     */
    public static String studentNoForFile(String studentNo) {
        return studentNo(studentNo).replace('*', 'x');
    }
}
