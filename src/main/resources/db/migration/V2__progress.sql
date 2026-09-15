CREATE TABLE questProgress (
    player_id        INTEGER         NOT NULL,
    quest_name       varchar[255]    NOT NULL,
    objective_title  varchar[255]    NOT NULL,
    current_progress INTEGER         NOT NULL,
    milestone        varchar[50]     NOT NULL,
    PRIMARY KEY (player_id, quest_name, objective_title),
    FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE
)
