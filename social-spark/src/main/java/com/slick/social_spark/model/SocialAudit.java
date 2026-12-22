package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "social_audits", indexes = @Index(name = "ix_social_audits_brand_created", columnList = "brand_id, created_at"))
public class SocialAudit extends AuditedEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "brand_id", nullable = false) private Brand brand;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "social_account_id") private SocialAccount socialAccount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private SocialAuditStatus status = SocialAuditStatus.PENDING;
    @Column(name = "period_start") private Instant periodStart;
    @Column(name = "period_end") private Instant periodEnd;
    @Column(name = "summary", columnDefinition = "text") private String summary;
    @Column(name = "model", length = 100) private String model;
    @Column(name = "completed_at") private Instant completedAt;
    protected SocialAudit() {}
    public UUID getId() { return id; }
    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand = brand; }
    public SocialAccount getSocialAccount() { return socialAccount; }
    public void setSocialAccount(SocialAccount socialAccount) { this.socialAccount = socialAccount; }
    public SocialAuditStatus getStatus() { return status; }
    public void setStatus(SocialAuditStatus status) { this.status = status; }
    public Instant getPeriodStart() { return periodStart; }
    public void setPeriodStart(Instant periodStart) { this.periodStart = periodStart; }
    public Instant getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(Instant periodEnd) { this.periodEnd = periodEnd; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
