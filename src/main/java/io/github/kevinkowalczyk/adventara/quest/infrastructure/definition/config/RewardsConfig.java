package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config;

import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

/** Raw {@code rewards} block: items of {@code rewards.yml} with their amount, money and skill experience. */
@Getter @Setter
public class RewardsConfig {
    private Map<String, Integer> items;
    private Integer money;
    private Map<SkillType, Integer> skillXp;
}
