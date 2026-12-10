package io.github.kevinkowalczyk.adventara.quest.bukkit.menu;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.StoryMenuOpener;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.QuestMenuActions;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.QuestWayfindingActions;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.detail.QuestDetailMenu;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.journal.QuestJournalMenu;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.journal.QuestJournalService;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Creates the quest menus with their collaborators. All methods run in the player's context. */
@Component
@RequiredArgsConstructor
@Getter
public class QuestMenus {

    private final MenuNavigator navigator;
    private final QuestJournalService journal;
    private final QuestMenuActions actions;
    private final ObjectProvider<StoryMenuOpener> storyOpeners;
    private final QuestWayfindingActions wayfinding;

    public void openJournal(Player player) {
        new QuestJournalMenu(player, this).open(player);
    }

    /**
     * @param npcId the NPC whose menu the details were opened from, if any
     * @param parent the menu the back button returns to
     */
    public void openDetail(Player player, QuestId questId, Optional<NpcId> npcId, AdventaraMenu parent) {
        new QuestDetailMenu(player, questId, npcId, parent, this).open(player);
    }

    public void openGuidance(Player player, AdventaraMenu parent) {
        storyOpeners.stream().findFirst().ifPresentOrElse(
                opener -> opener.openTracked(player, parent),
                () -> navigator.open(player, MenuTarget.CAMPAIGNS));
    }

    public void openCampaign(Player player, CampaignId campaignId, AdventaraMenu parent) {
        storyOpeners.stream().findFirst().ifPresentOrElse(
                opener -> opener.openStory(player, campaignId.value(), parent),
                () -> navigator.open(player, MenuTarget.CAMPAIGNS));
    }
}
