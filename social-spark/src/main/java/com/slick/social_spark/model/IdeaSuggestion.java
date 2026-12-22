package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "idea_suggestions")
public class IdeaSuggestion {
    @Id private UUID id;

    @Column(name = "brand_id", nullable = false)
    private UUID brandId;

    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "saved_idea_id")
    private BrainstormIdea savedIdea;

    protected IdeaSuggestion() {}

    public IdeaSuggestion(UUID id, UUID brandId, String payload, Instant expiresAt) {
        this.id = id;
        this.brandId = brandId;
        this.payload = payload;
        this.expiresAt = expiresAt;
    }

    public String getPayload() { return payload; }
    public Instant getExpiresAt() { return expiresAt; }
    public BrainstormIdea getSavedIdea() { return savedIdea; }

    public void markSaved(BrainstormIdea idea) {
        savedIdea = idea;
    }
}
