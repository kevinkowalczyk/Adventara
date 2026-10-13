package de.htwsaar.stl.adventara.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.bootstrap.config.DefaultDefinitionConfig;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceAction;
import de.htwsaar.stl.adventara.campaign.application.model.GuidanceLocation;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.card.CampaignGuidanceStepCard;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignOverviewQuery;
import de.htwsaar.stl.adventara.campaign.application.service.CampaignGuidanceQueryService;
import de.htwsaar.stl.adventara.campaign.application.service.CampaignOverviewQueryService;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.application.service.CampaignLifecycleService;
import de.htwsaar.stl.adventara.campaign.application.service.CampaignLifecycleService;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCacheImpl;
import de.htwsaar.stl.adventara.campaign.infrastructure.parser.YamlCampaignParserImpl;
import de.htwsaar.stl.adventara.campaign.application.service.CampaignStateQueryService;
import de.htwsaar.stl.adventara.campaign.application.service.PlayerQuestScopeService;
import de.htwsaar.stl.adventara.dialogue.application.port.DialogueDefinitionSource;
import de.htwsaar.stl.adventara.dialogue.application.service.DialogueQuestOfferQueryService;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.mapper.DialogueMapper;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.parser.DialogueParserYamlImpl;
import de.htwsaar.stl.adventara.dialogue.application.service.DialogueSelectionQueryService;
import de.htwsaar.stl.adventara.dialogue.application.service.DialogueQuestMenuQueryService;
import de.htwsaar.stl.adventara.dialogue.infrastructure.adapter.PlayerProgressConditionSource;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.application.port.inbound.NpcCatalogQuery;
import de.htwsaar.stl.adventara.npc.application.service.NpcCatalogQueryService;
import de.htwsaar.stl.adventara.npc.infrastructure.definition.InMemoryNpcDefinitionSource;
import de.htwsaar.stl.adventara.npc.infrastructure.definition.mapper.NpcDefinitionMapper;
import de.htwsaar.stl.adventara.npc.infrastructure.definition.parser.NpcParserImpl;
import de.htwsaar.stl.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadiness;
import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadinessState;
import de.htwsaar.stl.adventara.quest.application.service.NpcQuestOfferQueryService;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.application.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.ObjectiveFactory;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.QuestMapper;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.RequirementFactory;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.adapter.CampaignQuestPlayabilityAdapter;
import de.htwsaar.stl.adventara.quest.infrastructure.adapter.SkillRequirementContextSource;
import de.htwsaar.stl.adventara.quest.infrastructure.listener.QuestLifecycleEventListener;
import de.htwsaar.stl.adventara.quest.application.service.QuestCatalogService;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCacheImpl;
import de.htwsaar.stl.adventara.quest.application.service.QuestStatusQueryService;
import de.htwsaar.stl.adventara.quest.application.service.QuestStatusWriter;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillSnapshotQuery;
import de.htwsaar.stl.adventara.campaign.infrastructure.listener.CampaignListener;
import de.htwsaar.stl.adventara.notification.application.model.Notification;
import de.htwsaar.stl.adventara.notification.application.port.CampaignNotificationScheduler;
import de.htwsaar.stl.adventara.notification.application.service.CampaignTransitionNotificationService;
import de.htwsaar.stl.adventara.notification.application.service.NotificationFactory;
import de.htwsaar.stl.adventara.notification.bukkit.listener.CampaignTransitionNotificationListener;
import de.htwsaar.stl.adventara.quest.application.service.QuestLifecycleService;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressQuery;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import de.htwsaar.stl.adventara.testsupport.TestPlatformTaskScheduler;
import java.time.Duration;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.params.provider.ValueSource;
import java.io.InputStream;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Exercises the shipped YAML through the actual NPC-offer and menu-guidance queries. */
class BundledCampaignGuidanceTest {

