package com.habitflow.stats;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

@Repository
public class StatsRepository {
    private static final String DAILY_SQL = """
            WITH RECURSIVE calendar AS (
                SELECT CAST(:startDate AS DATE) AS calendar_date
                UNION ALL
                SELECT DATE_ADD(calendar_date, INTERVAL 1 DAY)
                FROM calendar
                WHERE calendar_date < CAST(:endDate AS DATE)
            )
            SELECT c.calendar_date AS stat_date,
                   COALESCE(SUM(CASE WHEN hl.completed = TRUE THEN 1 ELSE 0 END), 0) AS completed_count,
                   COUNT(h.id) AS total_count
            FROM calendar c
            LEFT JOIN habits h
              ON h.user_id = :userId
             AND h.created_date <= c.calendar_date
             AND (h.archive_date IS NULL OR h.archive_date > c.calendar_date)
            LEFT JOIN habit_logs hl
              ON hl.habit_id = h.id
             AND hl.log_date = c.calendar_date
            GROUP BY c.calendar_date
            ORDER BY c.calendar_date
            """;

    private static final String MONTHLY_SQL = """
            WITH RECURSIVE calendar AS (
                SELECT CAST(:startDate AS DATE) AS calendar_date
                UNION ALL
                SELECT DATE_ADD(calendar_date, INTERVAL 1 DAY)
                FROM calendar
                WHERE calendar_date < CAST(:endDate AS DATE)
            )
            SELECT MONTH(c.calendar_date) AS month_number,
                   COALESCE(SUM(CASE WHEN hl.completed = TRUE THEN 1 ELSE 0 END), 0) AS completed_count,
                   COUNT(h.id) AS total_count
            FROM calendar c
            LEFT JOIN habits h
              ON h.user_id = :userId
             AND h.created_date <= c.calendar_date
             AND (h.archive_date IS NULL OR h.archive_date > c.calendar_date)
            LEFT JOIN habit_logs hl
              ON hl.habit_id = h.id
             AND hl.log_date = c.calendar_date
            GROUP BY MONTH(c.calendar_date)
            ORDER BY month_number
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public StatsRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<DailyAggregate> daily(Long userId, LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            return List.of();
        }
        var params = params(userId, startDate, endDate);
        return jdbc.query(DAILY_SQL, params, (rs, rowNum) -> new DailyAggregate(
                rs.getDate("stat_date").toLocalDate(),
                rs.getInt("completed_count"),
                rs.getInt("total_count")));
    }

    public List<MonthlyAggregate> monthly(Long userId, LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            return List.of();
        }
        var params = params(userId, startDate, endDate);
        return jdbc.query(MONTHLY_SQL, params, (rs, rowNum) -> new MonthlyAggregate(
                rs.getInt("month_number"),
                rs.getInt("completed_count"),
                rs.getInt("total_count")));
    }

    public LocalDate earliestHabitDate(Long userId) {
        List<LocalDate> dates = jdbc.query(
                "SELECT MIN(created_date) FROM habits WHERE user_id = :userId",
                new MapSqlParameterSource("userId", userId),
                (rs, rowNum) -> {
                    Date date = rs.getDate(1);
                    return date == null ? null : date.toLocalDate();
                });
        return dates.isEmpty() ? null : dates.getFirst();
    }

    private MapSqlParameterSource params(Long userId, LocalDate startDate, LocalDate endDate) {
        return new MapSqlParameterSource()
                .addValue("userId", userId)
                .addValue("startDate", startDate)
                .addValue("endDate", endDate);
    }

    public record DailyAggregate(LocalDate date, int completedCount, int totalCount) {}
    public record MonthlyAggregate(int month, int completedCount, int totalCount) {}
}
