package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "social_oauth_flows", indexes = @Index(name = "ix_social_oauth_flows_expires", columnList = "expires_at"))
public class SocialOAuthFlow {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "brand_id", nullable = false) private Brand brand;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private MetaLoginType provider;
    @Column(name = "state_hash", unique = true, length = 64) private String stateHash;
    @Column(name = "continuation_hash", length = 64) private String continuationHash;
    @Column(name = "access_token_ciphertext", columnDefinition = "text") private String accessTokenCiphertext;
    @Column(name = "granted_scopes", columnDefinition = "text") private String grantedScopes;
    @Column(name = "external_principal_id", length = 255) private String externalPrincipalId;
    @Column(name = "token_expires_at") private Instant tokenExpiresAt;
    @Column(name = "candidates_json", columnDefinition = "text") private String candidatesJson;
    @Column(name = "expires_at", nullable = false) private Instant expiresAt;
    @Column(name = "completed_at") private Instant completedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    public SocialOAuthFlow() {}
    public UUID getId() { return id; }
    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand = brand; }
    public MetaLoginType getProvider() { return provider; }
    public void setProvider(MetaLoginType provider) { this.provider = provider; }
    public String getStateHash() { return stateHash; }
    public void setStateHash(String stateHash) { this.stateHash = stateHash; }
    public String getContinuationHash() { return continuationHash; }
    public void setContinuationHash(String continuationHash) { this.continuationHash = continuationHash; }
    public String getAccessTokenCiphertext() { return accessTokenCiphertext; }
    public void setAccessTokenCiphertext(String accessTokenCiphertext) { this.accessTokenCiphertext = accessTokenCiphertext; }
    public String getGrantedScopes() { return grantedScopes; }
    public void setGrantedScopes(String grantedScopes) { this.grantedScopes = grantedScopes; }
    public String getExternalPrincipalId() { return externalPrincipalId; }
    public void setExternalPrincipalId(String externalPrincipalId) { this.externalPrincipalId = externalPrincipalId; }
    public Instant getTokenExpiresAt() { return tokenExpiresAt; }
    public void setTokenExpiresAt(Instant tokenExpiresAt) { this.tokenExpiresAt = tokenExpiresAt; }
    public String getCandidatesJson() { return candidatesJson; }
    public void setCandidatesJson(String candidatesJson) { this.candidatesJson = candidatesJson; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public Instant getCreatedAt() { return createdAt; }
    @PrePersist protected void onCreate() { createdAt = Instant.now(); }
}
