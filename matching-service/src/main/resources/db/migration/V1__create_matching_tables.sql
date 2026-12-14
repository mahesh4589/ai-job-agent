CREATE TABLE match_resume_profiles (
    resume_id UUID PRIMARY KEY,
    owner_id VARCHAR(160) NOT NULL,
    skills_json TEXT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_match_resume_owner ON match_resume_profiles(owner_id);

CREATE TABLE match_job_postings (
    job_id UUID PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    company VARCHAR(200) NOT NULL,
    location VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    url VARCHAR(2048),
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE job_matches (
    id UUID PRIMARY KEY,
    resume_id UUID NOT NULL,
    owner_id VARCHAR(160) NOT NULL,
    job_id UUID NOT NULL,
    job_title VARCHAR(200) NOT NULL,
    company_name VARCHAR(200) NOT NULL,
    url VARCHAR(2048),
    score INTEGER NOT NULL CHECK (score BETWEEN 0 AND 100),
    matched_skills_json TEXT NOT NULL,
    required_skills_json TEXT NOT NULL,
    missing_skills_json TEXT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_match_resume_job UNIQUE (resume_id, job_id)
);
CREATE INDEX ix_matches_owner_score ON job_matches(owner_id, score DESC);

CREATE TABLE matching_outbox_events (
    id UUID PRIMARY KEY,
    topic VARCHAR(200) NOT NULL,
    message_key VARCHAR(160) NOT NULL,
    payload TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ,
    attempts INTEGER NOT NULL DEFAULT 0,
    last_error VARCHAR(500)
);
CREATE INDEX ix_matching_outbox_pending ON matching_outbox_events(published_at, created_at);
