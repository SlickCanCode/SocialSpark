package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "social_audit_findings", indexes = @Index(name = "ix_audit_findings_audit", columnList = "social_audit_id"))
public class SocialAuditFinding {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "social_audit_id", nullable = false) private SocialAudit socialAudit;
    @Column(name = "category", nullable = false, length = 80) private String category;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private AuditFindingSeverity severity;
    @Column(name = "title", nullable = false, length = 200) private String title;
    @Column(name = "observation", columnDefinition = "text") private String observation;
    @Column(name = "recommendation", nullable = false, columnDefinition = "text") private String recommendation;
    @Column(name = "evidence", columnDefinition = "text") private String evidence;
    protected SocialAuditFinding() {}
    public UUID getId() { return id; }
    public SocialAudit getSocialAudit() { return socialAudit; }
    public void setSocialAudit(SocialAudit socialAudit) { this.socialAudit = socialAudit; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public AuditFindingSeverity getSeverity() { return severity; }
    public void setSeverity(AuditFindingSeverity severity) { this.severity = severity; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getObservation() { return observation; }
    public void setObservation(String observation) { this.observation = observation; }
    public String getRecommendation() { return recommendation; }
    public void setRecommendation(String recommendation) { this.recommendation = recommendation; }
    public String getEvidence() { return evidence; }
    public void setEvidence(String evidence) { this.evidence = evidence; }
}
