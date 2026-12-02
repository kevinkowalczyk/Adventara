package io.github.kevinkowalczyk.adventara.quest.domain.model.requirement;

import java.util.Objects;

public record TalkToNpcRequirement(String npc) implements Requirement {

    public TalkToNpcRequirement {
        Objects.requireNonNull(npc);
    }

    @Override
    public boolean isMet(RequirementContext context) {
        return context.activatedViaNpc().filter(npc::equals).isPresent();
    }

}
