package com.slick.social_spark.api.dashboard;

import com.slick.social_spark.service.DashboardService;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) { this.dashboard = dashboard; }

    @GetMapping
    public DashboardResponse getDashboard(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "UTC") String timeZone) {
        return dashboard.getDashboard(UUID.fromString(jwt.getSubject()), timeZone);
    }

    @PostMapping("/seen")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markSeen(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "UTC") String timeZone,
            @RequestParam(required = false) Instant viewedThrough) {
        dashboard.markSeen(UUID.fromString(jwt.getSubject()), timeZone, viewedThrough);
    }
}
