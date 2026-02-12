create table languages
(
    code       TEXT    not null
        primary key,
    name       TEXT    not null,
    flag       TEXT    not null,
    active     INTEGER not null,
    downloaded INTEGER not null,
    version    INTEGER not null
);

create table courses
(
    id             TEXT    not null
        primary key,
    language_code  TEXT    not null
        references languages
            on delete restrict,
    level          TEXT    not null,
    topics         TEXT    not null,
    deck_size      INTEGER not null,
    "order"        TEXT    not null,
    frequency_tier TEXT    not null,
    active_topic   TEXT    not null,
    active         INTEGER not null,
    started_at     INTEGER not null
);

create unique index index_courses_language_code_level
    on courses (language_code, level);

create table dictionary
(
    lexeme_code   TEXT    not null,
    language_code TEXT    not null
        references languages
            on delete restrict,
    lexeme        TEXT    not null,
    pos           TEXT,
    ipa           TEXT,
    definition    TEXT,
    level         TEXT    not null,
    topic         TEXT    not null,
    frequency     INTEGER not null,
    primary key (lexeme_code, language_code)
);

create index index_dictionary_language_code_level_topic_frequency
    on dictionary (language_code, level, topic, frequency);

create index index_dictionary_lexeme_code_language_code
    on dictionary (lexeme_code, language_code);

create table progresses
(
    id                TEXT    not null
        primary key,
    course_id         TEXT    not null
        references courses
            on delete cascade,
    lexeme_code       TEXT    not null,
    language_code     TEXT    not null,
    status            TEXT    not null,
    last_review       INTEGER not null,
    interval          INTEGER not null,
    streak            INTEGER not null,
    next_review       INTEGER,
    status_updated_at INTEGER,
    foreign key (lexeme_code, language_code) references dictionary
        on delete restrict
);

create unique index index_progresses_lexeme_code_status
    on progresses (lexeme_code, status);

create index index_progresses_status_next_review
    on progresses (status, next_review);

create index index_progresses_status_updated_at
    on progresses (status_updated_at);

create table settings
(
    id       TEXT not null primary key,
    language TEXT not null
);

