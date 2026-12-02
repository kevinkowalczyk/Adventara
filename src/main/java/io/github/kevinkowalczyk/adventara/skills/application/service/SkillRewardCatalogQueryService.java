package io.github.kevinkowalczyk.adventara.skills.application.service;

import io.github.kevinkowalczyk.adventara.GuiTextFormat;
import io.github.kevinkowalczyk.adventara.skills.application.model.SkillRewardSource;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillRewardCatalogQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinitionIndex;
import io.github.kevinkowalczyk.adventara.skills.domain.experience.Experience;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.reward.VanillaBlockSkillRewards;
import io.github.kevinkowalczyk.adventara.skills.domain.reward.VanillaEnemySkillRewards;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class SkillRewardCatalogQueryService implements SkillRewardCatalogQuery {
    private final VanillaBlockSkillRewards blocks = new VanillaBlockSkillRewards();
    private final VanillaEnemySkillRewards enemies = new VanillaEnemySkillRewards();
    private final AbilityDefinitionIndex definitions;

    public SkillRewardCatalogQueryService(List<AbilityDefinition> definitions) {
        this.definitions = new AbilityDefinitionIndex(definitions);
    }

    @Override
    public List<SkillRewardSource> topSources(SkillType skill, int level, int limit) {
        Objects.requireNonNull(skill, "skill");
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative");
        }
        double multiplier = definitions.xpMultiplier(skill, level);
        List<SkillRewardSource> sources = new ArrayList<>();
        blocks.entries().forEach((key, reward) -> {
            if (reward.skillType() == skill) {
                sources.add(source(name(key.namespacedKey()), reward.xp(), multiplier));
            }
        });
        enemies.entries().forEach((key, reward) -> {
            if (reward.skillType() == skill) {
                sources.add(source(name(key.namespacedKey()), reward.xp(), multiplier));
            }
        });
        if (skill == blocks.logFallback().skillType()) {
            sources.add(source("Any log", blocks.logFallback().xp(), multiplier));
        }
        if (skill == blocks.woolFallback().skillType()) {
            sources.add(source("Any wool", blocks.woolFallback().xp(), multiplier));
        }
        return sources.stream().sorted(Comparator.comparingLong(SkillRewardSource::experienceUnits).reversed()
                .thenComparing(SkillRewardSource::displayName)).limit(limit).toList();
    }

    private static SkillRewardSource source(String name, int xp, double multiplier) {
        return new SkillRewardSource(name, Experience.multiply(Experience.fromWholeXp(xp), multiplier));
    }

    private static String name(String key) {
        return GuiTextFormat.formatEnumName(key.substring(key.indexOf(':') + 1));
    }
}
