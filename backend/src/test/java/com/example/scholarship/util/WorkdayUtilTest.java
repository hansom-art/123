package com.example.scholarship.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkdayUtilTest {

    @Test
    void oneWorkdayFromFridayEndsMonday() {
        LocalDate end = WorkdayUtil.endDate(LocalDate.of(2026, 12, 4), 1, Set.of());
        assertThat(end).isEqualTo(LocalDate.of(2026, 12, 7));
    }

    @Test
    void fiveWorkdaysSkipsWeekend() {
        LocalDate end = WorkdayUtil.endDate(LocalDate.of(2026, 12, 7), 5, Set.of());
        assertThat(end).isEqualTo(LocalDate.of(2026, 12, 14));
    }

    @Test
    void skipsHolidayWhenCounting() {
        LocalDate end = WorkdayUtil.endDate(LocalDate.of(2026, 12, 7), 2,
                Set.of(LocalDate.of(2026, 12, 9)));
        assertThat(end).isEqualTo(LocalDate.of(2026, 12, 10));
    }

    @Test
    void invalidInputsAreRejected() {
        assertThatThrownBy(() -> WorkdayUtil.endDate(null, 5, Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WorkdayUtil.endDate(LocalDate.now(), 0, Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
