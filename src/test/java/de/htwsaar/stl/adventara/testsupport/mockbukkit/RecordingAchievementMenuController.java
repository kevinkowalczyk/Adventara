package de.htwsaar.stl.adventara.testsupport.mockbukkit;

import de.htwsaar.stl.adventara.achievement.bukkit.AchievementMenuController;
import de.htwsaar.stl.adventara.achievement.bukkit.menu.AchievementMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Hand-written recorder for the callbacks used by the achievement menu and command. */
public final class RecordingAchievementMenuController extends AchievementMenuController {

    private final List<String> actions = new ArrayList<>();

    public RecordingAchievementMenuController() {
        super(null, null, null, null);
    }

    @Override
    public void open(UUID playerId) {
        actions.add("open:" + playerId);
    }

    @Override
    public void close(UUID playerId, AchievementMenu menu) {
        actions.add("close:" + playerId);
    }

    public List<String> actions() {
        return List.copyOf(actions);
    }
}
