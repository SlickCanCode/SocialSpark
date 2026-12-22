package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "social_accounts", uniqueConstraints = {
        @UniqueConstraint(name = "uq_social_account_brand_platform_external_id", columnNames = {"brand_id", "platform", "external_account_id"})
}, indexes = @Index(name = "ix_social_accounts_brand", columnList = "brand_id, platform"))
public class SocialAccount extends AuditedEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "brand_id", nullable = false) private Brand brand;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "authorization_id") private SocialAuthorization authorization;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "parent_account_id") private SocialAccount parentAccount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private SocialPlatform platform;
    @Column(name = "external_account_id", nullable = false, length = 255) private String externalAccountId;
    @Column(name = "username", length = 255) private String username;
    @Column(name = "display_name", length = 255) private String displayName;
    @Column(name = "profile_url", length = 2048) private String profileUrl;
    @Column(name = "account_type", length = 80) private String accountType;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private SocialAccountStatus status = SocialAccountStatus.CONNECTED;
    @Column(name = "granted_scopes", columnDefinition = "text") private String grantedScopes;
    // Page-level tokens differ from the shared authorization token; encrypt before persistence.
    @Column(name = "access_token_ciphertext", columnDefinition = "text") private String accessTokenCiphertext;
    @Column(name = "refresh_token_ciphertext", columnDefinition = "text") private String refreshTokenCiphertext;
    @Column(name = "token_expires_at") private Instant tokenExpiresAt;
    @Column(name = "last_synced_at") private Instant lastSyncedAt;

    public SocialAccount() {}
    public UUID getId() { return id; }
    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand = brand; }
    public SocialAuthorization getAuthorization() { return authorization; }
    public void setAuthorization(SocialAuthorization authorization) { this.authorization = authorization; }
    public SocialAccount getParentAccount() { return parentAccount; }
    public void setParentAccount(SocialAccount parentAccount) { this.parentAccount = parentAccount; }
    public SocialPlatform getPlatform() { return platform; }
    public void setPlatform(SocialPlatform platform) { this.platform = platform; }
    public String getExternalAccountId() { return externalAccountId; }
    public void setExternalAccountId(String externalAccountId) { this.externalAccountId = externalAccountId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getProfileUrl() { return profileUrl; }
    public void setProfileUrl(String profileUrl) { this.profileUrl = profileUrl; }
    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }
    public SocialAccountStatus getStatus() { return status; }
    public void setStatus(SocialAccountStatus status) { this.status = status; }
    public String getGrantedScopes() { return grantedScopes; }
    public void setGrantedScopes(String grantedScopes) { this.grantedScopes = grantedScopes; }
    public String getAccessTokenCiphertext() { return accessTokenCiphertext; }
    public void setAccessTokenCiphertext(String accessTokenCiphertext) { this.accessTokenCiphertext = accessTokenCiphertext; }
    public String getRefreshTokenCiphertext() { return refreshTokenCiphertext; }
    public void setRefreshTokenCiphertext(String refreshTokenCiphertext) { this.refreshTokenCiphertext = refreshTokenCiphertext; }
    public Instant getTokenExpiresAt() { return tokenExpiresAt; }
    public void setTokenExpiresAt(Instant tokenExpiresAt) { this.tokenExpiresAt = tokenExpiresAt; }
    public Instant getLastSyncedAt() { return lastSyncedAt; }
    public void setLastSyncedAt(Instant lastSyncedAt) { this.lastSyncedAt = lastSyncedAt; }
}
