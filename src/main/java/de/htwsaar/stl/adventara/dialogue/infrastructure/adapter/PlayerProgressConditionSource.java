package de.htwsaar.stl.adventara.dialogue.infrastructure.adapter;

import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import de.htwsaar.stl.adventara.dialogue.application.port.DialogueConditionSource;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.ConditionContext;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillSnapshotQuery;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Builds the condition context from the public quest, skill and encounter query ports. */
@Component
@RequiredArgsConstructor
public class PlayerProgressConditionSource implements DialogueConditionSource {
    private final SkillSnapshotQuery skillSnapshots;
    private final QuestStatusQuery questStatuses;
    private final EncounterStatusQuery encounterStatuses;

    @Override
    public ConditionContext snapshot(UUID player) {
        return new ConditionContext(
                questStatuses.allFor(player),
                skillSnapshots.snapshotsOf(player),
                encounterStatuses.allFor(player));
    }
}
