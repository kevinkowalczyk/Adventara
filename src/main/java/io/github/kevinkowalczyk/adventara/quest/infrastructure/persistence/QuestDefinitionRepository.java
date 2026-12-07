package io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

/**
 * Resolves a stable quest key to its internal database identifier and metadata.
 */
public interface QuestDefinitionRepository {

    OptionalLong findPlayableIdByKey(String questId);

    Optional<QuestDefinitionRecord> findByKey(String questId);

    OptionalLong upsert(QuestDefinitionRecord definition);

    OptionalLong findIdByKey(String questId);

    void deleteByKey(String questId);

    /** Deletes all definitions currently marked as deprecated. */
    int deleteDeprecated();

    /**
     * Deletes definitions not present in {@code loadedQuestIds}.
     * An empty set is rejected as a safety measure and deletes nothing.
     */
    int deleteMissingExcept(Set<String> loadedQuestIds);
}
