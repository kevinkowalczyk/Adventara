package io.github.kevinkowalczyk.adventara.skills.bukkit.menu;

import io.github.kevinkowalczyk.adventara.GuiTextFormat;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuOpener;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.skills.application.model.SkillProgress;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillProgressQuery;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Plugs the skill menu into the hub and the header tabs. */
@Component
@RequiredArgsConstructor
public class SkillsMenuOpener implements MenuOpener {

    static final String TOTAL_LEVEL = "Total level ";
    static final String BEST = "Best: ";

    private final SkillMenuController controller;
    private final SkillProgressQuery progressQuery;

    @Override
    public MenuTarget target() {
        return MenuTarget.SKILLS;
    }

    @Override
    public void open(Player player) {
        controller.openOverview(player);
    }

    @Override
    public Lore summary(UUID player) {
        List<SkillProgress> skills = progressQuery.progressOf(player);
        int total = skills.stream().mapToInt(SkillProgress::level).sum();
        LoreBuilder lore = new LoreBuilder().text(TOTAL_LEVEL + total, MenuColor.ACTIVE);
        skills.stream()
                .max(Comparator.comparingInt(SkillProgress::level))
                .ifPresent(best -> lore.text(BEST + GuiTextFormat.formatEnumName(best.skillType().name())
                        + " · Lv " + best.level()));
        return lore.build();
    }
}
