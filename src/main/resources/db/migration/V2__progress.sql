CREATE TABLE questProgress (
    user_id          varchar[36]     NOT NULL,
    quest_name       varchar[255]    NOT NULL,
    objective_title  varchar[255]    NOT NULL,
    current_progress INTEGER         NOT NULL,
    milestone        varchar[50]     NOT NULL,
    PRIMARY KEY (user_id, quest_name, objective_title)
)