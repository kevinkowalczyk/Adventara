CREATE UNIQUE INDEX IF NOT EXISTS idx_quest_progress_pk
ON questProgress (user_id, quest_name, objective_title);