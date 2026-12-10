package io.github.kevinkowalczyk.adventara.skills.application.service;

import io.github.kevinkowalczyk.adventara.skills.application.model.SkillProgress;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.SkillStore;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillLevelQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillProgressQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillSnapshotQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.ExperienceCurve;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Serves skill reads from the cached state. Only immutable values leave this service.
 *
 * <p>{@link #levelOf} reports zero for a skill that is not cached, while progress views report a
 * new skill at level one; the two defaults serve different callers and are intentionally distinct.
 */
@Service
@RequiredArgsConstructor
public class SkillQueryService implements SkillLevelQuery, SkillSnapshotQuery, SkillProgressQuery {
    private final SkillStore skills;
    private final ExperienceCurve experienceCurve;

    @Override
    public int levelOf(UUID player, SkillType skill) {
        return skills.getSkill(player, skill)
                .map(Skill::getAbilityLevel)
                .orElse(0);
    }

    @Override
    public List<SkillSnapshot> snapshotsOf(UUID player) {
        List<SkillSnapshot> snapshots = new ArrayList<>();
        for (SkillType type : SkillType.values()) {
            skills.getSkill(player, type).map(Skill::snapshot).ifPresent(snapshots::add);
        }
        return List.copyOf(snapshots);
    }

    @Override
    public List<SkillProgress> progressOf(UUID player) {
        return Arrays.stream(SkillType.values())
                .map(type -> progressOf(player, type))
                .toList();
    }

    @Override
    public SkillProgress progressOf(UUID player, SkillType skill) {
        SkillSnapshot snapshot = skills.getSkill(player, skill)
                .map(Skill::snapshot)
                .orElseGet(() -> Skill.createDefault(skill).snapshot());
        return toProgress(snapshot);
    }

    @Override
    public List<SkillProgress> loadedProgressOf(UUID player) {
        return snapshotsOf(player)
                .stream()
                .map(this::toProgress)
                .toList();
    }

    private SkillProgress toProgress(SkillSnapshot snapshot) {
        return new SkillProgress(
                snapshot.skillType(),
                snapshot.abilityLevel(),
                snapshot.currentExperience(),
                experienceCurve.xpRequiredForLevel(snapshot.abilityLevel()));
    }
}
