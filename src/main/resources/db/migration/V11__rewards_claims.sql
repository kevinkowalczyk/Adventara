CREATE TABLE reward_claims (
    claim_id    VARCHAR(36)  NOT NULL PRIMARY KEY,
    player_id   INTEGER      NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    quest_key   VARCHAR(255) NOT NULL,
    reward_name VARCHAR(255) NOT NULL,
    amount      INTEGER      NOT NULL CHECK (amount > 0),
    state       VARCHAR(20)  NOT NULL CHECK (state IN ('OPEN', 'DELIVERING', 'UNCERTAIN')),
    created_at  VARCHAR(40)  NOT NULL
);
CREATE INDEX idx_reward_claims_player ON reward_claims (player_id);