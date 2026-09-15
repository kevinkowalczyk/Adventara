CREATE TABLE skills (
    player_id           INTEGER         NOT NULL,
    skill_type          varchar[255]    NOT NULL,
    current_level       INTEGER         NOT NULL,
    current_experience  INTEGER         NOT NULL,
    PRIMARY KEY (player_id, skill_type),
    FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE
)
