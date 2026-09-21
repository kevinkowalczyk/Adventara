CREATE TABLE player_discovered_structures (
    player_id       INTEGER     NOT NULL,
    world_id        INTEGER     NOT NULL,
    structure_type  VARCHAR(64) NOT NULL,
    origin_key      BIGINT      NOT NULL,
    discovered_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (player_id, world_id, structure_type, origin_key),

    FOREIGN KEY (player_id)
        REFERENCES players(id)
        ON DELETE CASCADE,

    FOREIGN KEY (world_id)
        REFERENCES worlds(id)
        ON DELETE CASCADE
);
