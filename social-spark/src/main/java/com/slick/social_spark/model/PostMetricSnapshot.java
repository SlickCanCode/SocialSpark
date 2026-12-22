package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "post_metric_snapshots", indexes = @Index(name = "ix_post_metrics_post_time", columnList = "social_post_id, captured_at"))
public class PostMetricSnapshot {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "social_post_id", nullable = false) private SocialPost socialPost;
    @Column(name = "period_start") private Instant periodStart;
    @Column(name = "period_end") private Instant periodEnd;
    @Column(name = "captured_at", nullable = false) private Instant capturedAt;
    @Column(name = "views") private Long views;
    @Column(name = "reach") private Long reach;
    @Column(name = "impressions") private Long impressions;
    @Column(name = "likes") private Long likes;
    @Column(name = "comments") private Long comments;
    @Column(name = "shares") private Long shares;
    @Column(name = "saves") private Long saves;
    @Column(name = "engagements") private Long engagements;
    @Column(name = "watch_time_seconds") private Long watchTimeSeconds;
    @Column(name = "extra_metrics", columnDefinition = "text") private String extraMetrics;
    protected PostMetricSnapshot() {}
    public UUID getId() { return id; }
    public SocialPost getSocialPost() { return socialPost; }
    public void setSocialPost(SocialPost socialPost) { this.socialPost = socialPost; }
    public Instant getPeriodStart() { return periodStart; }
    public void setPeriodStart(Instant periodStart) { this.periodStart = periodStart; }
    public Instant getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(Instant periodEnd) { this.periodEnd = periodEnd; }
    public Instant getCapturedAt() { return capturedAt; }
    public void setCapturedAt(Instant capturedAt) { this.capturedAt = capturedAt; }
    public Long getViews() { return views; }
    public void setViews(Long views) { this.views = views; }
    public Long getReach() { return reach; }
    public void setReach(Long reach) { this.reach = reach; }
    public Long getImpressions() { return impressions; }
    public void setImpressions(Long impressions) { this.impressions = impressions; }
    public Long getLikes() { return likes; }
    public void setLikes(Long likes) { this.likes = likes; }
    public Long getComments() { return comments; }
    public void setComments(Long comments) { this.comments = comments; }
    public Long getShares() { return shares; }
    public void setShares(Long shares) { this.shares = shares; }
    public Long getSaves() { return saves; }
    public void setSaves(Long saves) { this.saves = saves; }
    public Long getEngagements() { return engagements; }
    public void setEngagements(Long engagements) { this.engagements = engagements; }
    public Long getWatchTimeSeconds() { return watchTimeSeconds; }
    public void setWatchTimeSeconds(Long watchTimeSeconds) { this.watchTimeSeconds = watchTimeSeconds; }
    public String getExtraMetrics() { return extraMetrics; }
    public void setExtraMetrics(String extraMetrics) { this.extraMetrics = extraMetrics; }
}
