package com.habitflow.habit;

import com.habitflow.api.ApiDtos;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/habits")
public class HabitController {
    private final HabitService habitService;

    public HabitController(HabitService habitService) {
        this.habitService = habitService;
    }

    @GetMapping
    public List<ApiDtos.HabitResponse> list(Authentication authentication,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return habitService.list(userId(authentication), date);
    }

    @PostMapping
    public ApiDtos.HabitResponse create(Authentication authentication, @Valid @RequestBody ApiDtos.HabitRequest request) {
        return habitService.create(userId(authentication), request);
    }

    @PutMapping("/{habitId}")
    public ApiDtos.HabitResponse update(Authentication authentication, @PathVariable Long habitId,
                                        @Valid @RequestBody ApiDtos.HabitRequest request) {
        return habitService.update(userId(authentication), habitId, request);
    }

    @PatchMapping("/{habitId}/archive")
    public ApiDtos.HabitResponse archive(Authentication authentication, @PathVariable Long habitId) {
        return habitService.archive(userId(authentication), habitId);
    }

    @PutMapping("/{habitId}/logs/{date}")
    public ApiDtos.HabitResponse setLog(Authentication authentication, @PathVariable Long habitId,
                                        @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                        @Valid @RequestBody ApiDtos.LogRequest request) {
        return habitService.setLog(userId(authentication), habitId, date, request);
    }

    private Long userId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
