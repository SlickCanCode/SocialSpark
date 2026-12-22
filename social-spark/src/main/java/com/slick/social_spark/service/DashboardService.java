package com.slick.social_spark.service;

import com.slick.social_spark.api.dashboard.DashboardResponse;
import com.slick.social_spark.api.dashboard.DashboardResponse.*;
import com.slick.social_spark.exception.BrandNotFoundException;
import com.slick.social_spark.exception.InvalidTimeZoneException;
import com.slick.social_spark.model.*;
import com.slick.social_spark.repository.*;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dashboard read & acknowledgement service.
 * GET /dashboard is strictly read-only (no row locks, no state mutation) so
 * retries and React StrictMode double-mounts stay idempotent.
 * POST /dashboard/seen records lastViewedAt and today's knowledge snapshot.
 */
@Service
public class DashboardService {
    private static final List<SocialPlatform> DASHBOARD_PLATFORMS = List.of(
            SocialPlatform.INSTAGRAM, SocialPlatform.TIKTOK, SocialPlatform.X,
            SocialPlatform.LINKEDIN, SocialPlatform.YOUTUBE, SocialPlatform.FACEBOOK);
    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_LABEL = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);

    private final BrandRepository brands;
    private final BrandDashboardStateRepository dashboardStates;
    private final DashboardKnowledgeSnapshotRepository scoreSnapshots;
    private final DashboardActivityRepository activities;
    private final BrainstormIdeaRepository ideas;
    private final BrainstormIdeaSourceRepository ideaSources;
    private final ContentDraftRepository drafts;
    private final JournalEntryRepository journals;
    private final ContentPillarRepository pillars;
    private final ContentTypeRepository contentTypes;
    private final SocialChannelRepository channels;

    public DashboardService(BrandRepository brands, BrandDashboardStateRepository dashboardStates,
            DashboardKnowledgeSnapshotRepository scoreSnapshots, DashboardActivityRepository activities,
            BrainstormIdeaRepository ideas, BrainstormIdeaSourceRepository ideaSources,
            ContentDraftRepository drafts, JournalEntryRepository journals,
            ContentPillarRepository pillars, ContentTypeRepository contentTypes, SocialChannelRepository channels) {
        this.brands = brands;
        this.dashboardStates = dashboardStates;
        this.scoreSnapshots = scoreSnapshots;
        this.activities = activities;
        this.ideas = ideas;
        this.ideaSources = ideaSources;
        this.drafts = drafts;
        this.journals = journals;
        this.pillars = pillars;
        this.contentTypes = contentTypes;
        this.channels = channels;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(UUID brandId, String requestedTimeZone) {
        Brand brand = brands.findById(brandId).orElseThrow(() -> new BrandNotFoundException(brandId));
        ZoneId zone = parseZone(requestedTimeZone);
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        LocalDate today = now.atZone(zone).toLocalDate();
        Instant thisWeekStart = now.minus(Duration.ofDays(7));
        Instant lastWeekStart = now.minus(Duration.ofDays(14));

        long ideaTotal = ideas.countByBrandId(brandId);
        long draftTotal = drafts.countBySocialChannelBrandId(brandId);
        long journalTotal = journals.countByBrandId(brandId);
        long ideasThisWeek = ideas.countByBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(brandId, thisWeekStart, now);
        long ideasLastWeek = ideas.countByBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(brandId, lastWeekStart, thisWeekStart);
        long draftsThisWeek = drafts.countBySocialChannelBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(brandId, thisWeekStart, now);
        long draftsLastWeek = drafts.countBySocialChannelBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(brandId, lastWeekStart, thisWeekStart);
        long journalsThisWeek = journals.countByBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(brandId, thisWeekStart, now);
        long journalsLastWeek = journals.countByBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(brandId, lastWeekStart, thisWeekStart);

        Instant lastViewedAt = dashboardStates.findById(brandId).map(BrandDashboardState::getLastViewedAt).orElse(null);
        long newIdeas = lastViewedAt == null
                ? ideas.countByBrandIdAndCreatedAtLessThan(brandId, now)
                : ideas.countByBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(brandId, lastViewedAt, now);

        int score = calculateKnowledgeScore(brand, brandId, ideaTotal, draftTotal, journalTotal,
                ideasThisWeek, draftsThisWeek, journalsThisWeek);
        int previousScore = scoreSnapshots
                .findFirstByBrandIdAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(brandId, today.minusDays(7))
                .map(snapshot -> (int) snapshot.getScore())
                .orElse(score);

        Long lastJournalDays = journals.findFirstByBrandIdOrderByCreatedAtDesc(brandId)
                .map(entry -> Math.max(0L, ChronoUnit.DAYS.between(entry.getCreatedAt().atZone(zone).toLocalDate(), today)))
                .orElse(null);

        List<BrainstormIdea> topIdeas = ideas.findTop3ByBrandIdAndStatusNotOrderByCreatedAtDesc(brandId, IdeaStatus.ARCHIVED);
        Map<UUID, List<BrainstormIdeaSource>> sourcesByIdea = topIdeas.isEmpty()
                ? Map.of()
                : ideaSources.findAllWithTargetsByIdeaIds(topIdeas.stream().map(BrainstormIdea::getId).toList())
                        .stream()
                        .collect(Collectors.groupingBy(s -> s.getBrainstormIdea().getId()));

        List<IdeaCard> ideaCards = topIdeas.stream()
                .map(idea -> toIdeaCard(idea, sourcesByIdea.getOrDefault(idea.getId(), List.of()), zone))
                .toList();

        List<ApprovedCard> approvedCards = drafts
                .findTop3BySocialChannelBrandIdAndStatusAndApprovedAtNotNullAndSocialChannelPlatformInOrderByApprovedAtDesc(
                        brandId, DraftStatus.APPROVED, DASHBOARD_PLATFORMS)
                .stream()
                .map(DashboardService::toApprovedCard)
                .toList();

        return new DashboardResponse(
                now,
                new User(brand.getName()),
                new Hello(calculateStreak(brandId, now, today, zone), newIdeas, lastJournalDays),
                new Knows(score, previousScore),
                new Totals(ideaTotal, draftTotal, journalTotal),
                new Week(List.of(ideasThisWeek, ideasLastWeek), List.of(draftsThisWeek, draftsLastWeek),
                        List.of(journalsThisWeek, journalsLastWeek)),
                ideaCards,
                approvedCards);
    }

    @Transactional
    public void markSeen(UUID brandId, String requestedTimeZone, Instant viewedThrough) {
        ZoneId zone = parseZone(requestedTimeZone);
        // Serialize acknowledgements, including the first insert for this brand.
        Brand brand = brands.lockForDashboardAcknowledgement(brandId)
                .orElseThrow(() -> new BrandNotFoundException(brandId));
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        Instant cutoff = viewedThrough == null || viewedThrough.isAfter(now) ? now : viewedThrough;

        BrandDashboardState state = dashboardStates.findById(brandId)
                .orElseGet(() -> new BrandDashboardState(brandId, null));
        if (state.getLastViewedAt() != null && !cutoff.isAfter(state.getLastViewedAt())) {
            return;
        }
        state.setLastViewedAt(cutoff);
        LocalDate today = now.atZone(zone).toLocalDate();
        Instant thisWeekStart = now.minus(Duration.ofDays(7));
        dashboardStates.save(state);

        long ideaTotal = ideas.countByBrandId(brandId);
        long draftTotal = drafts.countBySocialChannelBrandId(brandId);
        long journalTotal = journals.countByBrandId(brandId);
        long ideasThisWeek = ideas.countByBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(brandId, thisWeekStart, now);
        long draftsThisWeek = drafts.countBySocialChannelBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(brandId, thisWeekStart, now);
        long journalsThisWeek = journals.countByBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(brandId, thisWeekStart, now);

        int score = calculateKnowledgeScore(brand, brandId, ideaTotal, draftTotal, journalTotal,
                ideasThisWeek, draftsThisWeek, journalsThisWeek);

        DashboardKnowledgeSnapshot todaySnapshot = scoreSnapshots.findByBrandIdAndSnapshotDate(brandId, today)
                .orElseGet(() -> new DashboardKnowledgeSnapshot(brandId, today, (short) score));
        todaySnapshot.setScore((short) score);
        scoreSnapshots.save(todaySnapshot);
    }

    private int calculateKnowledgeScore(Brand brand, UUID brandId, long ideaTotal, long draftTotal,
            long journalTotal, long ideasThisWeek, long draftsThisWeek, long journalsThisWeek) {
        int score = 0;
        if (hasText(brand.getDescription()) || hasText(brand.getWebsite())) score += 10;
        if (!brand.getNiches().isEmpty()) score += 10;
        if (hasText(brand.getTargetAudience())) score += 10;
        if (!brand.getGoals().isEmpty()) score += 10;
        if (pillars.countByBrandId(brandId) + contentTypes.countByBrandId(brandId) > 0) score += 10;
        if (channels.countByBrandId(brandId) > 0) score += 10;
        score += (int) Math.min(10, ideaTotal);
        score += (int) Math.min(10, draftTotal);
        score += (int) Math.min(10, journalTotal);
        score += (int) Math.min(10, ideasThisWeek + draftsThisWeek + journalsThisWeek);
        return Math.min(100, score);
    }

    private long calculateStreak(UUID brandId, Instant now, LocalDate today, ZoneId zone) {
        // Apply fixed offsets explicitly because database time-zone strings can use different sign conventions.
        ZoneId normalized = zone.normalized();
        int offsetSeconds = normalized instanceof ZoneOffset offset ? offset.getTotalSeconds() : 0;
        String databaseZone = normalized instanceof ZoneOffset ? "UTC" : normalized.getId();
        Set<LocalDate> activeDays = activities.findActivityDayKeys(brandId, now, databaseZone, offsetSeconds)
                .stream()
                .map(day -> LocalDate.of(day / 10000, day / 100 % 100, day % 100))
                .collect(Collectors.toSet());
        LocalDate cursor = activeDays.contains(today) ? today : today.minusDays(1);
        long streak = 0;
        while (activeDays.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private IdeaCard toIdeaCard(BrainstormIdea idea, List<BrainstormIdeaSource> sources, ZoneId zone) {
        IdeaSource source = sources.stream()
                .min(Comparator.comparingInt(s -> sourcePriority(s.getSourceType())))
                .map(s -> toIdeaSource(s, zone))
                .orElse(null);
        return new IdeaCard(idea.getId(), idea.getTitle(), idea.getBody(), source);
    }

    private IdeaSource toIdeaSource(BrainstormIdeaSource source, ZoneId zone) {
        return switch (source.getSourceType()) {
            case JOURNAL_ENTRY -> {
                JournalEntry entry = source.getJournalEntry();
                String label = hasText(entry.getTitle()) ? entry.getTitle()
                        : entry.getOccurredAt().atZone(zone).format(DAY_LABEL) + "’s entry";
                yield new IdeaSource("journal", label);
            }
            case CONVERSATION -> {
                Conversation conversation = source.getConversation();
                String label = hasText(conversation.getTitle()) ? conversation.getTitle()
                        : "Brainstorm on " + conversation.getCreatedAt().atZone(zone).format(DATE_LABEL);
                yield new IdeaSource("conversation", label);
            }
            case BRAND_CONTEXT -> new IdeaSource("brand", "Your brand context");
        };
    }

    private static int sourcePriority(BrainstormIdeaSourceType type) {
        return switch (type) {
            case JOURNAL_ENTRY -> 0;
            case CONVERSATION -> 1;
            case BRAND_CONTEXT -> 2;
        };
    }

    private static ApprovedCard toApprovedCard(ContentDraft draft) {
        return new ApprovedCard(draft.getId(), hasText(draft.getTitle()) ? draft.getTitle() : "Untitled content",
                platformLabel(draft.getSocialChannel().getPlatform()), draft.getApprovedAt());
    }

    private static String platformLabel(SocialPlatform platform) {
        return switch (platform) {
            case INSTAGRAM -> "Instagram";
            case TIKTOK -> "TikTok";
            case X -> "X";
            case LINKEDIN -> "LinkedIn";
            case YOUTUBE -> "YouTube";
            case FACEBOOK -> "Facebook";
            default -> throw new IllegalArgumentException("Unsupported dashboard platform");
        };
    }

    private static boolean hasText(String value) { return value != null && !value.isBlank(); }

    private static ZoneId parseZone(String value) {
        try {
            return ZoneId.of(value == null || value.isBlank() ? "UTC" : value);
        } catch (DateTimeException exception) {
            throw new InvalidTimeZoneException();
        }
    }
}
