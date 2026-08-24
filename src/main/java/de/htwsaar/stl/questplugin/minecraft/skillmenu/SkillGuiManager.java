package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import de.htwsaar.stl.questplugin.skills.domain.progression.experience.ExperienceCurve;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class SkillGuiManager {

    private final Map<UUID, SkillGuiMenu> abilityGuiMenu = new ConcurrentHashMap<>();
    private final SkillItemFactory skillItemFactory;
    private final AbilityItemFactory abilityItemFactory;
    private final ExperienceCurve experienceCurve;

    public SkillGuiMenu getOrCreate(UUID player) {
        return abilityGuiMenu.computeIfAbsent(player,
                k -> new SkillGuiMenu(skillItemFactory, abilityItemFactory,  experienceCurve));
    }

    public Optional<SkillGuiMenu> get(UUID player) {
        return Optional.ofNullable(abilityGuiMenu.get(player));
    }

    public boolean isOpen(UUID player) {
        return abilityGuiMenu.containsKey(player);
    }

    public void close(UUID player) {
        abilityGuiMenu.remove(player);
    }
}
