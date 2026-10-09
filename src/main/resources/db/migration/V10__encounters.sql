CREATE TABLE encounter_definitions (
    id INTEGER NOT NULL,
    encounter_key VARCHAR(255) NOT NULL UNIQUE ,
    PRIMARY KEY(id)
);

CREATE TABLE encounter_status (
    player_id INTEGER NOT NULL,
    encounter_status VARCHAR(50) NOT NULL,
    encounter_definition_id INTEGER NOT NULL,

    PRIMARY KEY (player_id, encounter_definition_id),

    CHECK (encounter_status IN ('INCOMPLETE', 'FAILED', 'COMPLETED')),

    FOREIGN KEY (player_id)
        REFERENCES players(id)
        ON DELETE CASCADE,

    FOREIGN KEY (encounter_definition_id)
        REFERENCES encounter_definitions(id)
        ON DELETE CASCADE
);
