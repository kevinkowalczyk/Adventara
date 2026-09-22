package de.htwsaar.stl.questplugin.quest.model.requirement;

import de.htwsaar.stl.questplugin.skills.domain.model.Skill;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public record RequirementContext(
        Set<String> completedQuests,
        List<Skill> skills,
        Optional<String> activatedViaNpc
) {}