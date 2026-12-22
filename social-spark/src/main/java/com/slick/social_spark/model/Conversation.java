package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "conversations", indexes = {
        @Index(name = "ix_conversations_brand_updated", columnList = "brand_id, updated_at, id")
})
public class Conversation extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false)
    private Brand brand;

    @Column(length = 200)
    private String title;

    @Column(name = "archived_at")
    private Instant archivedAt;

    @Column(name = "next_message_sequence", nullable = false)
    private long nextMessageSequence;

    @Version
    @Column(nullable = false)
    private long version;

    protected Conversation() {}

    public Conversation(Brand brand, String title) {
        this.brand = brand;
        this.title = title;
    }

    /** Call while holding a write lock for this conversation. */
    public long allocateMessageSequence() {
        return nextMessageSequence++;
    }

    public void archive(Instant archivedAt) { this.archivedAt = archivedAt; }
    public void unarchive() { this.archivedAt = null; }

    public UUID getId() { return id; }
    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand = brand; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Instant getArchivedAt() { return archivedAt; }
    public long getNextMessageSequence() { return nextMessageSequence; }
    public long getVersion() { return version; }
}
