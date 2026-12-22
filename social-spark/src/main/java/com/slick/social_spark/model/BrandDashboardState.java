package com.slick.social_spark.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "brand_dashboard_states")
public class BrandDashboardState {
    @Id
    @Column(name = "brand_id")
    private UUID brandId;

    @Column(name = "last_viewed_at")
    private Instant lastViewedAt;

    protected BrandDashboardState() {}

    public BrandDashboardState(UUID brandId, Instant lastViewedAt) {
        this.brandId = brandId;
        this.lastViewedAt = lastViewedAt;
    }

    public UUID getBrandId() { return brandId; }
    public Instant getLastViewedAt() { return lastViewedAt; }
    public void setLastViewedAt(Instant lastViewedAt) { this.lastViewedAt = lastViewedAt; }
}
