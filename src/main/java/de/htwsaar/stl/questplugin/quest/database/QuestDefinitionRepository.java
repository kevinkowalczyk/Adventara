package de.htwsaar.stl.questplugin.quest.database;

import java.util.Optional;
import java.util.OptionalLong;

/**
 * Resolves a stable quest key to its internal database identifier and metadata.
 */
public interface QuestDefinitionRepository {

    OptionalLong findPlayableIdByKey(String questKey);

    Optional<QuestDefinitionRecord> findByKey(String questKey);

    OptionalLong upsert(QuestDefinitionRecord definition);

    OptionalLong findIdByKey(String questKey);

    void deleteByKey(String questKey);
}
