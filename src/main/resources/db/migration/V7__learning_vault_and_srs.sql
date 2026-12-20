-- V7: Personal Learning Vault, Collections (Groups), and Spaced Repetition (SRS)

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS daily_goal INTEGER NOT NULL DEFAULT 15;

CREATE TABLE IF NOT EXISTS learning_items (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    item_type VARCHAR(20) NOT NULL DEFAULT 'WORD',
    source_language_code VARCHAR(15) NOT NULL,
    target_language_code VARCHAR(15) NOT NULL,
    source_text TEXT NOT NULL,
    translated_text TEXT NOT NULL,
    literal_translation TEXT,
    context_sentence TEXT,
    usage_note TEXT,
    personal_note TEXT,
    audio_url VARCHAR(500),
    study_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    mastery_status VARCHAR(20) NOT NULL DEFAULT 'NEW',
    ease_factor DOUBLE PRECISION NOT NULL DEFAULT 2.5,
    interval_days INTEGER NOT NULL DEFAULT 0,
    repetitions INTEGER NOT NULL DEFAULT 0,
    lapses INTEGER NOT NULL DEFAULT 0,
    next_review_at TIMESTAMP,
    last_reviewed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_learning_items_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_learning_items_user_study_review
    ON learning_items (user_id, study_enabled, next_review_at);

CREATE INDEX IF NOT EXISTS idx_learning_items_user_status
    ON learning_items (user_id, mastery_status);

CREATE TABLE IF NOT EXISTS collections (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    color VARCHAR(20),
    icon VARCHAR(40),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_collections_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uq_collections_user_name UNIQUE (user_id, name)
);

CREATE TABLE IF NOT EXISTS collection_items (
    collection_id BIGINT NOT NULL,
    learning_item_id BIGINT NOT NULL,
    PRIMARY KEY (collection_id, learning_item_id),
    CONSTRAINT fk_collection_items_collection FOREIGN KEY (collection_id) REFERENCES collections(id) ON DELETE CASCADE,
    CONSTRAINT fk_collection_items_item FOREIGN KEY (learning_item_id) REFERENCES learning_items(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS review_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    learning_item_id BIGINT NOT NULL,
    exercise_mode VARCHAR(30) NOT NULL,
    rating VARCHAR(10) NOT NULL,
    previous_interval_days INTEGER NOT NULL,
    new_interval_days INTEGER NOT NULL,
    previous_status VARCHAR(20) NOT NULL,
    new_status VARCHAR(20) NOT NULL,
    reviewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_review_logs_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_review_logs_item FOREIGN KEY (learning_item_id) REFERENCES learning_items(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_review_logs_user_reviewed_at
    ON review_logs (user_id, reviewed_at);
