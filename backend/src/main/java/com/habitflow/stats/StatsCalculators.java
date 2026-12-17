package com.habitflow.stats;

import java.time.LocalDate;
import java.util.List;

public final class StatsCalculators {
    private StatsCalculators() {
    }

    public static int completionPercentage(int completedCount, int totalCount) {
        if (totalCount <= 0 || completedCount <= 0) {
            return 0;
        }
        return Math.round((completedCount * 100f) / totalCount);
    }

    public static StreakResult streak(List<StreakDay> days, LocalDate today) {
        int current = 0;
        int longest = 0;
        LocalDate previousDate = null;
        for (StreakDay day : days) {
            boolean complete = day.totalCount() > 0 && day.completedCount() == day.totalCount();
            boolean consecutive = previousDate != null && previousDate.plusDays(1).equals(day.date());
            if (complete && (previousDate == null || consecutive)) {
                current++;
            } else if (complete) {
                current = 1;
            } else {
                current = 0;
            }
            longest = Math.max(longest, current);
            previousDate = day.date();
        }
        if (previousDate == null || !previousDate.equals(today)) {
            current = 0;
        }
        return new StreakResult(current, longest);
    }

    public record StreakDay(LocalDate date, int completedCount, int totalCount) {}
    public record StreakResult(int current, int longest) {}
}
