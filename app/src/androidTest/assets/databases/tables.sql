CREATE TABLE IF NOT EXISTS `languages` (
    `code` TEXT NOT NULL,
    `name` TEXT NOT NULL,
    `flag` TEXT NOT NULL,
    `active` INTEGER NOT NULL DEFAULT 0,
    `downloaded` INTEGER NOT NULL DEFAULT 0,
    `version` INTEGER NOT NULL DEFAULT 1,
    PRIMARY KEY(`code`)
);

CREATE TABLE IF NOT EXISTS `courses` (
    `id` TEXT NOT NULL,
    `language_code` TEXT NOT NULL,
    `level` TEXT NOT NULL,
    `custom_name` TEXT,
    `topics` TEXT NOT NULL,
    `deck_size` INTEGER NOT NULL,
    `order` TEXT NOT NULL,
    `frequency_tier` TEXT NOT NULL,
    `active_topic` TEXT NOT NULL,
    `active` INTEGER NOT NULL,
    `started_at` INTEGER NOT NULL,
    PRIMARY KEY(`id`),
    FOREIGN KEY(`language_code`) REFERENCES `languages`(`code`) ON UPDATE NO ACTION ON DELETE RESTRICT
);

CREATE UNIQUE INDEX IF NOT EXISTS `index_courses_language_code_level` ON `courses` (`language_code`, `level`, `custom_name`);

CREATE TABLE IF NOT EXISTS `dictionary` (
    `lexeme_code` TEXT NOT NULL,
    `language_code` TEXT NOT NULL,
    `lexeme` TEXT NOT NULL,
    `pos` TEXT,
    `ipa` TEXT,
    `definition` TEXT,
    `level` TEXT NOT NULL,
    `topic` TEXT NOT NULL,
    `frequency` INTEGER NOT NULL,
    PRIMARY KEY(`lexeme_code`, `language_code`),
    FOREIGN KEY(`language_code`) REFERENCES `languages`(`code`) ON UPDATE NO ACTION ON DELETE RESTRICT
);

ALTER TABLE dictionary ADD COLUMN custom_collection_id TEXT;

-- Index for filtering by level, topic, and frequency
CREATE INDEX IF NOT EXISTS `index_dictionary_language_code_level_topic_frequency`
ON `dictionary` (`language_code`, `level`, `topic`, `frequency`);

-- Index for lexeme and language lookups
CREATE INDEX IF NOT EXISTS `index_dictionary_lexeme_code_language_code`
ON `dictionary` (`lexeme_code`, `language_code`);

CREATE TABLE IF NOT EXISTS `progresses` (
    `id` TEXT NOT NULL,
    `course_id` TEXT NOT NULL,
    `lexeme_code` TEXT NOT NULL,
    `language_code` TEXT NOT NULL,
    `status` TEXT NOT NULL,
    `last_review` INTEGER NOT NULL,
    `interval` INTEGER NOT NULL,
    `streak` INTEGER NOT NULL,
    `next_review` INTEGER,
    `status_updated_at` INTEGER,
    PRIMARY KEY(`id`),
    FOREIGN KEY(`lexeme_code`, `language_code`) REFERENCES `dictionary`(`lexeme_code`, `language_code`) ON UPDATE NO ACTION ON DELETE RESTRICT,
    FOREIGN KEY(`course_id`) REFERENCES `courses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
);

-- Unique index for lexeme status
CREATE UNIQUE INDEX IF NOT EXISTS `index_progresses_lexeme_code_status`
ON `progresses` (`lexeme_code`, `status`);

-- Index for SRS (Spaced Repetition) queries
CREATE INDEX IF NOT EXISTS `index_progresses_status_next_review`
ON `progresses` (`status`, `next_review`);

-- Index for history/sorting
CREATE INDEX IF NOT EXISTS `index_progresses_status_updated_at`
ON `progresses` (`status_updated_at`);

CREATE TABLE IF NOT EXISTS `settings` (
    `id` TEXT NOT NULL,
    `language` TEXT NOT NULL,
    PRIMARY KEY(`id`)
);

