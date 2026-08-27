CREATE TABLE questStatus (
    user_id         varchar[36],
    quest_name      varchar[255],
    quest_status    varchar[255]    NOT NULL,
    quest_type      varchar[255]    NOT NULL,
    PRIMARY KEY (user_id, quest_name),
    CHECK (quest_status IN ('LOCKED', 'UNLOCKED', 'ACTIVE', 'COMPLETED', 'READY'))
)