package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.util.Collection;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "content_types", indexes = @Index(name = "ix_content_types_brand", columnList = "brand_id"))
public class ContentType extends AuditedEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "brand_id", nullable = false) private Brand brand;
    @Column(nullable = false, length = 120) private String name;
    @Column(columnDefinition = "text") private String description;
    @OneToMany(mappedBy = "contentType", fetch = FetchType.LAZY)
    private Set<ContentPillar> pillars = new LinkedHashSet<>();

    protected ContentType() {}
    public ContentType(Brand brand, String name, String description) { this.brand=brand; this.name=name; this.description=description; }
    public UUID getId() { return id; }
    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand=brand; }
    public String getName() { return name; }
    public void setName(String name) { this.name=name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description=description; }
    public Set<ContentPillar> getPillars() { return Set.copyOf(pillars); }
    public void setPillars(Collection<ContentPillar> nextPillars) {
        for (ContentPillar pillar : new ArrayList<>(pillars)) {
            if (nextPillars == null || !nextPillars.contains(pillar)) pillar.setContentType(null);
        }
        pillars.clear();
        if (nextPillars != null) {
            for (ContentPillar pillar : nextPillars) {
                pillar.setContentType(this);
                pillars.add(pillar);
            }
        }
    }
}
