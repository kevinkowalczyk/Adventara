package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.journal;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidancePresentation;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignCatalogQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignGuidancePresenter;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCard;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardModel;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardOrdering;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetail;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetailModel;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestView;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestViewAssembler;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.TrackedQuests;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardItemCatalogQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Prepares journal cards, quest details and guidance from inbound queries, without platform
 * objects. Reads cached state only and may run on any thread.
 */
@Component
@RequiredArgsConstructor
public class QuestJournalService {

    private final PlayerQuestScopeQuery questScope;
    private final PlayerCampaignStateReader campaignState;
    private final CampaignCatalogQuery campaignCatalog;
    private final CampaignGuidanceQuery guidanceQuery;
    private final QuestStatusQuery statusQuery;
    private final QuestCatalogQuery questCatalog;
    private final QuestViewAssembler viewAssembler;
    private final RewardItemCatalogQuery rewardItems;
    private final CampaignGuidancePresenter guidancePresenter = new CampaignGuidancePresenter();

    /**
     * @param tracked quests on the player's sidebar, pinned or through the story
     * @return the cards of the tab within the scope, sorted for the journal
     */
    public List<QuestCard> cards(UUID player, QuestJournalScope scope, QuestJournalTab tab, TrackedQuests tracked) {
        Objects.requireNonNull(player, "player");
        Map<QuestId, QuestStatus> statuses = statusQuery.allFor(player).statuses();
        List<Quest> quests = visibleQuests(player, scope).stream()
                .filter(quest -> tab.shows(statuses.getOrDefault(quest.id(), QuestStatus.LOCKED)))
                .toList();
        Optional<CampaignId> trackedCampaignId = campaignState.getTrackedCampaignId(player);

        return viewAssembler.assemble(player, quests, statuses, Optional.empty()).stream()
                .map(view -> new QuestCardOrdering.Entry(view, campaignCatalog.campaignOfQuest(view.quest().id())))
                .sorted(QuestCardOrdering.comparator(trackedCampaignId))
                .map(entry -> QuestCardModel.journalCard(entry.view(), entry.campaign(),
                        tracked.of(entry.view().quest().id()), this::questName))
                .toList();
    }

    /**
     * @param npcId the NPC whose menu shows the quest, so its talk requirement counts as met
     * @return the quest's details, or empty if the quest has no definition (anymore)
     */
    public Optional<QuestDetail> detail(UUID player, QuestId questId, TrackedQuests tracked, Optional<NpcId> npcId) {
        return questCatalog.getQuest(questId).map(quest -> {
            QuestView view = viewAssembler.assemble(player, List.of(quest), statusQuery.allFor(player).statuses(), npcId)
                    .getFirst();
            return QuestDetailModel.of(view, campaignCatalog.campaignOfQuest(questId),
                    tracked.of(questId), this::questName, npcId, rewardItems::find);
        });
    }

    /** @return the tracked campaign's guidance formatted as text */
    public CampaignGuidancePresentation guidance(UUID player) {
        return guidancePresenter.present(guidanceQuery.getGuidance(player));
    }

    public Optional<QuestStatus> status(UUID player, QuestId questId) {
        return statusQuery.statusOf(player, questId);
    }

    public String questName(QuestId questId) {
        return questCatalog.getQuest(questId).map(Quest::name).orElse(questId.value());
    }

    /** Resolves the scope's ids in order; unaccepted dialogue quests stay hidden. */
    private List<Quest> visibleQuests(UUID player, QuestJournalScope scope) {
        Collection<QuestId> dialogueQuests = questScope.getDialogueQuestIds(player);
        return scopeIds(player, scope).stream()
                .flatMap(questId -> questCatalog.getQuest(questId).stream())
                .filter(quest -> quest.method() != Availability.DIALOGUE || dialogueQuests.contains(quest.id()))
                .toList();
    }

    private Collection<QuestId> scopeIds(UUID player, QuestJournalScope scope) {
        return switch (scope) {
            case EVERYTHING -> questScope.getAllActiveQuestIds(player);
            case STORY -> questScope.getTrackedCampaignQuestIds(player);
            case SIDE_QUESTS -> questScope.getStandaloneQuestIds();
            case ALL_CAMPAIGNS -> {
                Set<QuestId> campaignQuests = new LinkedHashSet<>(questScope.getAllActiveQuestIds(player));
                campaignQuests.removeAll(questScope.getStandaloneQuestIds());
                yield campaignQuests;
            }
        };
    }
}
