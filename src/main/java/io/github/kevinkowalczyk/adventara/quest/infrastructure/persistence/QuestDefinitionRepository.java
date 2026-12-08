package io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

/**
 * Resolves a stable quest key to its internal database identifier and metadata.
 */
public interface QuestDefinitionRepository {

    OptionalLong findPlayableIdByKey(QuestId questId);

    Optional<QuestDefinitionRecord> findByKey(QuestId questId);

    OptionalLong upsert(QuestDefinitionRecord definition);

    OptionalLong findIdByKey(QuestId questId);

    void deleteByKey(QuestId questId);

    /** Deletes all definitions currently marked as deprecated. */
    int deleteDeprecated();

    /**
     * Deletes definitions not present in {@code loadedQuestIds}.
     * An empty set is rejected as a safety measure and deletes nothing.
     */
    int deleteMissingExcept(Set<QuestId> loadedQuestIds);
}
