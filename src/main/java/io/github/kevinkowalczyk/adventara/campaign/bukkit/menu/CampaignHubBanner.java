package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.hub.HubBanner;
import io.github.kevinkowalczyk.adventara.bukkit.gui.hub.HubBannerProvider;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.StoryMenuOpener;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidancePresentation;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignGuidancePresenter;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignMenuTexts;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Fills the hub banner with the tracked campaign, its quest progress and the highlighted guidance
 * step. A click opens the campaign menu.
 */
@Component
@RequiredArgsConstructor
public class CampaignHubBanner implements HubBannerProvider {

    static final String NO_STORY_TITLE = "Choose your story";
    static final String NO_STORY_TEXT = "Track a campaign to see your next step here.";
    static final String NEXT = "Next: ";

    private final PlayerCampaignStateReader campaignState;
    private final CampaignRepository campaigns;
    private final CampaignGuidanceQuery guidanceQuery;
    private final QuestStatusQuery questStatuses;
    private final ObjectProvider<StoryMenuOpener> storyOpeners;
    private final MenuFeedback feedback;
    private final CampaignGuidancePresenter presenter = new CampaignGuidancePresenter();

    @Override
    public HubBanner banner(UUID player) {
        Optional<Campaign> tracked = campaignState.getTrackedCampaignId(player).flatMap(campaigns::findById);
        if (campaigns.findAll().isEmpty()) {
            return new HubBanner(CampaignMenuTexts.OVERVIEW_TITLE,
                    new LoreBuilder().text(CampaignMenuTexts.NO_CAMPAIGNS).build(), false);
        }
        if (tracked.isEmpty()) {
            return new HubBanner(NO_STORY_TITLE, new LoreBuilder().text(NO_STORY_TEXT).build(), false);
        }

        Campaign campaign = tracked.get();
        List<QuestId> quests = campaign.quests();
        Map<QuestId, QuestStatus> statuses = questStatuses.allFor(player).statuses();
        int completed = (int) quests.stream()
                .filter(quest -> statuses.get(quest) == QuestStatus.COMPLETED)
                .count();

        CampaignGuidance guidance = guidanceQuery.getGuidance(player);
        CampaignGuidancePresentation presentation = presenter.present(guidance);
        LoreBuilder lore = new LoreBuilder()
                .progress(completed, quests.size())
                .blank();
        presentation.highlightedStep().ifPresentOrElse(
                step -> lore.text(NEXT + step, MenuColor.READY),
                () -> lore.text(presentation.statusText()));
        return new HubBanner(campaign.name(), lore.build(), presentation.highlightedStep().isPresent());
    }

    @Override
    public void open(Player player) {
        open(player, null);
    }

    @Override
    public void open(Player player, AdventaraMenu parent) {
        Optional.ofNullable(storyOpeners.getIfAvailable()).ifPresentOrElse(
                opener -> opener.openTracked(player, parent),
                () -> feedback.error(player, MenuFeedback.UNAVAILABLE));
    }
}
