package de.htwsaar.stl.adventara.skills.bukkit.menu.card;

import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.List;

public record SkillDetailView(SkillType skill, List<AbilityCardModel> abilities, SkillLevelRoad road) {
    public SkillDetailView {
        abilities = List.copyOf(abilities);
    }
}