    private static final UUID PLAYER = UUID.fromString("48fe2c48-e3c6-4b31-91ee-2e376340c88e");
    private final YamlQuestParserImpl questParser = new YamlQuestParserImpl();
    private final QuestMapper questMapper = new QuestMapper(
            new ObjectiveFactory(), new RequirementFactory());
    private final YamlCampaignParserImpl campaignParser = new YamlCampaignParserImpl();
    private final DialogueParserYamlImpl dialogueParser = new DialogueParserYamlImpl();
    private final DialogueMapper dialogueMapper = new DialogueMapper();
    private final NpcParserImpl npcParser = new NpcParserImpl();
    private final CampaignRepository campaigns = mock(CampaignRepository.class);
    private final PlayerDataReadinessQuery readiness = mock(PlayerDataReadinessQuery.class);
    private final Map<String, Quest> quests = new LinkedHashMap<>();
    private final PlayerDataCacheImpl playerData = new PlayerDataCacheImpl();
    private final CampaignCacheImpl campaignCache = new CampaignCacheImpl(playerData);
    private final QuestStatusCacheImpl questStatuses = new QuestStatusCacheImpl(playerData);
    private CampaignStateQueryService campaignState;
    private CampaignLifecycleService campaignLifecycle;
    private CampaignGuidanceQuery guidanceQuery;
    private CampaignOverviewQuery overviewQuery;
    private final DialogueDefinitionSource dialogues = mock(DialogueDefinitionSource.class);
    private final EventBus events = new EventBus();
    private final GreenrobotDomainEventPublisher publisher =
            new GreenrobotDomainEventPublisher(events);
    private final GreenrobotDomainEventSubscriptions subscriptions =
            new GreenrobotDomainEventSubscriptions(events);
    private final TestPlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();
    private final CampaignNotificationScheduler campaignNotificationScheduler =
            (playerId, delay, ready, unavailable) -> scheduler.scheduleAsync(delay, () -> {
                if (!scheduler.executeForPlayer(playerId, ready)) {
                    unavailable.run();
                }
            });
    private final List<Notification> notifications = new ArrayList<>();
    private QuestLifecycleService questLifecycle;
    private CampaignListener campaignListener;
    private CampaignTransitionNotificationListener transitionListener;

    @BeforeEach
    void setUp() throws Exception {
        for (String file : DefaultDefinitionConfig.QUEST_FILES) {
            try (InputStream input = resource("quests/" + file)) {
                Quest quest = questMapper.map(questParser.parse(input));
                quests.put(quest.id(), quest);
            }
        }
        var questCatalog = new QuestCatalogService(() -> quests);
        List<Campaign> campaignDefinitions = loadCampaigns();
        when(campaigns.findAll()).thenReturn(campaignDefinitions);
        campaignDefinitions.forEach(campaign -> {
            when(campaigns.findById(campaign.getId())).thenReturn(Optional.of(campaign));
            when(campaigns.getQuestKeys(campaign.getId())).thenReturn(campaign.getQuests());
            campaign.getQuests().forEach(id -> when(campaigns.findCampaignIdForQuest(id))
                    .thenReturn(Optional.of(campaign.getId())));
        });
        campaignState = new CampaignStateQueryService(campaignCache);
        var statuses = new QuestStatusQueryService(questStatuses);
        var statusWriter = new QuestStatusWriter(questStatuses, publisher);
        var scope = new PlayerQuestScopeService(
                statuses, campaignState, campaigns, questCatalog);
        NpcCatalogQuery npcs;
        List<NpcDefinition> npcDefinitions;
        try (InputStream input = resource("npcs.yml")) {
            npcDefinitions = new NpcDefinitionMapper().map("npcs.yml", npcParser.parse(input));
        }
        npcs = new NpcCatalogQueryService(new InMemoryNpcDefinitionSource(npcDefinitions));
        Map<String, Dialogue> dialogueDefinitions = loadDialogues();
        npcDefinitions.forEach(npc -> when(dialogues.findByNpcId(npc.id())).thenReturn(
                npc.dialogues().stream().map(dialogueDefinitions::get).toList()));
        SkillSnapshotQuery skills = mock(SkillSnapshotQuery.class);
        when(skills.snapshotsOf(PLAYER)).thenReturn(List.of());
        EncounterStatusQuery encounterStatuses = mock(EncounterStatusQuery.class);
        when(encounterStatuses.allFor(PLAYER)).thenReturn(Map.of());
        questLifecycle = new QuestLifecycleService(
                questCatalog, questStatuses, statusWriter, mock(QuestProgressService.class),
                new SkillRequirementContextSource(skills),
                new CampaignQuestPlayabilityAdapter(scope), publisher);
        subscriptions.register(new QuestLifecycleEventListener(subscriptions, questLifecycle, questLifecycle));
        campaignLifecycle = new CampaignLifecycleService(
                campaignCache, campaigns, questLifecycle, publisher);
        var conditions = new PlayerProgressConditionSource(skills, statuses, encounterStatuses);
        var dialogueSelection = new DialogueSelectionQueryService(conditions, dialogues);
        guidanceQuery = new CampaignGuidanceQueryService(
                readiness, campaignState, campaigns, questCatalog, statuses,
                mock(QuestProgressQuery.class), npcs,
                new NpcQuestOfferQueryService(questCatalog, questCatalog, scope, dialogueSelection,
                        new DialogueQuestMenuQueryService(dialogues)),
                new DialogueQuestOfferQueryService(dialogues, conditions));
        overviewQuery = new CampaignOverviewQueryService(
                campaignState, campaigns, guidanceQuery, statuses);
        campaignListener = new CampaignListener(subscriptions, campaignLifecycle, campaignLifecycle);
        var coordinator = new CampaignTransitionNotificationService(
                campaignNotificationScheduler, readiness, guidanceQuery, campaigns, questCatalog,
                new NotificationFactory(), (player, notification) -> notifications.add(notification));
        transitionListener = new CampaignTransitionNotificationListener(subscriptions, coordinator);
        when(readiness.getReadiness(PLAYER)).thenReturn(
                new PlayerDataReadiness(1, PlayerDataReadinessState.READY));
        quests.keySet().forEach(id -> questStatuses.put(PLAYER, id, QuestStatus.LOCKED));
    }

