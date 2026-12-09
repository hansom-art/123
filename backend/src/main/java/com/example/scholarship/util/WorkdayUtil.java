package com.example.scholarship.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

/**
 * 公示期计算（R7）：从开始日期的次日逐日推进，跳过周六、周日与节假日表中的日期，
 * 累计满 N 个工作日的那天即为结束日期（含当天）。例如周五发起、5 个工作日 → 下周五结束。
 */
public final class WorkdayUtil {

    private WorkdayUtil() {
    }

    public static LocalDate endDate(LocalDate start, int workdays, Set<LocalDate> holidays) {
        if (start == null || workdays <= 0) {
            throw new IllegalArgumentException("开始日期与工作日数必须有效");
        }
        LocalDate cursor = start;
        int counted = 0;
        while (counted < workdays) {
            cursor = cursor.plusDays(1);
            DayOfWeek dayOfWeek = cursor.getDayOfWeek();
            if (dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY) {
                continue;
            }
            if (holidays != null && holidays.contains(cursor)) {
                continue;
            }
            counted++;
        }
        return cursor;
    }
}
