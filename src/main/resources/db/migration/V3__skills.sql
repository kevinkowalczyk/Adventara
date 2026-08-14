CREATE TABLE skills (
    user_id             varchar[36]     NOT NULL,
    skill_type          varchar[255]    NOT NULL,
    current_level       INTEGER         NOT NULL,
    current_experience  INTEGER         NOT NULL,
    PRIMARY KEY (user_id, skill_type)
)