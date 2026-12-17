package com.habitflow.api;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 80) String name,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 72) String password) {}

    public record LoginRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank String password) {}

    public record UserResponse(Long id, String name, String email) {}

    public record AuthResponse(String token, UserResponse user) {}

    public record HabitRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 280) String description,
            @NotBlank @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "color must be a 6-digit hex value") String color) {}

    public record HabitResponse(
            Long id,
            String name,
            String description,
            String color,
            LocalDate createdDate,
            LocalDate archiveDate,
            boolean archived,
            boolean completed) {}

    public record LogRequest(@NotNull Boolean completed) {}

    public record DailyCompletion(
            LocalDate date,
            int completedCount,
            int totalCount,
            int percentage,
            boolean future,
            boolean complete) {}

    public record MonthStatsResponse(
            int year,
            int month,
            List<DailyCompletion> days,
            int completedCount,
            int totalCount,
            int completionPercentage) {}

    public record MonthCompletion(int month, int completedCount, int totalCount, int percentage, boolean future) {}

    public record HeatmapDay(LocalDate date, int completedCount, int totalCount, int percentage, boolean future) {}

    public record YearStatsResponse(int year, List<MonthCompletion> months, List<HeatmapDay> heatmap) {}

    public record SummaryResponse(int currentStreak, int longestStreak, int todayPercentage, int todayCompleted, int todayTotal) {}

    public record MessageResponse(String message) {}

    public record ApiError(String timestamp, int status, String error, String message, List<FieldError> fieldErrors) {}

    public record FieldError(String field, String message) {}
}
