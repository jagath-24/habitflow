package com.habitflow.stats;

import com.habitflow.AppConstants;
import com.habitflow.api.ApiDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.habitflow.stats.StatsCalculators.completionPercentage;

@Service
public class StatsService {
    private final StatsRepository statsRepository;

    public StatsService(StatsRepository statsRepository) {
        this.statsRepository = statsRepository;
    }

    @Transactional(readOnly = true)
    public ApiDtos.MonthStatsResponse month(Long userId, int year, int month) {
        YearMonth requested = YearMonth.of(year, month);
        LocalDate start = requested.atDay(1);
        LocalDate end = requested.atEndOfMonth();
        LocalDate today = today();
        List<StatsRepository.DailyAggregate> aggregates = statsRepository.daily(userId, start, end);
        List<ApiDtos.DailyCompletion> days = aggregates.stream().map(row -> toDaily(row, today)).toList();
        int completed = aggregates.stream().filter(row -> !row.date().isAfter(today)).mapToInt(StatsRepository.DailyAggregate::completedCount).sum();
        int total = aggregates.stream().filter(row -> !row.date().isAfter(today)).mapToInt(StatsRepository.DailyAggregate::totalCount).sum();
        return new ApiDtos.MonthStatsResponse(year, month, days, completed, total, completionPercentage(completed, total));
    }

    @Transactional(readOnly = true)
    public ApiDtos.YearStatsResponse year(Long userId, int year) {
        LocalDate today = today();
        LocalDate start = YearMonth.of(year, 1).atDay(1);
        LocalDate end = YearMonth.of(year, 12).atEndOfMonth();
        LocalDate monthlyEnd = end.isAfter(today) ? today : end;
        List<StatsRepository.MonthlyAggregate> monthly = statsRepository.monthly(userId, start, monthlyEnd);
        Map<Integer, StatsRepository.MonthlyAggregate> byMonth = monthly.stream()
                .collect(Collectors.toMap(StatsRepository.MonthlyAggregate::month, Function.identity()));
        List<ApiDtos.MonthCompletion> monthStats = java.util.stream.IntStream.rangeClosed(1, 12).mapToObj(month -> {
            StatsRepository.MonthlyAggregate row = byMonth.getOrDefault(month, new StatsRepository.MonthlyAggregate(month, 0, 0));
            boolean future = YearMonth.of(year, month).isAfter(YearMonth.from(today));
            return new ApiDtos.MonthCompletion(month, row.completedCount(), row.totalCount(),
                    future ? 0 : completionPercentage(row.completedCount(), row.totalCount()), future);
        }).toList();
        List<ApiDtos.HeatmapDay> heatmap = statsRepository.daily(userId, start, end).stream()
                .map(row -> new ApiDtos.HeatmapDay(row.date(), row.completedCount(), row.totalCount(),
                        completionPercentage(row.completedCount(), row.totalCount()), row.date().isAfter(today)))
                .toList();
        return new ApiDtos.YearStatsResponse(year, monthStats, heatmap);
    }

    @Transactional(readOnly = true)
    public ApiDtos.SummaryResponse summary(Long userId) {
        LocalDate today = today();
        LocalDate first = statsRepository.earliestHabitDate(userId);
        if (first == null || first.isAfter(today)) {
            return new ApiDtos.SummaryResponse(0, 0, 0, 0, 0);
        }
        List<StatsRepository.DailyAggregate> aggregates = statsRepository.daily(userId, first, today);
        List<StatsCalculators.StreakDay> days = aggregates.stream()
                .map(row -> new StatsCalculators.StreakDay(row.date(), row.completedCount(), row.totalCount())).toList();
        StatsCalculators.StreakResult streak = StatsCalculators.streak(days, today);
        StatsRepository.DailyAggregate todayRow = aggregates.stream().filter(row -> row.date().equals(today)).findFirst()
                .orElse(new StatsRepository.DailyAggregate(today, 0, 0));
        return new ApiDtos.SummaryResponse(streak.current(), streak.longest(),
                completionPercentage(todayRow.completedCount(), todayRow.totalCount()),
                todayRow.completedCount(), todayRow.totalCount());
    }

    private ApiDtos.DailyCompletion toDaily(StatsRepository.DailyAggregate row, LocalDate today) {
        boolean future = row.date().isAfter(today);
        boolean complete = row.totalCount() > 0 && row.completedCount() == row.totalCount();
        return new ApiDtos.DailyCompletion(row.date(), row.completedCount(), row.totalCount(),
                completionPercentage(row.completedCount(), row.totalCount()), future, complete);
    }

    private LocalDate today() {
        return LocalDate.now(AppConstants.ZONE_ID);
    }
}
