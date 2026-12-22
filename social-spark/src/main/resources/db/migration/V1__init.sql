-- SocialSpark initial schema (consolidated from V1..V18).
-- Standard SQL compatible with both PostgreSQL and H2.

-- ============================================================================
-- Brands & Authentication
-- ============================================================================

CREATE TABLE brands (
    id UUID PRIMARY KEY,
    email VARCHAR(320) NOT NULL,
    password_hash VARCHAR(100),
    google_subject VARCHAR(255),
    name VARCHAR(120) NOT NULL,
    description TEXT,
    website VARCHAR(2048),
    target_audience TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_brands_email UNIQUE (email),
    CONSTRAINT uq_brands_google_subject UNIQUE (google_subject)
);

CREATE TABLE brand_niches (
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    niche VARCHAR(120) NOT NULL,
    CONSTRAINT pk_brand_niches PRIMARY KEY (brand_id, position)
);

CREATE TABLE brand_goals (
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    goal TEXT NOT NULL,
    CONSTRAINT pk_brand_goals PRIMARY KEY (brand_id, position)
);

CREATE TABLE brand_challenges (
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    challenge VARCHAR(500) NOT NULL,
    CONSTRAINT pk_brand_challenges PRIMARY KEY (brand_id, position)
);

CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    family_id UUID NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    family_expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    consumed_at TIMESTAMP WITH TIME ZONE,
    revoked_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT ck_refresh_token_expiry CHECK (expires_at <= family_expires_at)
);

CREATE INDEX ix_refresh_tokens_brand ON refresh_tokens(brand_id);
CREATE INDEX ix_refresh_tokens_family ON refresh_tokens(family_id);
CREATE INDEX ix_refresh_tokens_family_expiry ON refresh_tokens(family_expires_at);

-- ============================================================================
-- Content Strategy & Channels
-- ============================================================================

