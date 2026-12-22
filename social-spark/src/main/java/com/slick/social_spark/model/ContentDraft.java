package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity @Table(name="content_drafts", indexes = {
        @Index(name="ix_content_drafts_channel_created", columnList="social_channel_id, created_at DESC"),
        @Index(name="ix_content_drafts_channel_approved", columnList="social_channel_id, status, approved_at DESC")
})
public class ContentDraft extends AuditedEntity {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="social_channel_id", nullable=false) private SocialChannel socialChannel;
    @ManyToMany(fetch=FetchType.LAZY)
    @JoinTable(name="content_draft_pillars",
            joinColumns=@JoinColumn(name="content_draft_id"),
            inverseJoinColumns=@JoinColumn(name="content_pillar_id"))
    private Set<ContentPillar> pillars = new LinkedHashSet<>();
    @ManyToMany(fetch=FetchType.LAZY)
    @JoinTable(name="content_draft_types",
            joinColumns=@JoinColumn(name="content_draft_id"),
            inverseJoinColumns=@JoinColumn(name="content_type_id"))
    private Set<ContentType> contentTypes = new LinkedHashSet<>();
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=24) private DraftFormat format=DraftFormat.POST;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=24) private DraftStatus status=DraftStatus.DRAFT;
    @Column(length=200) private String title;
    @Column(nullable=false, columnDefinition="text") private String content;
    @Column(name="scheduled_for") private Instant scheduledFor;
    @Column(name="approved_at") private Instant approvedAt;
    protected ContentDraft() {}
    public ContentDraft(SocialChannel socialChannel, DraftFormat format, String title, String content) {
        this.socialChannel=socialChannel; this.format=format; this.title=title; this.content=content;
    }
    public UUID getId() { return id; }
    public SocialChannel getSocialChannel() { return socialChannel; }
    public void setSocialChannel(SocialChannel socialChannel) { this.socialChannel=socialChannel; }
    public Set<ContentPillar> getPillars() { return Set.copyOf(pillars); }
    public void setPillars(Collection<ContentPillar> pillars) { this.pillars.clear(); if (pillars != null) this.pillars.addAll(pillars); }
    public Set<ContentType> getContentTypes() { return Set.copyOf(contentTypes); }
    public void setContentTypes(Collection<ContentType> contentTypes) { this.contentTypes.clear(); if (contentTypes != null) this.contentTypes.addAll(contentTypes); }
    public DraftFormat getFormat() { return format; }
    public void setFormat(DraftFormat format) { this.format=format; }
    public DraftStatus getStatus() { return status; }
    public void setStatus(DraftStatus status) {
        if (status == DraftStatus.APPROVED && this.status != DraftStatus.APPROVED) this.approvedAt = Instant.now();
        if (status != DraftStatus.APPROVED) this.approvedAt = null;
        this.status=status;
    }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title=title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content=content; }
    public Instant getScheduledFor() { return scheduledFor; }
    public void setScheduledFor(Instant scheduledFor) { this.scheduledFor=scheduledFor; }
    public Instant getApprovedAt() { return approvedAt; }
}
