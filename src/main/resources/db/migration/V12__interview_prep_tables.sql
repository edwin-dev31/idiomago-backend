CREATE TABLE IF NOT EXISTS interview_activity (
    id BIGSERIAL PRIMARY KEY,
    slug VARCHAR(100) NOT NULL UNIQUE,
    domain VARCHAR(40) NOT NULL DEFAULT 'SOFTWARE_DEV',
    role_focus VARCHAR(24) NOT NULL DEFAULT 'GENERAL',
    category VARCHAR(24) NOT NULL,
    activity_type VARCHAR(24) NOT NULL,
    level VARCHAR(8) NOT NULL DEFAULT 'B1',
    language_code VARCHAR(16) NOT NULL DEFAULT 'en',
    native_language_code VARCHAR(16) NOT NULL DEFAULT 'es',
    title VARCHAR(160) NOT NULL,
    prompt_es TEXT NOT NULL,
    prompt_target TEXT,
    sample_answer TEXT NOT NULL,
    sample_answer_es TEXT,
    tip_es VARCHAR(400),
    payload_json TEXT NOT NULL DEFAULT '{}',
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_interview_activity_filters
    ON interview_activity (domain, role_focus, category, activity_type);

CREATE TABLE IF NOT EXISTS user_interview_progress (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    activity_id BIGINT NOT NULL REFERENCES interview_activity(id) ON DELETE CASCADE,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    best_score INTEGER NOT NULL DEFAULT 0,
    attempts INTEGER NOT NULL DEFAULT 0,
    last_answer TEXT,
    completed_at TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_user_interview_activity UNIQUE (user_id, activity_id)
);

CREATE INDEX IF NOT EXISTS idx_user_interview_progress_user
    ON user_interview_progress (user_id);
