package de.htwsaar.stl.adventara.quest.domain.model.requirement;

import de.htwsaar.stl.adventara.skills.domain.model.Skill;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public record RequirementContext(
        Set<String> completedQuests,
        List<Skill> skills,
        Optional<String> activatedViaNpc
) {}