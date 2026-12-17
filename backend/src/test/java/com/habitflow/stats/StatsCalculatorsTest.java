package com.habitflow.stats;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StatsCalculatorsTest {
    @Test
    void roundsCompletionPercentageAndHandlesEmptyRoutine() {
        assertThat(StatsCalculators.completionPercentage(2, 3)).isEqualTo(67);
        assertThat(StatsCalculators.completionPercentage(0, 4)).isZero();
        assertThat(StatsCalculators.completionPercentage(0, 0)).isZero();
    }

    @Test
    void calculatesCurrentAndLongestStreaksFromConsecutiveCompleteDays() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        var days = List.of(
                new StatsCalculators.StreakDay(start, 1, 1),
                new StatsCalculators.StreakDay(start.plusDays(1), 1, 1),
                new StatsCalculators.StreakDay(start.plusDays(2), 0, 1),
                new StatsCalculators.StreakDay(start.plusDays(3), 1, 1),
                new StatsCalculators.StreakDay(start.plusDays(4), 1, 1));

        var result = StatsCalculators.streak(days, start.plusDays(4));

        assertThat(result.current()).isEqualTo(2);
        assertThat(result.longest()).isEqualTo(2);
    }

    @Test
    void currentStreakResetsWhenTodayIsNotComplete() {
        LocalDate today = LocalDate.of(2026, 12, 16);
        var days = List.of(
                new StatsCalculators.StreakDay(today.minusDays(1), 1, 1),
                new StatsCalculators.StreakDay(today, 0, 1));

        var result = StatsCalculators.streak(days, today);

        assertThat(result.current()).isZero();
        assertThat(result.longest()).isEqualTo(1);
    }
}
