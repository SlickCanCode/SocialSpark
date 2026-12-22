package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.util.UUID;

@Entity @Table(name="post_templates")
public class PostTemplate extends AuditedEntity {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="social_channel_id", nullable=false) private SocialChannel socialChannel;
    @Column(nullable=false, length=120) private String name;
    @Column(columnDefinition="text") private String description;
    @Column(columnDefinition="text") private String structure;
    protected PostTemplate() {}
    public PostTemplate(SocialChannel socialChannel, String name, String description, String structure) { this.socialChannel=socialChannel; this.name=name; this.description=description; this.structure=structure; }
    public UUID getId() { return id; }
    public SocialChannel getSocialChannel() { return socialChannel; }
    public void setSocialChannel(SocialChannel socialChannel) { this.socialChannel=socialChannel; }
    public String getName() { return name; }
    public void setName(String name) { this.name=name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description=description; }
    public String getStructure() { return structure; }
    public void setStructure(String structure) { this.structure=structure; }
}
