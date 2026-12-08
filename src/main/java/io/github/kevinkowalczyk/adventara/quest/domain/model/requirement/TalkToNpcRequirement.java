package io.github.kevinkowalczyk.adventara.quest.domain.model.requirement;

import java.util.Objects;

public record TalkToNpcRequirement(String npcId) implements Requirement {

    public TalkToNpcRequirement {
        Objects.requireNonNull(npcId);
    }

    @Override
    public boolean isMet(RequirementContext context) {
        return context.activatedViaNpc().filter(npcId::equals).isPresent();
    }

}
