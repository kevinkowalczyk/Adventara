package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.npc;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestMenus;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Opens an NPC's quest menu; used by the NPC and dialogue adapters. */
@Component
@RequiredArgsConstructor
public class NpcQuestMenus {

    @Getter(AccessLevel.PACKAGE)
    private final NpcQuestMenuService service;
    @Getter(AccessLevel.PACKAGE)
    private final QuestMenus questMenus;
    @Getter(AccessLevel.PACKAGE)
    private final MenuFeedback feedback;
    private final PlatformTaskScheduler taskScheduler;

    /**
     * May be called from any thread; the menu is created and opened in the player's context.
     *
     * @param npcName display name used in the title, e.g. "Farmer Elin · Quests"
     */
    public void open(UUID playerId, NpcId npcId, String npcName) {
        taskScheduler.executeForPlayer(playerId, () -> {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                new NpcQuestMenu(player, npcId, npcName, this).open(player);
            }
        });
    }
}
