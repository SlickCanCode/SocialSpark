package com.slick.social_spark.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "dashboard_knowledge_snapshots", uniqueConstraints =
        @UniqueConstraint(name = "uq_dashboard_snapshot_brand_date", columnNames = {"brand_id", "snapshot_date"}))
public class DashboardKnowledgeSnapshot {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "brand_id", nullable = false)
    private UUID brandId;

    @Column(name = "snapshot_date", nullable = false)
    private LocalDate snapshotDate;

    @Column(nullable = false)
    private short score;

    @Column(name = "captured_at", nullable = false, updatable = false)
    private Instant capturedAt;

    protected DashboardKnowledgeSnapshot() {}

    public DashboardKnowledgeSnapshot(UUID brandId, LocalDate snapshotDate, short score) {
        this.brandId = brandId;
        this.snapshotDate = snapshotDate;
        this.score = score;
    }

    @PrePersist
    protected void onCreate() { capturedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getBrandId() { return brandId; }
    public LocalDate getSnapshotDate() { return snapshotDate; }
    public short getScore() { return score; }
    public void setScore(short score) { this.score = score; }
    public Instant getCapturedAt() { return capturedAt; }
}
