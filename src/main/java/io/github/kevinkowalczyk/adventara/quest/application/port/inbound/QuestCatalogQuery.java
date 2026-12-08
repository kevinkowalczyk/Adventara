package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import java.util.Map;
import java.util.Optional;

/** Reads the immutable quest catalogue loaded at startup. Safe from any thread. */
public interface QuestCatalogQuery {

    /**
     * Resolves one quest definition, including deprecated definitions.
     *
     * @param questId stable quest key; {@code null} is treated as unknown
     * @return the definition, or empty for unknown keys
     */
    Optional<Quest> getQuest(QuestId questId);

    /** @return immutable non-deprecated quests indexed by stable quest key */
    Map<QuestId, Quest> playableQuests();

    /** @return immutable quests, including deprecated ones, indexed by stable quest key */
    Map<QuestId, Quest> allQuests();
}
