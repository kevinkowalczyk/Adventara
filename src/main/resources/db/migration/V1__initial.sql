CREATE TABLE players (
    id              INTEGER PRIMARY KEY,
    uuid            TEXT NOT NULL UNIQUE,
    CHECK (length(uuid) = 36)
);

CREATE TABLE questStatus (
    player_id       INTEGER         NOT NULL,
    quest_name      varchar[255],
    quest_status    varchar[255]    NOT NULL,
    quest_type      varchar[255]    NOT NULL,
    PRIMARY KEY (player_id, quest_name),
    CHECK (quest_status IN ('LOCKED', 'UNLOCKED', 'ACTIVE', 'COMPLETED', 'READY')),
    FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE
)