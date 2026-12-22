package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "social_authorizations", indexes = @Index(name = "ix_social_authorizations_brand", columnList = "brand_id, provider"))
public class SocialAuthorization extends AuditedEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "brand_id", nullable = false) private Brand brand;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private MetaLoginType provider;
    @Column(name = "external_principal_id", length = 255) private String externalPrincipalId;
    @Column(name = "access_token_ciphertext", nullable = false, columnDefinition = "text") private String accessTokenCiphertext;
    @Column(name = "granted_scopes", columnDefinition = "text") private String grantedScopes;
    @Column(name = "token_expires_at") private Instant tokenExpiresAt;
    public SocialAuthorization() {}
    public UUID getId() { return id; }
    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand = brand; }
    public MetaLoginType getProvider() { return provider; }
    public void setProvider(MetaLoginType provider) { this.provider = provider; }
    public String getExternalPrincipalId() { return externalPrincipalId; }
    public void setExternalPrincipalId(String externalPrincipalId) { this.externalPrincipalId = externalPrincipalId; }
    public String getAccessTokenCiphertext() { return accessTokenCiphertext; }
    public void setAccessTokenCiphertext(String accessTokenCiphertext) { this.accessTokenCiphertext = accessTokenCiphertext; }
    public String getGrantedScopes() { return grantedScopes; }
    public void setGrantedScopes(String grantedScopes) { this.grantedScopes = grantedScopes; }
    public Instant getTokenExpiresAt() { return tokenExpiresAt; }
    public void setTokenExpiresAt(Instant tokenExpiresAt) { this.tokenExpiresAt = tokenExpiresAt; }
}
