CREATE TABLE player_campaigns (
    player_id    INTEGER      NOT NULL,
    campaign_id  TEXT         NOT NULL,
    status       TEXT         NOT NULL,

    PRIMARY KEY (player_id, campaign_id),
    CHECK (status IN ('LOCKED', 'AVAILABLE', 'IN_PROGRESS', 'COMPLETED')),
    FOREIGN KEY (player_id) REFERENCES players (id) ON DELETE CASCADE
)