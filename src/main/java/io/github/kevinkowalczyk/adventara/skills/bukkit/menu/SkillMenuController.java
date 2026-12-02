package io.github.kevinkowalczyk.adventara.skills.bukkit.menu;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityActivationUseCase;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityCatalogQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityCheckQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityCooldownQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillMilestoneQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillProgressQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillRewardCatalogQuery;
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card.AbilityCardModel;
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card.SkillCardModel;
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card.SkillDetailView;
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card.SkillLevelRoad;
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card.SkillMenuTexts;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Component;

/** Reads menu snapshots and applies existing ability actions in the viewer's context. */
@Component
@RequiredArgsConstructor
public class SkillMenuController {
    private final PlatformTaskScheduler scheduler;
    private final JavaPlugin plugin;
    private final MenuNavigator navigator;
    private final SkillProgressQuery progress;
    private final SkillRewardCatalogQuery rewards;
    private final SkillMilestoneQuery milestones;
    private final AbilityCatalogQuery abilities;
    private final AbilityCheckQuery checks;
    private final AbilityCooldownQuery cooldowns;
    private final AbilityActivationUseCase activation;
    private final MenuFeedback feedback;

    /** Command entry point; inventory creation is deferred to the player context. */
    public void open(UUID playerId) {
        scheduler.executeForPlayer(playerId, () -> {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                openOverview(player);
            }
        });
    }

    public void openOverview(Player player) {
        UUID id = player.getUniqueId();
        List<SkillCardModel> cards = SkillCardModel.ORDER.stream()
                .map(skill -> {
                    var skillProgress = progress.progressOf(id, skill);
                    return SkillCardModel.from(skillProgress, milestones.milestonesOf(skill),
                            rewards.topSources(skill, skillProgress.level(), 3));
                }).toList();
        int total = progress.progressOf(id).stream().mapToInt(value -> value.level()).sum();
        new SkillOverviewMenu(player, navigator, cards, total, this).open(player);
    }

    public void openDetail(Player player, SkillType skill) {
        int page = SkillLevelRoad.pageAt(progress.progressOf(player.getUniqueId(), skill).level());
        SkillDetailMenu menu = new SkillDetailMenu(player, navigator,
                detail(player.getUniqueId(), skill, page), this);
        menu.open(player);
        var task = player.getScheduler().runAtFixedRate(plugin, running -> {
            if (!player.isOnline() || Bukkit.getPlayer(player.getUniqueId()) != player
                    || player.getOpenInventory().getTopInventory().getHolder() != menu) {
                running.cancel();
                return;
            }
            // Only cooldowns and active states change every second; skip identical redraws.
            SkillDetailView updated = detail(player.getUniqueId(), menu.view().skill(),
                    menu.view().road().currentPage());
            if (!updated.equals(menu.view())) {
                menu.update(updated);
                menu.render();
            }
        }, null, 20L, 20L);
        if (task != null) {
            menu.cancelRefresh(task::cancel);
        }
    }

    public void refresh(SkillDetailMenu menu, int page) {
        menu.update(detail(menu.viewer().getUniqueId(), menu.view().skill(), page));
        menu.render();
    }

    public void activate(SkillDetailMenu menu, AbilityType ability) {
        Player player = menu.viewer();
        var outcome = activation.activate(player.getUniqueId(), ability);
        switch (outcome.result()) {
            case ACTIVATED -> feedback.success(player, SkillMenuTexts.ACTIVATED);
            case LOCKED -> feedback.error(player, SkillMenuTexts.NOT_UNLOCKED);
            case ON_COOLDOWN -> feedback.error(player, SkillMenuTexts.cooldown(outcome.remainingCooldown()));
            case ABILITY_NOT_FOUND -> feedback.error(player, SkillMenuTexts.CANNOT_ACTIVATE);
        }
        refresh(menu, menu.view().road().currentPage());
    }

    private SkillDetailView detail(UUID player, SkillType skill, int page) {
        var current = progress.progressOf(player, skill);
        var activatable = activation.activatableAbilities();
        List<AbilityCardModel> cards = abilities.abilityTypesFor(skill).stream().sorted()
                .map(type -> AbilityCardModel.from(type, current.level(), abilities.levelsFor(skill, type),
                        cooldowns.remaining(player, type), activatable.contains(type),
                        checks.isActive(player, type))).toList();
        return new SkillDetailView(skill, cards,
                SkillLevelRoad.from(current, milestones.milestonesOf(skill), page));
    }
}
