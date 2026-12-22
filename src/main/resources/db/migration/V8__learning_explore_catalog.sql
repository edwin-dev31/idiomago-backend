CREATE TABLE IF NOT EXISTS learning_situation (
    id BIGSERIAL PRIMARY KEY,
    slug VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(320) NOT NULL,
    icon VARCHAR(40) NOT NULL DEFAULT 'compass',
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS learning_expression (
    id BIGSERIAL PRIMARY KEY,
    situation_id BIGINT NOT NULL REFERENCES learning_situation(id) ON DELETE CASCADE,
    type VARCHAR(24) NOT NULL,
    language_code VARCHAR(16) NOT NULL DEFAULT 'en',
    expression VARCHAR(200) NOT NULL,
    base_verb VARCHAR(40),
    meaning_es VARCHAR(320) NOT NULL,
    literal_meaning VARCHAR(320),
    register VARCHAR(20) NOT NULL DEFAULT 'NEUTRAL',
    example_sentence TEXT NOT NULL,
    example_translation TEXT NOT NULL,
    nuance_note VARCHAR(400),
    audio_url VARCHAR(512),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_learning_expression_lang_expr_type UNIQUE (language_code, expression, type)
);

CREATE INDEX IF NOT EXISTS idx_learning_expression_situation ON learning_expression(situation_id);
CREATE INDEX IF NOT EXISTS idx_learning_expression_type ON learning_expression(type);
CREATE INDEX IF NOT EXISTS idx_learning_expression_base_verb ON learning_expression(base_verb);
