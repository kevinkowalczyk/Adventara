package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueConditionSource;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillSnapshotQuery;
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
                questStatuses.allFor(player).statuses(),
                skillSnapshots.snapshotsOf(player),
                encounterStatuses.allFor(player).statuses());
    }
}
