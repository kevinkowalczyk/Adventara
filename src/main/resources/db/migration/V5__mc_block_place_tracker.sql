CREATE TABLE worlds (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    uuid TEXT NOT NULL UNIQUE
);

CREATE TABLE placed_blocks (
    world_id INTEGER NOT NULL,
    chunk_key INTEGER NOT NULL,
    blocks BLOB NOT NULL,

    PRIMARY KEY (world_id, chunk_key),

    FOREIGN KEY (world_id)
        REFERENCES worlds(id)
        ON DELETE CASCADE
);