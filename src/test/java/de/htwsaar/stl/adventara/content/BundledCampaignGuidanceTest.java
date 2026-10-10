package de.htwsaar.stl.adventara.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.bootstrap.config.DefaultDefinitionConfig;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceAction;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import de.htwsaar.stl.adventara.campaign.application.service.CampaignGuidanceQueryService;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.CampaignGuiService;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.infrastructure.CampaignLifecycleService;
import de.htwsaar.stl.adventara.campaign.infrastructure.CampaignLifecycleServiceImpl;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCacheImpl;
import de.htwsaar.stl.adventara.campaign.infrastructure.database.CampaignDao;
import de.htwsaar.stl.adventara.campaign.infrastructure.parser.YamlCampaignParserImpl;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignServiceImpl;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.PlayerQuestScopeServiceImpl;
import de.htwsaar.stl.adventara.dialogue.application.port.DialogueRepository;
import de.htwsaar.stl.adventara.dialogue.application.service.DialogueQuestOfferQueryService;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.infrastructure.mapper.DialogueMapper;
import de.htwsaar.stl.adventara.dialogue.infrastructure.parser.DialogueParserYamlImpl;
import de.htwsaar.stl.adventara.dialogue.infrastructure.service.DialogueServiceImpl;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStatusService;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import de.htwsaar.stl.adventara.npc.infrastructure.parser.NpcParserImpl;
import de.htwsaar.stl.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadiness;
import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadinessState;
import de.htwsaar.stl.adventara.quest.application.service.NpcQuestOfferQueryService;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.ObjectiveFactory;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.QuestMapper;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.RequirementFactory;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.lifecycle.QuestLifecycleServiceImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestsDao;
import de.htwsaar.stl.adventara.quest.infrastructure.service.NpcQuestIndexImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.service.QuestServiceImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCacheImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.status.database.QuestStatusDao;
import de.htwsaar.stl.adventara.quest.infrastructure.status.service.QuestStatusServiceImpl;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.adventara.campaign.infrastructure.listener.CampaignListener;
import de.htwsaar.stl.adventara.notification.application.model.Notification;
import de.htwsaar.stl.adventara.notification.application.port.CampaignNotificationScheduler;
import de.htwsaar.stl.adventara.notification.application.service.CampaignTransitionNotificationCoordinator;
import de.htwsaar.stl.adventara.notification.application.service.NotificationFactory;
import de.htwsaar.stl.adventara.notification.bukkit.listener.CampaignTransitionNotificationListener;
import de.htwsaar.stl.adventara.quest.domain.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import de.htwsaar.stl.adventara.testsupport.TestPlatformTaskScheduler;
import java.time.Duration;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.params.provider.ValueSource;
import java.io.InputStream;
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
    private CampaignService campaignService;
    private CampaignLifecycleService campaignLifecycle;
    private CampaignGuidanceQuery guidanceQuery;
    private CampaignGuiService menuService;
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
                quests.put(quest.getId(), quest);
            }
        }
        QuestsDao definitions = mock(QuestsDao.class);
        when(definitions.playableQuests()).thenReturn(quests);
        when(definitions.getQuests()).thenReturn(quests);
        quests.forEach((id, quest) -> {
            when(definitions.getQuest(id)).thenReturn(Optional.of(quest));
            when(definitions.getRequirements(id)).thenReturn(quest.getRequirements());
        });
        QuestService questService = new QuestServiceImpl(
                definitions, new NpcQuestIndexImpl(definitions));
        List<Campaign> campaignDefinitions = loadCampaigns();
        when(campaigns.findAll()).thenReturn(campaignDefinitions);
        campaignDefinitions.forEach(campaign -> {
            when(campaigns.findById(campaign.getId())).thenReturn(Optional.of(campaign));
            when(campaigns.getQuestKeys(campaign.getId())).thenReturn(campaign.getQuests());
            campaign.getQuests().forEach(id -> when(campaigns.findCampaignIdForQuest(id))
                    .thenReturn(Optional.of(campaign.getId())));
        });
        campaignService = new CampaignServiceImpl(
                mock(CampaignDao.class), campaignCache, campaigns);
        var statuses = new QuestStatusServiceImpl(
                questService, mock(QuestStatusDao.class), questStatuses, publisher);
        var scope = new PlayerQuestScopeServiceImpl(
                statuses, campaignService, campaigns, questService);
        NpcRepository npcs = mock(NpcRepository.class);
        DialogueRepository dialogues = mock(DialogueRepository.class);
        List<NpcDefinition> npcDefinitions;
        try (InputStream input = resource("npcs.yml")) {
            npcDefinitions = npcParser.parse(input);
        }
        when(npcs.findAll()).thenReturn(npcDefinitions);
        Map<String, Dialogue> dialogueDefinitions = loadDialogues();
        npcDefinitions.forEach(npc -> when(dialogues.findByNpcId(npc.getId())).thenReturn(
                npc.getDialogues().stream().map(dialogueDefinitions::get).toList()));
        SkillProgressionService skills = mock(SkillProgressionService.class);
        when(skills.getSkills(PLAYER)).thenReturn(List.of());
        EncounterStatusService encounterStatuses = mock(EncounterStatusService.class);
        when(encounterStatuses.getAllFor(PLAYER)).thenReturn(Map.of());
        questLifecycle = new QuestLifecycleServiceImpl(
                subscriptions, skills, statuses,
                mock(QuestProgressService.class), questService, campaignService, publisher);
        subscriptions.register(questLifecycle);
        campaignLifecycle = new CampaignLifecycleServiceImpl(
                campaignService, campaigns, questLifecycle, publisher);
        var dialogueService = new DialogueServiceImpl(skills, statuses, encounterStatuses);
        guidanceQuery = new CampaignGuidanceQueryService(
                readiness, campaignService, campaigns, questService, statuses,
                mock(QuestProgressService.class), npcs,
                new NpcQuestOfferQueryService(questService, scope, dialogueService, dialogues),
                new DialogueQuestOfferQueryService(dialogues, dialogueService));
        menuService = new CampaignGuiService(campaignService, campaigns, guidanceQuery);
        campaignListener = new CampaignListener(
                subscriptions, campaignLifecycle, campaignService, campaigns);
        var coordinator = new CampaignTransitionNotificationCoordinator(
                campaignNotificationScheduler, readiness, guidanceQuery, campaigns, questService,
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
        campaignService.updateStatus(PLAYER, campaignId, CampaignStatus.AVAILABLE);

        // Act
        campaignLifecycle.activateCampaign(PLAYER, campaignId);
        var guidance = guidanceQuery.getGuidance(PLAYER);
        var view = menuService.createView(PLAYER);

        // Assert
        assertThat(guidance.steps()).singleElement().satisfies(step -> {
            assertThat(step.questId()).isEqualTo(firstQuestId);
            assertThat(step.action()).isEqualTo(CampaignGuidanceAction.UNLOCK_AT_NPC);
        });
        assertThat(view.guidance()).hasValueSatisfying(presentation ->
                assertThat(presentation.highlightedStep()).hasValueSatisfying(hint ->
                        assertThat(hint).contains(npcName, "unlock", "Quest Journal")));
    }

    @Test
    void unlockedTimberQuest_ShouldShowJournalHintInsteadOfRepeatedNpcUnlock() {
        // Arrange
        campaignService.updateStatus(PLAYER, "ashwood_alarm", CampaignStatus.IN_PROGRESS);
        campaignService.trackCampaign(PLAYER, "ashwood_alarm");
        questStatuses.put(PLAYER, "timber_for_the_barricades", QuestStatus.UNLOCKED);

        // Act
        var view = menuService.createView(PLAYER);

        // Assert
        assertThat(view.guidance()).hasValueSatisfying(presentation ->
                assertThat(presentation.highlightedStep()).hasValueSatisfying(hint ->
                        assertThat(hint).contains("Accept", "Timber for the Barricades")
                                .doesNotContain("unlock")));
    }

    @Test
    void untrackedCampaign_ShouldExplainHowToEnableHints() {
        // Arrange
        campaignService.updateStatus(PLAYER, "ashwood_alarm", CampaignStatus.IN_PROGRESS);

        // Act
        var view = menuService.createView(PLAYER);

        // Assert
        assertThat(view.guidance()).hasValueSatisfying(presentation -> {
            assertThat(presentation.highlightedStep()).isEmpty();
            assertThat(presentation.statusText()).contains("Track an in-progress campaign");
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void finalQuest_ShouldMergeCampaignFeedbackRegardlessOfSubscriberOrder(
            boolean notificationsFirst) {
        // Arrange
        registerTransitionListeners(notificationsFirst);
        campaignService.updateStatus(PLAYER, "ashwood_alarm", CampaignStatus.IN_PROGRESS);
        campaignService.trackCampaign(PLAYER, "ashwood_alarm");
        campaignService.updateStatus(PLAYER, "broken_banner", CampaignStatus.LOCKED);
        questStatuses.put(PLAYER, "timber_for_the_barricades", QuestStatus.COMPLETED);
        questStatuses.put(PLAYER, "defend_ashwood", QuestStatus.READY);

        // Act
        questLifecycle.completeQuest(PLAYER, "defend_ashwood");
        assertThat(notifications).isEmpty();
        scheduler.advanceTimeBy(Duration.ofMillis(50));

        // Assert
        assertThat(campaignService.getCampaignStatus(PLAYER, "broken_banner"))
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
        campaignService.updateStatus(PLAYER, "ashwood_alarm", CampaignStatus.AVAILABLE);

        // Act
        campaignLifecycle.activateCampaign(PLAYER, "ashwood_alarm");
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
