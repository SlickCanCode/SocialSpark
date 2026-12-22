package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity @Table(name="brainstorm_ideas", indexes = {
        @Index(name = "ix_brainstorm_ideas_brand_status", columnList = "brand_id, status"),
        @Index(name = "ix_brainstorm_ideas_brand_created", columnList = "brand_id, created_at DESC")
})
public class BrainstormIdea extends AuditedEntity {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="brand_id", nullable=false) private Brand brand;
    @Column(nullable=false, length=200) private String title;
    @Column(nullable=false, columnDefinition="text") private String body;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=24) private IdeaStatus status=IdeaStatus.CAPTURED;
    @OneToMany(mappedBy = "brainstormIdea", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<BrainstormIdeaSource> sources = new LinkedHashSet<>();
    protected BrainstormIdea() {}
    public BrainstormIdea(Brand brand, String title, String body) { this.brand=brand; this.title=title; this.body=body; }
    public UUID getId() { return id; }
    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand=brand; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title=title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body=body; }
    public IdeaStatus getStatus() { return status; }
    public void setStatus(IdeaStatus status) { this.status=status; }
    public Set<BrainstormIdeaSource> getSources() { return Set.copyOf(sources); }
    public void addSource(BrainstormIdeaSource source) { this.sources.add(source); }
    public void removeSource(BrainstormIdeaSource source) { this.sources.remove(source); }
}
