CREATE TABLE quest_progress (
    player_id           INTEGER NOT NULL,
    quest_definition_id INTEGER NOT NULL,
    objective_key       VARCHAR(255) NOT NULL,
    current_progress    INTEGER NOT NULL DEFAULT 0,
    milestone           VARCHAR(50) NOT NULL,

    CHECK (current_progress >= 0),
    CHECK (milestone IN ('NONE', 'QUARTER', 'HALF', 'THREE_QUARTERS', 'DONE')),
    PRIMARY KEY (player_id, quest_definition_id, objective_key),

    FOREIGN KEY (player_id)
        REFERENCES players(id)
        ON DELETE CASCADE,

    FOREIGN KEY (quest_definition_id)
        REFERENCES quest_definitions(id)
        ON DELETE CASCADE
);
