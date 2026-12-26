package io.github.kevinkowalczyk.adventara.testsupport.mockbukkit;

import io.github.kevinkowalczyk.adventara.quest.domain.lifecycle.AcceptanceResult;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.BukkitPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarArbiter;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarBlocker;
import io.github.kevinkowalczyk.adventara.bukkit.coalescing.PlayerTaskCoalescer;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuClickListener;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceDisplayStatusQuery;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuOpener;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.StoryMenuOpener;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.bukkit.wayfinding.WayfinderService;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignSummary;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignCatalogQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignPathQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStateQueryService;
import io.github.kevinkowalczyk.adventara.delivery.application.port.inbound.DeliveryReadinessQuery;
import io.github.kevinkowalczyk.adventara.delivery.application.port.inbound.QuestDeliveryUseCase;
import io.github.kevinkowalczyk.adventara.delivery.domain.DeliveryResult;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestCatalogService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusQueryService;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestMenuActions;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestMenus;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestWayfindingActions;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.journal.QuestJournalService;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.npc.NpcQuestMenuService;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.npc.NpcQuestMenus;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestViewAssembler;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.QuestPinStorage;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.QuestTrackerService;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.GuidanceSidebarPreference;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardItemCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestProgressQuery;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.plugin.java.JavaPlugin;
import org.mockbukkit.mockbukkit.ServerMock;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

/**
 * Real quest-menu services wired to small recording/in-memory boundary fakes for MockBukkit tests.
 */
public final class QuestMenuMockBukkitFixture {

    public final InMemoryQuestLogRepository questStatusStore = new InMemoryQuestLogRepository();
    public final InMemoryQuestProgressQuery progress = new InMemoryQuestProgressQuery();
    public final RecordingDomainEventPublisher events = new RecordingDomainEventPublisher();
    public final RecordingQuestInteractionUseCase interactions = new RecordingQuestInteractionUseCase();
    public final InMemoryRewardItemCatalog rewardItems = new InMemoryRewardItemCatalog();
    public final InMemoryNpcCatalog npcs = new InMemoryNpcCatalog();
    public final InMemoryDeliveryReadiness deliveryReadiness = new InMemoryDeliveryReadiness();
    public final RecordingQuestDeliveryUseCase deliveries = new RecordingQuestDeliveryUseCase();
    public final QuestStatusQuery statuses = new QuestStatusQueryService(questStatusStore);
    public final QuestCatalogService questCatalog;
    public final InMemoryQuestScope scope;
    public final CampaignGuidanceQuery campaignGuidance = new InMemoryCampaignGuidanceQuery();
    public final QuestJournalService journal;
    public final QuestMenuActions actions;
    public final QuestTrackerService tracker;
    public final WayfinderService wayfinder;
    public final QuestWayfindingActions wayfinding;
    public final QuestMenus questMenus;
    public final NpcQuestMenuService npcService;
    public final NpcQuestMenus npcMenus;
    public final MenuFeedback feedback;

    public QuestMenuMockBukkitFixture(JavaPlugin plugin, Collection<Quest> quests) {
        questCatalog = InMemoryQuestDefinitions.catalogOf(quests);
        scope = new InMemoryQuestScope(quests.stream().map(Quest::id).toList());

        PlayerCampaignStateReader campaignState = new CampaignStateQueryService(
                new InMemoryCampaignLogRepository());
        CampaignCatalogQuery campaigns = new EmptyCampaignCatalogQuery();
        QuestViewAssembler viewAssembler = new QuestViewAssembler(
                progress, ignored -> List.of(), npcs);
        journal = new QuestJournalService(scope, campaignState, campaigns, campaignGuidance,
                statuses, questCatalog, viewAssembler, rewardItems);

        DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
        ActionbarArbiter actionbar = new ActionbarArbiter(
                beanFactory.getBeanProvider(ActionbarBlocker.class));
        feedback = new MenuFeedback(actionbar);
        GuidanceSidebarPreference sidebarPreference = new GuidanceSidebarPreference(events);
        GuidanceDisplayStatusQuery guidanceDisplay = ignored -> Optional.empty();
        CampaignPathQuery campaignPaths = (player, campaign) -> Optional.empty();
        tracker = new QuestTrackerService(
                progress,
                statuses,
                questCatalog,
                campaignState,
                campaignPaths,
                campaignGuidance,
                guidanceDisplay,
                sidebarPreference,
                new PlayerTaskCoalescer(plugin),
                new QuestPinStorage(),
                plugin);
        actions = new QuestMenuActions(interactions, tracker, statuses, questCatalog,
                (player, questId) -> false, feedback);
        wayfinder = new WayfinderService(plugin, actionbar, events);
        wayfinding = new QuestWayfindingActions(questCatalog, statuses, progress, npcs, wayfinder);

        MenuNavigator navigator = new MenuNavigator(
                beanFactory.getBeanProvider(MenuOpener.class), feedback);
        questMenus = new QuestMenus(navigator, journal, actions,
                beanFactory.getBeanProvider(StoryMenuOpener.class), wayfinding);
        npcService = new NpcQuestMenuService(viewAssembler, statuses, questCatalog, questCatalog,
                scope, campaignState, campaigns, deliveryReadiness, deliveries);
        npcMenus = new NpcQuestMenus(npcService, questMenus, feedback,
                new BukkitPlatformTaskScheduler(plugin));
    }

