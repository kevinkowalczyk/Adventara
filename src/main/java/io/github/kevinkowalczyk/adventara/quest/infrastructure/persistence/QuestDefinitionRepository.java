package io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

/**
 * Resolves a stable quest key to its internal database identifier and metadata.
 */
public interface QuestDefinitionRepository {

    OptionalLong findPlayableIdByKey(String questKey);

    Optional<QuestDefinitionRecord> findByKey(String questKey);

    OptionalLong upsert(QuestDefinitionRecord definition);

    OptionalLong findIdByKey(String questKey);

    void deleteByKey(String questKey);

    /** Deletes all definitions currently marked as deprecated. */
    int deleteDeprecated();

    /**
     * Deletes definitions not present in {@code loadedQuestKeys}.
     * An empty set is rejected as a safety measure and deletes nothing.
     */
    int deleteMissingExcept(Set<String> loadedQuestKeys);
}
