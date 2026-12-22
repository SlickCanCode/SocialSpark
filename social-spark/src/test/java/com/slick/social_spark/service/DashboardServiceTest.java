package com.slick.social_spark.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.slick.social_spark.api.auth.RegisterRequest;
import com.slick.social_spark.api.dashboard.DashboardResponse;
import com.slick.social_spark.repository.BrandDashboardStateRepository;
import com.slick.social_spark.repository.BrandRepository;
import com.slick.social_spark.repository.DashboardActivityRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class DashboardServiceTest {
    @Autowired private AuthService auth;
    @Autowired private DashboardService dashboard;
    @Autowired private BrandDashboardStateRepository states;
    @Autowired private DashboardActivityRepository activity;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private BrandRepository brands;

    @Test
    void repeatedReadsDoNotAcknowledgeIdeasAndStaleAcknowledgementsCannotRewindTheVisit() {
        UUID brandId = register("dashboard-reads@example.com");
        insertIdea(brandId, Instant.now().minusSeconds(60));

        DashboardResponse initial = dashboard.getDashboard(brandId, "UTC");
        assertThat(initial.hello().newIdeas()).isEqualTo(1);
        assertThat(initial.hello().lastJournalDays()).isNull();
        assertThat(dashboard.getDashboard(brandId, "UTC").hello().newIdeas()).isEqualTo(1);
        assertThat(states.findById(brandId)).isEmpty();

        insertIdea(brandId, initial.viewedThrough());
        dashboard.markSeen(brandId, "UTC", initial.viewedThrough());
        assertThat(dashboard.getDashboard(brandId, "UTC").hello().newIdeas()).isEqualTo(1);

        DashboardResponse latest = dashboard.getDashboard(brandId, "UTC");
        dashboard.markSeen(brandId, "UTC", latest.viewedThrough());
        dashboard.markSeen(brandId, "UTC", initial.viewedThrough());
        assertThat(states.findById(brandId).orElseThrow().getLastViewedAt()).isEqualTo(latest.viewedThrough());
        assertThat(dashboard.getDashboard(brandId, "UTC").hello().newIdeas()).isZero();
    }

    @Test
    void activityDatesAreDistinctAndRespectNamedZonesAndFixedOffsets() {
        UUID brandId = register("dashboard-dates@example.com");
        UUID anotherBrand = register("dashboard-other@example.com");
        insertIdea(brandId, Instant.parse("2024-03-09T04:30:00Z"));
        insertIdea(brandId, Instant.parse("2024-03-09T04:45:00Z"));
        insertIdea(brandId, Instant.parse("2024-03-11T04:30:00Z"));
        insertIdea(anotherBrand, Instant.parse("2024-03-08T00:00:00Z"));
        Instant cutoff = Instant.parse("2024-03-11T05:00:00Z");

        assertThat(activity.findActivityDayKeys(brandId, cutoff, "America/New_York", 0))
                .containsExactlyInAnyOrder(20240308, 20240311);
        assertThat(activity.findActivityDayKeys(brandId, cutoff, "UTC", -5 * 3600))
                .containsExactlyInAnyOrder(20240308, 20240310);
    }

    private UUID register(String email) {
        UUID brandId = auth.register(new RegisterRequest("Dashboard test", email, "strong-password-123"))
                .authentication().brandId();
        brands.flush();
        return brandId;
    }

    private void insertIdea(UUID brandId, Instant createdAt) {
        OffsetDateTime at = createdAt.atOffset(ZoneOffset.UTC);
        jdbc.update("""
                insert into brainstorm_ideas (id, brand_id, title, body, created_at, updated_at)
                values (?, ?, 'An idea', 'Test idea body', ?, ?)
                """, UUID.randomUUID(), brandId, at, at);
    }
}
