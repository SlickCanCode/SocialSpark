package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account_metric_snapshots", indexes = @Index(name = "ix_account_metrics_account_time", columnList = "social_account_id, captured_at"))
public class AccountMetricSnapshot {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "social_account_id", nullable = false) private SocialAccount socialAccount;
    @Column(name = "period_start") private Instant periodStart;
    @Column(name = "period_end") private Instant periodEnd;
    @Column(name = "captured_at", nullable = false) private Instant capturedAt;
    @Column(name = "followers") private Long followers;
    @Column(name = "following") private Long following;
    @Column(name = "total_posts") private Long totalPosts;
    @Column(name = "reach") private Long reach;
    @Column(name = "impressions") private Long impressions;
    @Column(name = "profile_views") private Long profileViews;
    @Column(name = "engagements") private Long engagements;
    @Column(name = "extra_metrics", columnDefinition = "text") private String extraMetrics;
    protected AccountMetricSnapshot() {}
    public UUID getId() { return id; }
    public SocialAccount getSocialAccount() { return socialAccount; }
    public void setSocialAccount(SocialAccount socialAccount) { this.socialAccount = socialAccount; }
    public Instant getPeriodStart() { return periodStart; }
    public void setPeriodStart(Instant periodStart) { this.periodStart = periodStart; }
    public Instant getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(Instant periodEnd) { this.periodEnd = periodEnd; }
    public Instant getCapturedAt() { return capturedAt; }
    public void setCapturedAt(Instant capturedAt) { this.capturedAt = capturedAt; }
    public Long getFollowers() { return followers; }
    public void setFollowers(Long followers) { this.followers = followers; }
    public Long getFollowing() { return following; }
    public void setFollowing(Long following) { this.following = following; }
    public Long getTotalPosts() { return totalPosts; }
    public void setTotalPosts(Long totalPosts) { this.totalPosts = totalPosts; }
    public Long getReach() { return reach; }
    public void setReach(Long reach) { this.reach = reach; }
    public Long getImpressions() { return impressions; }
    public void setImpressions(Long impressions) { this.impressions = impressions; }
    public Long getProfileViews() { return profileViews; }
    public void setProfileViews(Long profileViews) { this.profileViews = profileViews; }
    public Long getEngagements() { return engagements; }
    public void setEngagements(Long engagements) { this.engagements = engagements; }
    public String getExtraMetrics() { return extraMetrics; }
    public void setExtraMetrics(String extraMetrics) { this.extraMetrics = extraMetrics; }
}