    @ParameterizedTest
    @CsvSource({
            "ashwood_alarm, timber_for_the_barricades, Farmer Elin",
            "broken_banner, rebuild_the_arsenal, Miner Bram"
    })
    void trackedCampaign_ShouldExposeNpcHintFromBundledContent(
            String campaignId, String firstQuestId, String npcName) {
        // Arrange
        campaignCache.put(PLAYER, campaignId, CampaignStatus.AVAILABLE);

        // Act
        campaignLifecycle.interact(PLAYER, campaignId);
        var guidance = guidanceQuery.getGuidance(PLAYER);
        var card = overviewQuery.overviewFor(PLAYER).stream()
                .filter(entry -> entry.campaignId().equals(campaignId))
                .findFirst()
                .orElseThrow();

        // Assert
        assertThat(guidance.steps()).singleElement().satisfies(step -> {
            assertThat(step.questId()).isEqualTo(firstQuestId);
            assertThat(step.action()).isEqualTo(CampaignGuidanceAction.UNLOCK_AT_NPC);
        });
        assertThat(card.nextGuidanceStep()).hasValueSatisfying(hint ->
                assertThat(hint).contains("Talk to", npcName, "accept"));
    }

    @Test
    void legacyFarmerDialogue_ShouldExposeNpcWaypointThroughOpenQuests() throws Exception {
        String yaml = """
                id: farmer_help
                start: greeting
                nodes:
                  greeting:
                    text: "Accept Defend Ashwood in your Quest Journal before we face them."
                    choices:
                      - text: "Show me my quests first."
                        action: OPEN_QUESTS
                      - text: "I'm ready. Let's defend the Southfield."
                        action: START_ENCOUNTER
                        encounter: farmer_rescue
                        condition:
                          encounters:
                            - id: farmer_rescue
                              status: INCOMPLETE
                      - text: "Not yet. I need to prepare."
                        action: CLOSE
                """;
        Dialogue legacy = dialogueMapper.apply(dialogueParser.parse(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8))));
        when(dialogues.findByNpcId("farmer")).thenReturn(List.of(legacy));
        campaignCache.put(PLAYER, "ashwood_alarm", CampaignStatus.IN_PROGRESS);
        campaignCache.setTrackedCampaign(PLAYER, "ashwood_alarm");

        var guidance = guidanceQuery.getGuidance(PLAYER);

        assertThat(questStatuses.get(PLAYER, "timber_for_the_barricades"))
                .contains(QuestStatus.LOCKED);
        assertThat(guidance.steps()).singleElement().satisfies(step -> {
            assertThat(step.questId()).isEqualTo("timber_for_the_barricades");
            assertThat(step.action()).isEqualTo(CampaignGuidanceAction.UNLOCK_AT_NPC);
            var waypoint = CampaignGuidanceStepCard.from(step);
            assertThat(waypoint.iconKey()).isEqualTo("minecraft:villager_spawn_egg");
            assertThat(waypoint.locationLabel()).contains("Farmer Elin");
            assertThat(waypoint.location())
                    .contains(new GuidanceLocation("world", 95, 64, -340.5));
        });
    }

    @Test
    void unlockedTimberQuest_ShouldShowJournalHintInsteadOfRepeatedNpcUnlock() {
        // Arrange
        campaignCache.put(PLAYER, "ashwood_alarm", CampaignStatus.IN_PROGRESS);
        campaignCache.setTrackedCampaign(PLAYER, "ashwood_alarm");
        questStatuses.put(PLAYER, "timber_for_the_barricades", QuestStatus.UNLOCKED);

        // Act
        var entry = overviewQuery.overviewFor(PLAYER).stream()
                .filter(candidate -> candidate.campaignId().equals("ashwood_alarm"))
                .findFirst()
                .orElseThrow();

        // Assert
        assertThat(entry.nextGuidanceStep()).hasValueSatisfying(hint ->
                assertThat(hint).contains("Accept", "Timber for the Barricades")
                        .doesNotContain("unlock"));
    }

    @Test
    void untrackedCampaign_ShouldExplainHowToEnableHints() {
        // Arrange
        campaignCache.put(PLAYER, "ashwood_alarm", CampaignStatus.IN_PROGRESS);

        // Act
        var entry = overviewQuery.overviewFor(PLAYER).stream()
                .filter(candidate -> candidate.campaignId().equals("ashwood_alarm"))
                .findFirst()
                .orElseThrow();

        // Assert
        assertThat(entry.tracked()).isFalse();
        assertThat(entry.nextGuidanceStep()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void finalQuest_ShouldMergeCampaignFeedbackRegardlessOfSubscriberOrder(
            boolean notificationsFirst) {
        // Arrange
        registerTransitionListeners(notificationsFirst);
        campaignCache.put(PLAYER, "ashwood_alarm", CampaignStatus.IN_PROGRESS);
        campaignCache.setTrackedCampaign(PLAYER, "ashwood_alarm");
        campaignCache.put(PLAYER, "broken_banner", CampaignStatus.LOCKED);
        questStatuses.put(PLAYER, "timber_for_the_barricades", QuestStatus.COMPLETED);
        questStatuses.put(PLAYER, "defend_ashwood", QuestStatus.READY);

        // Act
        questLifecycle.interact(PLAYER, "defend_ashwood");
        assertThat(notifications).isEmpty();
        scheduler.advanceTimeBy(Duration.ofMillis(50));

        // Assert
        assertThat(campaignState.getCampaignStatus(PLAYER, "broken_banner"))
                .contains(CampaignStatus.AVAILABLE);
        assertThat(notifications).hasSize(2);
        assertThat(notifications.getFirst()).isInstanceOfSatisfying(
                Notification.GuidedTitle.class, notice -> {
                    assertThat(notice.key()).isEqualTo("campaign-completed");
                    assertThat(notice.guidance()).contains("Defend Ashwood", "Open Campaigns");
                });
        assertThat(notifications.getLast()).isInstanceOfSatisfying(
                Notification.ConfiguredTitle.class, notice ->
                        assertThat(notice.key()).isEqualTo("campaign-available"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void campaignStart_ShouldGuideAfterRealActivationAndUnlocks(boolean notificationsFirst) {
        // Arrange
        registerTransitionListeners(notificationsFirst);
        campaignCache.put(PLAYER, "ashwood_alarm", CampaignStatus.AVAILABLE);

        // Act
        campaignLifecycle.interact(PLAYER, "ashwood_alarm");
        assertThat(notifications).isEmpty();
        scheduler.advanceTimeBy(Duration.ofMillis(50));

        // Assert
        assertThat(notifications).singleElement().isInstanceOfSatisfying(
                Notification.GuidedTitle.class, notice -> {
                    assertThat(notice.key()).isEqualTo("campaign-activated");
                    assertThat(notice.guidance()).contains("Farmer Elin", "Timber for the Barricades");
                });
    }

    /** Exercises both possible orders of campaign completion and notification subscribers. */
    private void registerTransitionListeners(boolean notificationsFirst) {
        if (notificationsFirst) {
            subscriptions.register(transitionListener);
            subscriptions.register(campaignListener);
        } else {
            subscriptions.register(campaignListener);
            subscriptions.register(transitionListener);
        }
    }

    private List<Campaign> loadCampaigns() throws Exception {
        var result = new ArrayList<Campaign>();
        for (String file : DefaultDefinitionConfig.CAMPAIGN_FILES) {
            try (InputStream input = resource("campaigns/" + file)) {
                result.add(campaignParser.parse(input));
            }
        }
        return result;
    }

    private Map<String, Dialogue> loadDialogues() throws Exception {
        Map<String, Dialogue> result = new LinkedHashMap<>();
        for (String file : DefaultDefinitionConfig.DIALOGUE_FILES) {
            try (InputStream input = resource("dialogues/" + file)) {
                Dialogue dialogue = dialogueMapper.apply(dialogueParser.parse(input));
                result.put(dialogue.id(), dialogue);
            }
        }
        return result;
    }

    /** Reads production resources so same-named test fixtures cannot replace the examples. */
    private InputStream resource(String path) throws Exception {
        var resourceRoot = DefaultDefinitionConfig.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI();
        return resourceRoot.resolve(path).toURL().openStream();
    }
}
