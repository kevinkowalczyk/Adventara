package de.htwsaar.stl.adventara.skills.application.service;

import de.htwsaar.stl.adventara.GuiTextFormat;
import de.htwsaar.stl.adventara.skills.application.model.SkillRewardSource;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillRewardCatalogQuery;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.reward.VanillaBlockSkillRewards;
import de.htwsaar.stl.adventara.skills.domain.reward.VanillaEnemySkillRewards;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class SkillRewardCatalogQueryService implements SkillRewardCatalogQuery {
    private final VanillaBlockSkillRewards blocks = new VanillaBlockSkillRewards();
    private final VanillaEnemySkillRewards enemies = new VanillaEnemySkillRewards();

    @Override
    public List<SkillRewardSource> topSources(SkillType skill, int limit) {
        Objects.requireNonNull(skill, "skill");
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative");
        }
        List<SkillRewardSource> sources = new ArrayList<>();
        blocks.entries().forEach((key, reward) -> {
            if (reward.skillType() == skill) {
                sources.add(new SkillRewardSource(name(key.namespacedKey()), reward.xp()));
            }
        });
        enemies.entries().forEach((key, reward) -> {
            if (reward.skillType() == skill) {
                sources.add(new SkillRewardSource(name(key.namespacedKey()), reward.xp()));
            }
        });
        if (skill == blocks.logFallback().skillType()) {
            sources.add(new SkillRewardSource("Any log", blocks.logFallback().xp()));
        }
        if (skill == blocks.woolFallback().skillType()) {
            sources.add(new SkillRewardSource("Any wool", blocks.woolFallback().xp()));
        }
        return sources.stream().sorted(Comparator.comparingInt(SkillRewardSource::xp).reversed()
                .thenComparing(SkillRewardSource::displayName)).limit(limit).toList();
    }

    private static String name(String key) {
        return GuiTextFormat.formatEnumName(key.substring(key.indexOf(':') + 1));
    }
}
