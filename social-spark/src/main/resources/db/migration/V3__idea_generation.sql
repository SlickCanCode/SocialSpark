ALTER TABLE brainstorm_idea_sources ADD COLUMN title_snapshot VARCHAR(200);
ALTER TABLE brainstorm_idea_sources ADD COLUMN excerpt_snapshot TEXT;

CREATE TABLE idea_suggestions (
    id UUID PRIMARY KEY,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    payload TEXT NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    saved_idea_id UUID REFERENCES brainstorm_ideas(id) ON DELETE CASCADE
);

CREATE INDEX ix_idea_suggestions_expiry ON idea_suggestions(expires_at);
CREATE INDEX ix_idea_suggestions_brand ON idea_suggestions(brand_id);
CREATE INDEX ix_idea_suggestions_saved_idea ON idea_suggestions(saved_idea_id);
