package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.Objects;

/** Identifies one active {@code TALK_TO_NPC} objective captured before opening an NPC interaction. */
public record NpcTalkTarget(QuestId questId, ObjectiveKey objectiveKey) {

    public NpcTalkTarget {
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(objectiveKey, "objectiveKey");
    }
}
