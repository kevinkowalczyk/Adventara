CREATE TABLE player_campaigns (
    player_id    INTEGER      NOT NULL,
    campaign_id  VARCHAR(255) NOT NULL,
    status       VARCHAR(50)  NOT NULL,

    PRIMARY KEY (player_id, campaign_id),
    CHECK (status IN ('LOCKED', 'AVAILABLE', 'IN_PROGRESS', 'COMPLETED')),
    FOREIGN KEY (player_id) REFERENCES players (id) ON DELETE CASCADE
);

CREATE TABLE player_tracked_campaign (
    player_id    INTEGER  NOT NULL,
    campaign_id  VARCHAR(255) NOT NULL,

    PRIMARY KEY (player_id),
    FOREIGN KEY (player_id, campaign_id)
        REFERENCES player_campaigns (player_id, campaign_id) ON DELETE CASCADE
);
