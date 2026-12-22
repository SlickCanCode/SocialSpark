package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="journal_entries", indexes = {
        @Index(name="ix_journal_entries_brand_occurred", columnList="brand_id, occurred_at"),
        @Index(name="ix_journal_entries_brand_created", columnList="brand_id, created_at DESC")
})
public class JournalEntry extends AuditedEntity {
    public enum Source { TEXT, VOICE }

    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="brand_id", nullable=false) private Brand brand;
    @Column(name="occurred_at", nullable=false) private Instant occurredAt;
    @Column(length=200) private String title;
    @Column(nullable=false, columnDefinition="text") private String body;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 5)
    private Source source = Source.TEXT;

    protected JournalEntry() {}
    public JournalEntry(Brand brand, Instant occurredAt, String title, String body) { this.brand=brand; this.occurredAt=occurredAt; this.title=title; this.body=body; }
    public UUID getId() { return id; }
    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand=brand; }
    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt=occurredAt; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title=title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body=body; }
    public Source getSource() { return source; }
    public void setSource(Source source) { this.source = source; }
}
