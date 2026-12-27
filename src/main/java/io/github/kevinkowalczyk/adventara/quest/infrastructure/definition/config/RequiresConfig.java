package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config;

import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

/** Raw {@code requires} block: required quest ids and skill levels. */
@Getter @Setter
public class RequiresConfig {
    private List<String> quests;
    private Map<SkillType, Integer> skills;
}
