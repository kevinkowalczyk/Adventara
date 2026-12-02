package io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.List;

public record SkillDetailView(SkillType skill, List<AbilityCardModel> abilities, SkillLevelRoad road) {
    public SkillDetailView {
        abilities = List.copyOf(abilities);
    }
}
