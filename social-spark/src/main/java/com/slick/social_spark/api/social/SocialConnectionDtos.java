package com.slick.social_spark.api.social;

import com.slick.social_spark.model.SocialAccount;
import com.slick.social_spark.model.SocialPlatform;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SocialConnectionDtos {
    private SocialConnectionDtos() {}
    public record AuthorizationResponse(String authorizationUrl) {}
    public record CompleteConnectionRequest(List<String> accountIds) {}
    public record Candidate(String accountId, SocialPlatform platform, String username, String displayName,
            String profileUrl, String accountType, String parentAccountId, String parentDisplayName) {}
    public record CandidateResponse(UUID flowId, String provider, Instant expiresAt, List<Candidate> accounts) {}
    public record ConnectedAccountResponse(UUID id, SocialPlatform platform, String externalAccountId,
            String username, String displayName, String profileUrl, String accountType, Instant createdAt) {
        public static ConnectedAccountResponse from(SocialAccount account) {
            return new ConnectedAccountResponse(account.getId(), account.getPlatform(), account.getExternalAccountId(),
                    account.getUsername(), account.getDisplayName(), account.getProfileUrl(), account.getAccountType(), account.getCreatedAt());
        }
    }
}
