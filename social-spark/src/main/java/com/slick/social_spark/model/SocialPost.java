package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "social_posts", uniqueConstraints = @UniqueConstraint(name = "uq_social_post_account_external_id", columnNames = {"social_account_id", "external_post_id"}), indexes = @Index(name = "ix_social_posts_account_published", columnList = "social_account_id, published_at"))
public class SocialPost extends AuditedEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "social_account_id", nullable = false) private SocialAccount socialAccount;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "content_draft_id") private ContentDraft contentDraft;
    @Column(name = "external_post_id", nullable = false, length = 255) private String externalPostId;
    @Column(name = "post_type", length = 80) private String postType;
    @Column(name = "permalink", length = 2048) private String permalink;
    @Column(name = "caption", columnDefinition = "text") private String caption;
    @Column(name = "published_at") private Instant publishedAt;
    @Column(name = "platform_metadata", columnDefinition = "text") private String platformMetadata;
    protected SocialPost() {}
    public UUID getId() { return id; }
    public SocialAccount getSocialAccount() { return socialAccount; }
    public void setSocialAccount(SocialAccount socialAccount) { this.socialAccount = socialAccount; }
    public ContentDraft getContentDraft() { return contentDraft; }
    public void setContentDraft(ContentDraft contentDraft) { this.contentDraft = contentDraft; }
    public String getExternalPostId() { return externalPostId; }
    public void setExternalPostId(String externalPostId) { this.externalPostId = externalPostId; }
    public String getPostType() { return postType; }
    public void setPostType(String postType) { this.postType = postType; }
    public String getPermalink() { return permalink; }
    public void setPermalink(String permalink) { this.permalink = permalink; }
    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
    public String getPlatformMetadata() { return platformMetadata; }
    public void setPlatformMetadata(String platformMetadata) { this.platformMetadata = platformMetadata; }
}
