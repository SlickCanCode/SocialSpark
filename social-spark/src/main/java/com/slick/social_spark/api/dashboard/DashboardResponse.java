package com.slick.social_spark.api.dashboard;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DashboardResponse(
        Instant viewedThrough,
        User user,
        Hello hello,
        Knows knows,
        Totals totals,
        Week week,
        List<IdeaCard> ideas,
        List<ApprovedCard> approved) {

    public record User(String name) {}
    public record Hello(long streak, long newIdeas, Long lastJournalDays) {}
    public record Knows(int score, int prev) {}
    public record Totals(long ideas, long drafts, long journals) {}
    public record Week(List<Long> ideas, List<Long> drafts, List<Long> journals) {}
    public record IdeaCard(UUID id, String title, String body, IdeaSource source) {}
    public record IdeaSource(String type, String label) {}
    public record ApprovedCard(UUID id, String title, String platform, Instant when) {}
}
