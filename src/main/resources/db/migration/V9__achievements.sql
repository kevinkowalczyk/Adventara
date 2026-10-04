CREATE TABLE player_achievements (
    player_id INTEGER NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    achievement_id VARCHAR(255) NOT NULL,
    unlocked_at VARCHAR(40) NOT NULL,
    PRIMARY KEY (player_id, achievement_id)
);

CREATE TABLE player_achievement_statistics (
    player_id INTEGER NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    requirement_type VARCHAR(64) NOT NULL,
    target VARCHAR(255) NOT NULL,
    progress BIGINT NOT NULL CHECK (progress >= 0),
    PRIMARY KEY (player_id, requirement_type, target)
);
