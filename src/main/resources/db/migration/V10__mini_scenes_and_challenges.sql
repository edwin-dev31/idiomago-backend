CREATE TABLE IF NOT EXISTS learning_scene (
    id BIGSERIAL PRIMARY KEY,
    situation_id BIGINT NOT NULL REFERENCES learning_situation(id) ON DELETE CASCADE,
    slug VARCHAR(80) NOT NULL UNIQUE,
    title VARCHAR(160) NOT NULL,
    level VARCHAR(8) NOT NULL DEFAULT 'B1',
    scene_type VARCHAR(20) NOT NULL DEFAULT 'DIALOGUE',
    summary VARCHAR(360) NOT NULL,
    language_code VARCHAR(16) NOT NULL DEFAULT 'en',
    lines_json TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_learning_scene_situation ON learning_scene(situation_id);
CREATE INDEX IF NOT EXISTS idx_learning_scene_level ON learning_scene(level);

CREATE TABLE IF NOT EXISTS learning_challenge (
    id BIGSERIAL PRIMARY KEY,
    situation_id BIGINT REFERENCES learning_situation(id) ON DELETE SET NULL,
    slug VARCHAR(80) NOT NULL UNIQUE,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(360) NOT NULL,
    challenge_type VARCHAR(32) NOT NULL,
    target_count INT NOT NULL DEFAULT 5,
    icon VARCHAR(40) NOT NULL DEFAULT 'trophy',
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS user_challenge_progress (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    challenge_id BIGINT NOT NULL REFERENCES learning_challenge(id) ON DELETE CASCADE,
    current_count INT NOT NULL DEFAULT 0,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    completed_at TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_user_challenge UNIQUE (user_id, challenge_id)
);

CREATE INDEX IF NOT EXISTS idx_user_challenge_progress_user ON user_challenge_progress(user_id);
