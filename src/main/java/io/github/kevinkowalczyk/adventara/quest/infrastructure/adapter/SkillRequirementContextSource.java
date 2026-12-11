package io.github.kevinkowalczyk.adventara.quest.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.RequirementContextSource;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillSnapshotQuery;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Adds immutable skill snapshots from the skill feature to requirement contexts. */
@Component
@RequiredArgsConstructor
public class SkillRequirementContextSource implements RequirementContextSource {

    private final SkillSnapshotQuery skills;

    @Override
    public RequirementContext contextFor(UUID player, Set<QuestId> completedQuests, Optional<NpcId> npcId) {
        return new RequirementContext(
                completedQuests,
                skills.snapshotsOf(player),
                npcId
        );
    }
}
