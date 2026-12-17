package com.habitflow.stats;

import com.habitflow.api.ApiDtos;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stats")
public class StatsController {
    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/month")
    public ApiDtos.MonthStatsResponse month(Authentication authentication,
                                            @RequestParam int year,
                                            @RequestParam int month) {
        return statsService.month(userId(authentication), year, month);
    }

    @GetMapping("/year")
    public ApiDtos.YearStatsResponse year(Authentication authentication, @RequestParam int year) {
        return statsService.year(userId(authentication), year);
    }

    @GetMapping("/summary")
    public ApiDtos.SummaryResponse summary(Authentication authentication) {
        return statsService.summary(userId(authentication));
    }

    private Long userId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