CREATE TABLE content_types (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_content_types_brand ON content_types(brand_id);

CREATE TABLE content_pillars (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    content_type_id UUID REFERENCES content_types(id) ON DELETE SET NULL,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_content_pillars_brand ON content_pillars(brand_id);
CREATE INDEX ix_content_pillars_content_type ON content_pillars(content_type_id);

CREATE TABLE social_channels (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    platform VARCHAR(32) NOT NULL,
    handle VARCHAR(120),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_social_channel_brand_platform_handle UNIQUE (brand_id, platform, handle)
);

CREATE INDEX ix_social_channels_brand ON social_channels(brand_id);

CREATE TABLE post_templates (
    id UUID PRIMARY KEY,
    social_channel_id UUID NOT NULL REFERENCES social_channels(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    structure TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_post_templates_channel ON post_templates(social_channel_id);

-- ============================================================================
-- Journal, Conversations, Ideas & Drafts
-- ============================================================================

CREATE TABLE journal_entries (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    title VARCHAR(200),
    body TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_journal_entries_brand_occurred ON journal_entries(brand_id, occurred_at);
CREATE INDEX ix_journal_entries_brand_created ON journal_entries(brand_id, created_at DESC);

CREATE TABLE conversations (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    title VARCHAR(200),
    archived_at TIMESTAMP WITH TIME ZONE,
    next_message_sequence BIGINT NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_conversations_next_sequence CHECK (next_message_sequence >= 0)
);

CREATE INDEX ix_conversations_brand_updated ON conversations(brand_id, updated_at, id);

CREATE TABLE conversation_messages (
    id UUID PRIMARY KEY,
    conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
    sequence_number BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    model VARCHAR(100),
    tool_name VARCHAR(120),
    prompt_tokens INTEGER,
    completion_tokens INTEGER,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_conversation_message_sequence UNIQUE (conversation_id, sequence_number),
    CONSTRAINT ck_conversation_message_sequence CHECK (sequence_number >= 0),
    CONSTRAINT ck_conversation_message_prompt_tokens CHECK (prompt_tokens IS NULL OR prompt_tokens >= 0),
    CONSTRAINT ck_conversation_message_completion_tokens CHECK (completion_tokens IS NULL OR completion_tokens >= 0)
);

CREATE INDEX ix_conversation_messages_activity ON conversation_messages(conversation_id, role, created_at DESC);

CREATE TABLE brainstorm_ideas (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'CAPTURED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_brainstorm_ideas_brand_status ON brainstorm_ideas(brand_id, status);
CREATE INDEX ix_brainstorm_ideas_brand_created ON brainstorm_ideas(brand_id, created_at DESC);

CREATE TABLE brainstorm_idea_sources (
    id UUID PRIMARY KEY,
    brainstorm_idea_id UUID NOT NULL REFERENCES brainstorm_ideas(id) ON DELETE CASCADE,
    source_type VARCHAR(24) NOT NULL,
    journal_entry_id UUID REFERENCES journal_entries(id) ON DELETE CASCADE,
    conversation_id UUID REFERENCES conversations(id) ON DELETE CASCADE,
    brand_context_snapshot TEXT,
    CONSTRAINT ck_brainstorm_idea_source_type CHECK (source_type IN ('JOURNAL_ENTRY', 'CONVERSATION', 'BRAND_CONTEXT')),
    CONSTRAINT ck_brainstorm_idea_source_target CHECK (
        (source_type = 'JOURNAL_ENTRY' AND journal_entry_id IS NOT NULL AND conversation_id IS NULL AND brand_context_snapshot IS NULL)
        OR (source_type = 'CONVERSATION' AND journal_entry_id IS NULL AND conversation_id IS NOT NULL AND brand_context_snapshot IS NULL)
        OR (source_type = 'BRAND_CONTEXT' AND journal_entry_id IS NULL AND conversation_id IS NULL AND brand_context_snapshot IS NOT NULL)
    )
);

CREATE INDEX ix_brainstorm_idea_sources_idea ON brainstorm_idea_sources(brainstorm_idea_id);
CREATE INDEX ix_brainstorm_idea_sources_journal ON brainstorm_idea_sources(journal_entry_id);
CREATE INDEX ix_brainstorm_idea_sources_conversation ON brainstorm_idea_sources(conversation_id);

CREATE TABLE content_drafts (
    id UUID PRIMARY KEY,
    social_channel_id UUID NOT NULL REFERENCES social_channels(id) ON DELETE CASCADE,
    format VARCHAR(24) NOT NULL DEFAULT 'POST',
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    title VARCHAR(200),
    content TEXT NOT NULL,
    scheduled_for TIMESTAMP WITH TIME ZONE,
    approved_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_content_drafts_channel_status ON content_drafts(social_channel_id, status);
CREATE INDEX ix_content_drafts_channel_created ON content_drafts(social_channel_id, created_at DESC);
CREATE INDEX ix_content_drafts_channel_approved ON content_drafts(social_channel_id, status, approved_at DESC);

CREATE TABLE content_draft_pillars (
    content_draft_id UUID NOT NULL REFERENCES content_drafts(id) ON DELETE CASCADE,
    content_pillar_id UUID NOT NULL REFERENCES content_pillars(id) ON DELETE CASCADE,
    CONSTRAINT pk_content_draft_pillars PRIMARY KEY (content_draft_id, content_pillar_id)
);

CREATE INDEX ix_content_draft_pillars_pillar ON content_draft_pillars(content_pillar_id);

CREATE TABLE content_draft_types (
    content_draft_id UUID NOT NULL REFERENCES content_drafts(id) ON DELETE CASCADE,
    content_type_id UUID NOT NULL REFERENCES content_types(id) ON DELETE CASCADE,
    CONSTRAINT pk_content_draft_types PRIMARY KEY (content_draft_id, content_type_id)
);

CREATE INDEX ix_content_draft_types_type ON content_draft_types(content_type_id);

-- ============================================================================
-- Dashboard State & Activity
-- ============================================================================

CREATE TABLE brand_dashboard_states (
    brand_id UUID PRIMARY KEY REFERENCES brands(id) ON DELETE CASCADE,
    last_viewed_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE dashboard_knowledge_snapshots (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    snapshot_date DATE NOT NULL,
    score SMALLINT NOT NULL,
    captured_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_dashboard_knowledge_score CHECK (score BETWEEN 0 AND 100),
    CONSTRAINT uq_dashboard_snapshot_brand_date UNIQUE (brand_id, snapshot_date)
);

CREATE TABLE brand_login_activities (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_brand_login_activities_brand_time ON brand_login_activities(brand_id, occurred_at DESC);

-- ============================================================================
-- Connected Social Accounts, Metrics & Audits
-- ============================================================================

CREATE TABLE social_authorizations (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    provider VARCHAR(24) NOT NULL,
    external_principal_id VARCHAR(255),
    access_token_ciphertext TEXT NOT NULL,
    granted_scopes TEXT,
    token_expires_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_social_authorizations_brand ON social_authorizations(brand_id, provider);

CREATE TABLE social_accounts (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    authorization_id UUID REFERENCES social_authorizations(id) ON DELETE SET NULL,
    parent_account_id UUID REFERENCES social_accounts(id) ON DELETE SET NULL,
    platform VARCHAR(32) NOT NULL,
    external_account_id VARCHAR(255) NOT NULL,
    username VARCHAR(255),
    display_name VARCHAR(255),
    profile_url VARCHAR(2048),
    account_type VARCHAR(80),
    status VARCHAR(24) NOT NULL,
    granted_scopes TEXT,
    access_token_ciphertext TEXT,
    refresh_token_ciphertext TEXT,
    token_expires_at TIMESTAMP WITH TIME ZONE,
    last_synced_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_social_account_brand_platform_external_id UNIQUE (brand_id, platform, external_account_id)
);

CREATE INDEX ix_social_accounts_brand ON social_accounts(brand_id, platform);

CREATE TABLE social_oauth_flows (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    provider VARCHAR(24) NOT NULL,
    state_hash VARCHAR(64) UNIQUE,
    continuation_hash VARCHAR(64),
    access_token_ciphertext TEXT,
    granted_scopes TEXT,
    external_principal_id VARCHAR(255),
    token_expires_at TIMESTAMP WITH TIME ZONE,
    candidates_json TEXT,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    completed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_social_oauth_flows_expires ON social_oauth_flows(expires_at);

CREATE TABLE social_posts (
    id UUID PRIMARY KEY,
    social_account_id UUID NOT NULL REFERENCES social_accounts(id) ON DELETE CASCADE,
    content_draft_id UUID REFERENCES content_drafts(id) ON DELETE SET NULL,
    external_post_id VARCHAR(255) NOT NULL,
    post_type VARCHAR(80),
    permalink VARCHAR(2048),
    caption TEXT,
    published_at TIMESTAMP WITH TIME ZONE,
    platform_metadata TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_social_post_account_external_id UNIQUE (social_account_id, external_post_id)
);

CREATE INDEX ix_social_posts_account_published ON social_posts(social_account_id, published_at);

CREATE TABLE account_metric_snapshots (
    id UUID PRIMARY KEY,
    social_account_id UUID NOT NULL REFERENCES social_accounts(id) ON DELETE CASCADE,
    period_start TIMESTAMP WITH TIME ZONE,
    period_end TIMESTAMP WITH TIME ZONE,
    captured_at TIMESTAMP WITH TIME ZONE NOT NULL,
    followers BIGINT,
    following BIGINT,
    total_posts BIGINT,
    reach BIGINT,
    impressions BIGINT,
    profile_views BIGINT,
    engagements BIGINT,
    extra_metrics TEXT,
    CONSTRAINT ck_account_metric_period CHECK (period_start IS NULL OR period_end IS NULL OR period_start <= period_end)
);

CREATE INDEX ix_account_metrics_account_time ON account_metric_snapshots(social_account_id, captured_at);

CREATE TABLE post_metric_snapshots (
    id UUID PRIMARY KEY,
    social_post_id UUID NOT NULL REFERENCES social_posts(id) ON DELETE CASCADE,
    period_start TIMESTAMP WITH TIME ZONE,
    period_end TIMESTAMP WITH TIME ZONE,
    captured_at TIMESTAMP WITH TIME ZONE NOT NULL,
    views BIGINT,
    reach BIGINT,
    impressions BIGINT,
    likes BIGINT,
    comments BIGINT,
    shares BIGINT,
    saves BIGINT,
    engagements BIGINT,
    watch_time_seconds BIGINT,
    extra_metrics TEXT,
    CONSTRAINT ck_post_metric_period CHECK (period_start IS NULL OR period_end IS NULL OR period_start <= period_end)
);

CREATE INDEX ix_post_metrics_post_time ON post_metric_snapshots(social_post_id, captured_at);

CREATE TABLE social_audits (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    social_account_id UUID REFERENCES social_accounts(id) ON DELETE SET NULL,
    status VARCHAR(24) NOT NULL,
    period_start TIMESTAMP WITH TIME ZONE,
    period_end TIMESTAMP WITH TIME ZONE,
    summary TEXT,
    model VARCHAR(100),
    completed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_social_audit_period CHECK (period_start IS NULL OR period_end IS NULL OR period_start <= period_end)
);

CREATE INDEX ix_social_audits_brand_created ON social_audits(brand_id, created_at);

CREATE TABLE social_audit_findings (
    id UUID PRIMARY KEY,
    social_audit_id UUID NOT NULL REFERENCES social_audits(id) ON DELETE CASCADE,
    category VARCHAR(80) NOT NULL,
    severity VARCHAR(24) NOT NULL,
    title VARCHAR(200) NOT NULL,
    observation TEXT,
    recommendation TEXT NOT NULL,
    evidence TEXT
);

CREATE INDEX ix_audit_findings_audit ON social_audit_findings(social_audit_id);
