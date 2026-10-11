package de.htwsaar.stl.adventara.quest.bukkit.menu;

import de.htwsaar.stl.adventara.campaign.application.port.PlayerQuestScopeService;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import de.htwsaar.stl.adventara.campaign.application.service.CampaignGuidancePresenter;
import de.htwsaar.stl.adventara.quest.bukkit.menu.filter.QuestScopeFilter;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestJournalView;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestView;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestViewAssembler;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class QuestGuiService {

    private final PlayerQuestScopeService questScopeService;
    private final QuestStatusCache statusCache;
    private final QuestCatalogQuery questCatalog;
    private final QuestViewAssembler viewAssembler;
    private final CampaignGuidanceQuery guidanceQuery;
    private final CampaignGuidancePresenter guidancePresenter = new CampaignGuidancePresenter();

    public void renderMenu(QuestGuiMenu menu, UUID player) {
        menu.render(createView(player, menu.getScopeFilter()));
    }

    /**
     * Prepares journal cards and campaign guidance without creating Bukkit objects.
     *
     * <p>This read path does not schedule work or construct platform values; the menu renderer
     * remains on its existing player-thread path.</p>
     *
     * @param player player whose cached journal state is read
     * @param scopeFilter scope selected in the journal
     * @return immutable card and guidance data for rendering
     */
    public QuestJournalView createView(UUID player, QuestScopeFilter scopeFilter) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(scopeFilter, "scopeFilter");

        Map<String, QuestStatus> statuses = Map.copyOf(statusCache.getAll(player));
        Map<String, Quest> quests = getAvailableQuests(player, scopeFilter);
        Set<String> visibleDialogueQuests = questScopeService.getDialogueQuestNames(player);

        List<Quest> visibleQuests = quests.values().stream()
                .filter(quest -> quest.getMethod() != Availability.DIALOGUE
                        || visibleDialogueQuests.contains(quest.getId()))
                .toList();
        List<QuestView> questViews = viewAssembler.assembleForJournal(
                player, visibleQuests, statuses, Optional.empty());
        if (scopeFilter == QuestScopeFilter.STANDALONE) {
            return new QuestJournalView(questViews, Optional.empty(), Optional.empty());
        }

        var guidance = guidanceQuery.getGuidance(player);
        return new QuestJournalView(questViews, guidance.campaignId(),
                Optional.of(guidancePresenter.present(guidance)));
    }

    /** Selects quest ids from the scope service before resolving their current definitions. */
    private Map<String, Quest> getAvailableQuests(UUID player, QuestScopeFilter scopeFilter) {
        return switch (scopeFilter) {
            case CURRENT -> getQuests(questScopeService.getCurrentQuestNames(player));
            case CURRENT_CAMPAIGN -> getQuests(questScopeService.getTrackedCampaignQuestNames(player));
            case ALL_ACTIVE -> getQuests(questScopeService.getAllActiveQuestNames(player));
            case STANDALONE -> getQuests(questScopeService.getStandaloneQuestNames());
        };
    }

    /** Resolves ids in their supplied order and ignores missing definitions. */
    private Map<String, Quest> getQuests(Collection<String> questKeys) {
        return questKeys.stream()
                .flatMap(questKey -> questCatalog.getQuest(questKey).stream())
                .collect(Collectors.toMap(
                        Quest::getId,
                        Function.identity(),
                        (first, second) -> first,
                        LinkedHashMap::new
                ));
    }

}
