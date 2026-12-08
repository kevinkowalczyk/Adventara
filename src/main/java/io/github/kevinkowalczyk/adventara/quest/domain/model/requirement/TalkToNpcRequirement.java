package io.github.kevinkowalczyk.adventara.quest.domain.model.requirement;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.Objects;

public record TalkToNpcRequirement(NpcId npcId) implements Requirement {

    public TalkToNpcRequirement {
        Objects.requireNonNull(npcId);
    }

    @Override
    public boolean isMet(RequirementContext context) {
        return context.activatedViaNpc().filter(npcId::equals).isPresent();
    }

}
