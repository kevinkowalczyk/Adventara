CREATE UNIQUE INDEX IF NOT EXISTS idx_quest_progress_pk
ON questProgress (player_id, quest_name, objective_title);
