CREATE TABLE players (
    id              INTEGER PRIMARY KEY,
    uuid            VARCHAR(36) NOT NULL UNIQUE,
    CHECK (length(uuid) = 36)
);

CREATE TABLE quest_definitions (
    id          INTEGER PRIMARY KEY,
    quest_key   VARCHAR(255) NOT NULL UNIQUE,
    quest_name  VARCHAR(255) NOT NULL,
    quest_type  VARCHAR(50)  NOT NULL,
    deprecated  INTEGER NOT NULL DEFAULT 0,

    CHECK (deprecated IN (0, 1))
);

CREATE TABLE quest_status (
    player_id              INTEGER NOT NULL,
    quest_definition_id    INTEGER NOT NULL,
    quest_status           VARCHAR(50) NOT NULL,

    PRIMARY KEY (player_id, quest_definition_id),

    CHECK (quest_status IN (
        'LOCKED',
        'UNLOCKED',
        'ACTIVE',
        'COMPLETED',
        'READY'
    )),

    FOREIGN KEY (player_id)
        REFERENCES players(id)
        ON DELETE CASCADE,

    FOREIGN KEY (quest_definition_id)
        REFERENCES quest_definitions(id)
        ON DELETE CASCADE
);
