package com.habitflow.habit;

import com.habitflow.AppConstants;
import com.habitflow.api.ApiDtos;
import com.habitflow.auth.User;
import com.habitflow.auth.UserRepository;
import com.habitflow.common.DomainExceptions;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class HabitService {
    private final HabitRepository habitRepository;
    private final HabitLogRepository logRepository;
    private final UserRepository userRepository;

    public HabitService(HabitRepository habitRepository, HabitLogRepository logRepository, UserRepository userRepository) {
        this.habitRepository = habitRepository;
        this.logRepository = logRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.HabitResponse> list(Long userId, LocalDate requestedDate) {
        LocalDate date = requestedDate == null ? today() : requestedDate;
        return habitRepository.findAllByUserIdOrderByCreatedAtAsc(userId).stream()
                .filter(habit -> isApplicable(habit, date))
                .map(habit -> toResponse(habit, date))
                .toList();
    }

    @Transactional
    public ApiDtos.HabitResponse create(Long userId, ApiDtos.HabitRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainExceptions.NotFound("User not found"));
        Habit habit = new Habit();
        habit.setUser(user);
        habit.setName(request.name().trim());
        habit.setDescription(cleanDescription(request.description()));
        habit.setColor(request.color().toUpperCase());
        habit.setCreatedDate(today());
        habitRepository.save(habit);
        return toResponse(habit, today());
    }

    @Transactional
    public ApiDtos.HabitResponse update(Long userId, Long habitId, ApiDtos.HabitRequest request) {
        Habit habit = ownedHabit(userId, habitId);
        if (habit.getArchiveDate() != null) {
            throw new DomainExceptions.InvalidRequest("Archived habits cannot be edited");
        }
        habit.setName(request.name().trim());
        habit.setDescription(cleanDescription(request.description()));
        habit.setColor(request.color().toUpperCase());
        return toResponse(habit, today());
    }

    @Transactional
    public ApiDtos.HabitResponse archive(Long userId, Long habitId) {
        Habit habit = ownedHabit(userId, habitId);
        if (habit.getArchiveDate() == null) {
            habit.setArchiveDate(today());
        }
        return toResponse(habit, today());
    }

    @Transactional
    public ApiDtos.HabitResponse setLog(Long userId, Long habitId, LocalDate date, ApiDtos.LogRequest request) {
        LocalDate today = today();
        if (date.isAfter(today)) {
            throw new DomainExceptions.InvalidRequest("Future dates cannot be changed");
        }
        Habit habit = ownedHabit(userId, habitId);
        if (!isApplicable(habit, date)) {
            throw new DomainExceptions.InvalidRequest("This habit was not active on the selected date");
        }
        HabitLog log = logRepository.findByHabitIdAndLogDate(habitId, date).orElseGet(() -> {
            HabitLog created = new HabitLog();
            created.setHabit(habit);
            created.setLogDate(date);
            return created;
        });
        log.setCompleted(request.completed());
        logRepository.save(log);
        return toResponse(habit, date);
    }

    public boolean isApplicable(Habit habit, LocalDate date) {
        return !date.isBefore(habit.getCreatedDate())
                && (habit.getArchiveDate() == null || date.isBefore(habit.getArchiveDate()));
    }

    private Habit ownedHabit(Long userId, Long habitId) {
        return habitRepository.findByIdAndUserId(habitId, userId)
                .orElseThrow(() -> new DomainExceptions.NotFound("Habit not found"));
    }

    private ApiDtos.HabitResponse toResponse(Habit habit, LocalDate date) {
        boolean completed = logRepository.findByHabitIdAndLogDate(habit.getId(), date)
                .map(HabitLog::isCompleted).orElse(false);
        return new ApiDtos.HabitResponse(
                habit.getId(), habit.getName(), habit.getDescription(), habit.getColor(),
                habit.getCreatedDate(), habit.getArchiveDate(), habit.getArchiveDate() != null, completed);
    }

    private String cleanDescription(String description) {
        return description == null || description.isBlank() ? null : description.trim();
    }

    private LocalDate today() {
        return LocalDate.now(AppConstants.ZONE_ID);
    }
}
