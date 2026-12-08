package io.github.kevinkowalczyk.adventara.testsupport.mockbukkit;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.CampaignMenuController;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignCardModel;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignGuidanceStepCard;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.detail.CampaignDetailMenu;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.overview.CampaignOverviewMenu;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;

/** Hand-written callback recorder that replaces only the campaign menu's inbound action facade. */
public final class RecordingCampaignMenuController extends CampaignMenuController {

    private final List<String> actions = new ArrayList<>();
    private SidebarPresence sidebarPresence = SidebarPresence.HIDDEN;

    public RecordingCampaignMenuController() {
        super(null, null, null, null, null, null, null, null, null, null, null, null);
    }

    @Override
    public void prepareOverview(CampaignOverviewMenu menu) {
    }

    @Override
    public void prepareDetail(CampaignDetailMenu menu) {
    }

    @Override
    public void openOverview(Player player, AdventaraMenu parent) {
        actions.add("openOverview:" + parentLabel(parent));
    }

    @Override
    public void openStory(Player player, CampaignId campaignId, AdventaraMenu parent) {
        actions.add("openStory:" + campaignId);
    }

    @Override
    public void openQuest(Player player, QuestId questId, AdventaraMenu parent) {
        actions.add("openQuest:" + questId);
    }

    @Override
    public void startOrTrack(Player player, CampaignCardModel card, CampaignOverviewMenu menu) {
        actions.add("startOrTrack:" + card.campaignId());
    }

    @Override
    public void trackOrUntrack(Player player, CampaignDetailMenu menu) {
        actions.add("trackOrUntrack");
    }

    @Override
    public void performStep(Player player, CampaignGuidanceStepCard step, CampaignDetailMenu menu) {
        actions.add("performStep:" + step.questId());
    }

    @Override
    public void waypointTo(Player player, CampaignGuidanceStepCard step) {
        actions.add("waypointTo:" + step.questId());
    }

    @Override
    public void info(Player player, String message) {
        actions.add("info:" + message);
    }

    @Override
    public SidebarPresence sidebarPresence(Player player, QuestId questId) {
        return sidebarPresence;
    }

    public void sidebarPresence(SidebarPresence presence) {
        sidebarPresence = presence;
    }

    public List<String> actions() {
        return List.copyOf(actions);
    }

    private static String parentLabel(AdventaraMenu parent) {
        return parent == null ? "none" : parent.getClass().getSimpleName();
    }
}
