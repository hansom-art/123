package com.example.scholarship.util;

import java.time.LocalDateTime;

/**
 * 学年换算：9 月及以后算新学年的开始。
 * 例：2025-09-01 -> 2025-2026；2026-03-01 -> 2025-2026。
 */
public final class AcademicYearUtil {

    private AcademicYearUtil() {
    }

    public static String of(LocalDateTime time) {
        if (time == null) {
            return "";
        }
        int year = time.getYear();
        int begin = time.getMonthValue() >= 9 ? year : year - 1;
        return begin + "-" + (begin + 1);
    }
}
