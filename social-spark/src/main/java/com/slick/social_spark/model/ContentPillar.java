package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.util.UUID;

@Entity @Table(name = "content_pillars", indexes = @Index(name = "ix_content_pillars_content_type", columnList = "content_type_id"))
public class ContentPillar extends AuditedEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name="brand_id", nullable=false) private Brand brand;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name="content_type_id") private ContentType contentType;
    @Column(nullable=false, length=120) private String name;
    @Column(columnDefinition="text") private String description;
    protected ContentPillar() {}
    public ContentPillar(Brand brand, String name, String description) { this.brand=brand; this.name=name; this.description=description; }
    public ContentPillar(Brand brand, ContentType contentType, String name, String description) { this.brand=brand; this.contentType=contentType; this.name=name; this.description=description; }
    public UUID getId() { return id; }
    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand=brand; }
    public ContentType getContentType() { return contentType; }
    public void setContentType(ContentType contentType) { this.contentType=contentType; }
    public String getName() { return name; }
    public void setName(String name) { this.name=name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description=description; }
}