    /** Registers the real listener that dispatches simulated inventory clicks to menu actions. */
    public void registerMenuClickListener(ServerMock server, JavaPlugin plugin) {
        server.getPluginManager().registerEvents(
                new MenuClickListener(new BukkitPlatformTaskScheduler(plugin)), plugin);
    }

    /** Empty campaign lookups keep these fixtures focused on standalone quests. */
    public static final class EmptyCampaignCatalogQuery implements CampaignCatalogQuery {

        @Override
        public Optional<CampaignSummary> campaignOfQuest(QuestId questId) {
            return Optional.empty();
        }

        @Override
        public Optional<CampaignSummary> campaign(CampaignId campaignId) {
            return Optional.empty();
        }
    }

    /** Fixed standalone/current scope for the immutable definitions supplied to a test. */
    public static final class InMemoryQuestScope implements PlayerQuestScopeQuery {

        private final Set<QuestId> questIds;

        public InMemoryQuestScope(Collection<QuestId> questIds) {
            this.questIds = Set.copyOf(questIds);
        }

        @Override
        public Collection<QuestId> getCurrentQuestIds(UUID playerId) {
            return questIds;
        }

        @Override
        public Collection<QuestId> getTrackedCampaignQuestIds(UUID playerId) {
            return Set.of();
        }

        @Override
        public Collection<QuestId> getAllActiveQuestIds(UUID playerId) {
            return questIds;
        }

        @Override
        public Collection<QuestId> getStandaloneQuestIds() {
            return questIds;
        }

        @Override
        public Collection<QuestId> getDialogueQuestIds(UUID playerId) {
            return Set.of();
        }
    }

    /** Reward definitions used by the real detail assembler. */
    public static final class InMemoryRewardItemCatalog implements RewardItemCatalogQuery {

        private final Map<String, RewardItem> items = new HashMap<>();

        public void put(RewardItem item) {
            items.put(RewardItem.normalizeId(item.id()), item);
        }

        @Override
        public Optional<RewardItem> find(String id) {
            if (id == null) {
                return Optional.empty();
            }
            return Optional.ofNullable(items.get(RewardItem.normalizeId(id)));
        }

        @Override
        public Set<String> ids() {
            return Set.copyOf(items.keySet());
        }
    }

    /** Mutable NPC definitions shared by the quest detail waypoint and NPC display-name queries. */
    public static final class InMemoryNpcCatalog implements NpcCatalogQuery {

        private final Map<NpcId, NpcDefinition> definitions = new HashMap<>();

        public void put(NpcDefinition definition) {
            definitions.put(definition.id(), definition);
        }

        @Override
        public Optional<NpcDefinition> find(NpcId npcId) {
            return Optional.ofNullable(definitions.get(npcId));
        }

        @Override
        public List<NpcDefinition> all() {
            return List.copyOf(definitions.values());
        }

        @Override
        public String displayNameOf(NpcId npcId) {
            return find(npcId).map(NpcDefinition::displayName)
                    .filter(name -> name != null && !name.isBlank())
                    .orElse(npcId.value());
        }
    }

    /** Test-controlled snapshot of how many matching delivery items the player carries. */
    public static final class InMemoryDeliveryReadiness implements DeliveryReadinessQuery {

        private final Map<UUID, Map<String, Integer>> amounts = new HashMap<>();

        public void put(UUID player, String item, int amount) {
            amounts.computeIfAbsent(player, ignored -> new HashMap<>()).put(item, amount);
        }

        @Override
        public int carriedAmount(UUID playerId, String item) {
            return amounts.getOrDefault(playerId, Map.of()).getOrDefault(item, 0);
        }
    }

    /** Records the quest interactions requested by the menus without changing any status. */
    public static final class RecordingQuestInteractionUseCase implements QuestInteractionUseCase {

        private final List<QuestId> journalCalls = new ArrayList<>();
        private final List<NpcCall> npcCalls = new ArrayList<>();

        public List<QuestId> journalCalls() {
            return List.copyOf(journalCalls);
        }

        public List<NpcCall> npcCalls() {
            return List.copyOf(npcCalls);
        }

        @Override
        public void interact(UUID player, QuestId questId) {
            journalCalls.add(questId);
        }

        @Override
        public void interactAtNpc(UUID player, QuestId questId, NpcId npcId) {
            npcCalls.add(new NpcCall(player, questId, npcId));
        }

        @Override
        public AcceptanceResult acceptFromDialogue(UUID player, QuestId questId) {
            throw new UnsupportedOperationException("Menus do not accept quests from dialogue");
        }
    }

    public record NpcCall(UUID player, QuestId questId, NpcId npcId) {
    }

    /** Records the delivery objective selected by the real NPC-menu service. */
    public static final class RecordingQuestDeliveryUseCase implements QuestDeliveryUseCase {

        private final List<DeliveryCall> calls = new ArrayList<>();
        private final Map<ObjectiveKey, DeliveryResult> results = new HashMap<>();

        public void resultFor(String objectiveKey, DeliveryResult result) {
            results.put(ObjectiveKey.of(objectiveKey), result);
        }

        public List<DeliveryCall> calls() {
            return List.copyOf(calls);
        }

        @Override
        public DeliveryResult deliver(
                UUID playerId, NpcId npcId, QuestId questId, ObjectiveKey objectiveKey) {
            calls.add(new DeliveryCall(playerId, npcId, questId, objectiveKey));
            return results.getOrDefault(objectiveKey, DeliveryResult.NOT_ENOUGH_ITEMS);
        }
    }

    public record DeliveryCall(UUID playerId, NpcId npcId, QuestId questId, ObjectiveKey objectiveKey) {
    }
}
