package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity @Table(name = "brands")
public class Brand extends AuditedEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, unique = true, length = 320) private String email;
    @Column(name = "password_hash", length = 100) private String passwordHash;
    @Column(name = "google_subject", unique = true, length = 255) private String googleSubject;
    @Column(nullable = false, length = 120) private String name;
    @Column(columnDefinition = "text") private String description;
    @Column(length = 2048) private String website;
    @Column(name = "target_audience", columnDefinition = "text") private String targetAudience;
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "brand_niches", joinColumns = @JoinColumn(name = "brand_id"))
    @OrderColumn(name = "position")
    @Column(name = "niche", nullable = false, length = 120)
    private List<String> niches = new ArrayList<>();
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "brand_goals", joinColumns = @JoinColumn(name = "brand_id"))
    @OrderColumn(name = "position")
    @Column(name = "goal", nullable = false, columnDefinition = "text")
    private List<String> goals = new ArrayList<>();
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "brand_challenges", joinColumns = @JoinColumn(name = "brand_id"))
    @OrderColumn(name = "position")
    @Column(name = "challenge", nullable = false, length = 500)
    private List<String> challenges = new ArrayList<>();
    protected Brand() {}
    public Brand(String name, String description) { this.name=name; this.description=description; }
    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email=email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash=passwordHash; }
    public String getGoogleSubject() { return googleSubject; }
    public void setGoogleSubject(String googleSubject) { this.googleSubject=googleSubject; }
    public String getName() { return name; }
    public void setName(String name) { this.name=name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description=description; }
    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website=website; }
    public String getTargetAudience() { return targetAudience; }
    public void setTargetAudience(String targetAudience) { this.targetAudience=targetAudience; }
    public List<String> getNiches() { return List.copyOf(niches); }
    public void setNiches(List<String> niches) {
        this.niches.clear();
        if (niches != null) this.niches.addAll(niches);
    }
    public List<String> getGoals() { return List.copyOf(goals); }
    public void setGoals(List<String> goals) {
        this.goals.clear();
        if (goals != null) this.goals.addAll(goals);
    }
    public List<String> getChallenges() { return List.copyOf(challenges); }
    public void setChallenges(List<String> challenges) {
        this.challenges.clear();
        if (challenges != null) this.challenges.addAll(challenges);
    }
}
