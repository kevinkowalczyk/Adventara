package io.github.kevinkowalczyk.adventara.quest.application.port.outbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import java.util.Map;

/** Provides validated quest definitions without exposing their configuration storage. */
public interface QuestDefinitionSource {

    /**
     * Reads the startup snapshot. Safe from any thread; does not perform I/O or platform access.
     * Deprecated quests are included so persisted player state can still be resolved.
     *
     * @return immutable, non-null catalogue indexed by stable quest key
     */
    Map<QuestId, Quest> getAll();
}
