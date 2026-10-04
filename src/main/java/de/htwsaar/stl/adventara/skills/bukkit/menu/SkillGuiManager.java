package de.htwsaar.stl.adventara.skills.bukkit.menu;

import de.htwsaar.stl.adventara.skills.domain.progression.experience.ExperienceCurve;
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

    /** Creates a fresh inventory holder for each opening, replacing only this player's previous menu. */
    public SkillGuiMenu open(UUID player) {
        SkillGuiMenu menu = new SkillGuiMenu(skillItemFactory, abilityItemFactory, experienceCurve);
        abilityGuiMenu.put(player, menu);
        return menu;
    }

    public Optional<SkillGuiMenu> get(UUID player) {
        return Optional.ofNullable(abilityGuiMenu.get(player));
    }

    public boolean isOpen(UUID player) {
        return abilityGuiMenu.containsKey(player);
    }

    public void close(UUID player, SkillGuiMenu menu) {
        abilityGuiMenu.remove(player, menu);
    }
}
