package io.github.kevinkowalczyk.adventara.quest.domain.model.requirement;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Immutable player-state values used to evaluate quest requirements for one interaction.
 *
 * @param completedQuests stable identifiers of quests currently completed by the player
 * @param skills immutable skill values captured for this evaluation
 * @param activatedViaNpc NPC identity for an NPC interaction, or empty for non-NPC evaluation
 */
public record RequirementContext(
        Set<QuestId> completedQuests,
        List<SkillSnapshot> skills,
        Optional<NpcId> activatedViaNpc
) {

    public RequirementContext {
        completedQuests = Set.copyOf(Objects.requireNonNull(completedQuests, "completedQuests"));
        skills = List.copyOf(Objects.requireNonNull(skills, "skills"));
        activatedViaNpc = Objects.requireNonNull(activatedViaNpc, "activatedViaNpc");
    }
}
