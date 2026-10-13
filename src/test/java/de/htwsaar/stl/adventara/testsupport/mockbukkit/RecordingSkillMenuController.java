package de.htwsaar.stl.adventara.testsupport.mockbukkit;

import de.htwsaar.stl.adventara.skills.bukkit.menu.SkillDetailMenu;
import de.htwsaar.stl.adventara.skills.bukkit.menu.SkillMenuController;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Player;

/** Hand-written callback recorder that replaces the skills menu's inbound action facade. */
public final class RecordingSkillMenuController extends SkillMenuController {

    private final List<String> actions = new ArrayList<>();

    public RecordingSkillMenuController() {
        super(null, null, null, null, null, null, null, null, null, null, null);
    }

    @Override
    public void open(UUID playerId) {
        actions.add("open:" + playerId);
    }

    @Override
    public void openOverview(Player player) {
        actions.add("openOverview:" + player.getUniqueId());
    }

    @Override
    public void openDetail(Player player, SkillType skill) {
        actions.add("openDetail:" + skill);
    }

    @Override
    public void activate(SkillDetailMenu menu, AbilityType ability) {
        actions.add("activate:" + ability);
    }

    @Override
    public void refresh(SkillDetailMenu menu, int page) {
        actions.add("refresh:" + page);
    }

    public List<String> actions() {
        return List.copyOf(actions);
    }
}
