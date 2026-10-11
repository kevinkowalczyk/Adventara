package de.htwsaar.stl.adventara.quest.infrastructure.adapter;

import de.htwsaar.stl.adventara.quest.application.port.RequirementContextSource;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.RequirementContext;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Adds immutable skill snapshots from the skill feature to requirement contexts. */
@Component
@RequiredArgsConstructor
public class SkillRequirementContextSource implements RequirementContextSource {

    private final SkillProgressionService skillService;

    @Override
    public RequirementContext contextFor(UUID player, Set<String> completedQuests, Optional<String> npcId) {
        return new RequirementContext(
                completedQuests,
                skillService.getSkills(player).stream().map(Skill::snapshot).toList(),
                npcId
        );
    }
}
