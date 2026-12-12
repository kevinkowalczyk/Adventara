package io.github.kevinkowalczyk.adventara.content;

import io.github.kevinkowalczyk.adventara.testsupport.CampaignLogs;

import io.github.kevinkowalczyk.adventara.testsupport.QuestStatusSetup;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bootstrap.config.DefaultDefinitionConfig;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.application.model.GuidanceLocation;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignOverviewQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignGuidanceQueryService;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignLifecycleService;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignOverviewQueryService;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStateQueryService;
import io.github.kevinkowalczyk.adventara.campaign.application.service.PlayerQuestScopeService;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignGuidanceStepCard;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.cache.CampaignLogCache;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.listener.CampaignListener;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.parser.YamlCampaignParserImpl;
import io.github.kevinkowalczyk.adventara.dialogue.application.service.DialogueQuestMenuQueryService;
import io.github.kevinkowalczyk.adventara.dialogue.application.service.DialogueQuestOfferQueryService;
import io.github.kevinkowalczyk.adventara.dialogue.application.service.DialogueSelectionQueryService;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.adapter.PlayerProgressConditionSource;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.mapper.DialogueMapper;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.parser.DialogueParserYamlImpl;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.CampaignNotificationScheduler;
import io.github.kevinkowalczyk.adventara.notification.application.service.CampaignTransitionNotificationService;
import io.github.kevinkowalczyk.adventara.notification.application.service.NotificationFactory;
import io.github.kevinkowalczyk.adventara.notification.bukkit.listener.CampaignTransitionNotificationListener;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.application.service.NpcCatalogQueryService;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.InMemoryNpcDefinitionSource;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.mapper.NpcDefinitionMapper;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser.NpcParserImpl;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.quest.application.service.NpcQuestOfferQueryService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestCatalogService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestLifecycleService;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestProgressService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusQueryService;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.adapter.CampaignQuestPlayabilityAdapter;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.adapter.SkillRequirementContextSource;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.ObjectiveFactory;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.QuestMapper;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.RequirementFactory;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.listener.QuestLifecycleEventListener;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.log.cache.QuestLogCache;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillSnapshotQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryDialogueDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import java.io.InputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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
    private CampaignRepository campaigns;
    private List<Campaign> campaignDefinitions;
    private List<NpcDefinition> npcDefinitions;
    private final PlayerDataReadinessQuery readiness = mock(PlayerDataReadinessQuery.class);
    private final Map<QuestId, Quest> quests = new LinkedHashMap<>();
    private final PlayerDataCache playerData = new PlayerDataCache();
    private final CampaignLogCache campaignCache = new CampaignLogCache(playerData);
    private final QuestLogCache questStatuses = new QuestLogCache(playerData);
    private CampaignStateQueryService campaignState;
    private CampaignLifecycleService campaignLifecycle;
    private CampaignGuidanceQuery guidanceQuery;
    private CampaignOverviewQuery overviewQuery;
    private InMemoryDialogueDefinitions dialogues;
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
        campaignDefinitions = loadCampaigns();
        campaigns = new InMemoryCampaignRepository(campaignDefinitions, java.util.Set.of());
        campaignState = new CampaignStateQueryService(campaignCache);
        var statuses = new QuestStatusQueryService(questStatuses);
        var scope = new PlayerQuestScopeService(
                statuses, campaignState, campaigns, questCatalog);
        NpcCatalogQuery npcs;

        try (InputStream input = resource("npcs.yml")) {
            npcDefinitions = new NpcDefinitionMapper().map("npcs.yml", npcParser.parse(input));
        }
        npcs = new NpcCatalogQueryService(new InMemoryNpcDefinitionSource(npcDefinitions));
        Map<DialogueId, Dialogue> dialogueDefinitions = loadDialogues();
        dialogues = new InMemoryDialogueDefinitions();
        npcDefinitions.forEach(npc -> dialogues.put(npc.id(),
                npc.dialogueIds().stream().map(id -> dialogueDefinitions.get(DialogueId.of(id)))
                        .toArray(Dialogue[]::new)));
        SkillSnapshotQuery skills = mock(SkillSnapshotQuery.class);
        when(skills.snapshotsOf(PLAYER)).thenReturn(java.util.Arrays.stream(
                SkillType.values()).map(type ->
                new SkillSnapshot(100, 0, type)).toList());
        EncounterStatusQuery encounterStatuses = mock(EncounterStatusQuery.class);
        when(encounterStatuses.allFor(PLAYER)).thenReturn(new PlayerEncounterStatuses(PLAYER, Map.of()));
        QuestProgressQuery progressQuery = new QuestProgressService(questStatuses, questCatalog, publisher);
        questLifecycle = new QuestLifecycleService(
                questCatalog, questStatuses,
                new SkillRequirementContextSource(skills),
                new CampaignQuestPlayabilityAdapter(scope), publisher);
        subscriptions.register(new QuestLifecycleEventListener(subscriptions, questLifecycle));
        campaignLifecycle = new CampaignLifecycleService(
                campaignCache, campaigns, questLifecycle, publisher);
        var conditions = new PlayerProgressConditionSource(skills, statuses, encounterStatuses);
        var dialogueSelection = new DialogueSelectionQueryService(conditions, dialogues);
        guidanceQuery = new CampaignGuidanceQueryService(
                readiness, campaignState, campaigns, questCatalog, statuses,
                progressQuery, npcs,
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
        quests.keySet().forEach(id -> QuestStatusSetup.put(questStatuses, PLAYER, id, QuestStatus.LOCKED));
    }

    @Nested
    class Steps {

        @Test
        void exposeActualNextStepsAndContactsAfterActivation() {
            for (Campaign campaign : campaignDefinitions) {
                // Arrange
                reset(campaign);

                // Act
                campaignLifecycle.interact(PLAYER, campaign.getId());
                var guidance = guidanceQuery.getGuidance(PLAYER);
                var card = overviewQuery.overviewFor(PLAYER).stream()
                        .filter(entry -> entry.campaignId().equals(campaign.getId())).findFirst().orElseThrow();

                // Assert
                assertThat(guidance.steps()).as("next steps in %s", campaign.getId()).isNotEmpty();
                assertThat(guidance.steps()).allSatisfy(step -> {
                    assertThat(campaign.getQuests()).contains(step.questId());
                    step.contact().ifPresent(contact -> {
                        var npc = npcDefinitions.stream().filter(value -> value.id().equals(contact.npcId())).findFirst().orElseThrow();
                        assertThat(contact.displayName()).isEqualTo(npc.displayName());
                        assertThat(contact.location()).isPresent();
                    });
                });
                assertThat(card.tracked()).isTrue();
                assertThat(card.nextGuidanceStep()).isPresent();
            }
        }

        @Test
        void exposeAcceptanceObjectivesAndRewardClaimingForEveryQuestStage() {
            for (Campaign campaign : campaignDefinitions) {
                // Arrange
                reset(campaign);

                // Act
                campaignLifecycle.interact(PLAYER, campaign.getId());
                for (QuestId id : campaign.getQuests()) {
                    // Apply production lifecycle rules after prior rewards have been claimed.
                    questLifecycle.unlockEligible(PLAYER);

                    // Assert
                    assertThat(guidanceQuery.getGuidance(PLAYER).steps())
                            .as("acceptance route for %s", id)
                            .anySatisfy(step -> {
                                assertThat(step.questId()).isEqualTo(id);
                                assertThat(step.action()).isIn(CampaignGuidanceAction.ACCEPT_FROM_JOURNAL,
                                        CampaignGuidanceAction.ACCEPT_AT_NPC,
                                        CampaignGuidanceAction.UNLOCK_AT_NPC,
                                        CampaignGuidanceAction.ACCEPT_IN_DIALOGUE);
                            });

                    // Act
                    var acceptance = guidanceQuery.getGuidance(PLAYER).steps().stream()
                            .filter(step -> step.questId().equals(id)).findFirst().orElseThrow();
                    switch (acceptance.action()) {
                        case ACCEPT_IN_DIALOGUE -> questLifecycle.acceptFromDialogue(PLAYER, QuestId.of(id.value()));
                        case UNLOCK_AT_NPC, ACCEPT_AT_NPC -> questLifecycle.interactAtNpc(PLAYER, QuestId.of(id.value()),
                                acceptance.contact().orElseThrow().npcId());
                        case ACCEPT_FROM_JOURNAL -> questLifecycle.interact(PLAYER, QuestId.of(id.value()));
                        default -> throw new AssertionError("Expected an acceptance step: " + acceptance);
                    }

                    // Assert
                    assertThat(QuestStatusSetup.get(questStatuses, PLAYER, QuestId.of(id.value()))).contains(QuestStatus.ACTIVE);
                    assertThat(guidanceQuery.getGuidance(PLAYER).steps()).anySatisfy(step -> {
                        assertThat(step.questId()).isEqualTo(id);
                        assertThat(step.action()).isEqualTo(CampaignGuidanceAction.TRACK_OBJECTIVES);
                        assertThat(step.objectives()).hasSize(quests.get(id).objectives().size());
                    });

                    // Act
                    QuestStatusSetup.put(questStatuses, PLAYER, QuestId.of(id.value()), QuestStatus.READY);

                    // Assert
                    assertThat(guidanceQuery.getGuidance(PLAYER).steps()).anySatisfy(step -> {
                        assertThat(step.questId()).isEqualTo(id);
                        assertThat(step.action()).isEqualTo(CampaignGuidanceAction.CLAIM_REWARD);
                    });

                    // Act
                    questLifecycle.interact(PLAYER, QuestId.of(id.value()));

                    // Assert
                    assertThat(QuestStatusSetup.get(questStatuses, PLAYER, QuestId.of(id.value()))).contains(QuestStatus.COMPLETED);
                }
            }
        }

        @Test
        void neverBorrowAnotherStoryStepForUntrackedCampaigns() {
            // Arrange
            for (Campaign campaign : campaignDefinitions) {
                CampaignLogs.seed(campaignCache, PLAYER, campaign.getId(), CampaignStatus.IN_PROGRESS);
            }

            // Act
            var overview = overviewQuery.overviewFor(PLAYER);

            // Assert
            assertThat(overview).allSatisfy(entry -> {
                assertThat(entry.tracked()).isFalse();
                assertThat(entry.nextGuidanceStep()).isEmpty();
            });
        }
    }

    @Nested
    class ExplicitQuestMenuDialogue {

        @Test
        void preservesLockedNpcOffersAndWaypointLocations() {
            // Arrange
            Quest quest = quests.values().stream().filter(value -> value.method() == Availability.DEFAULT)
                    .filter(value -> value.requirements().stream().anyMatch(req -> req instanceof
                            TalkToNpcRequirement))
                    .filter(value -> campaigns.findCampaignIdForQuest(value.id()).isPresent()).findFirst().orElseThrow();
            var campaign = campaigns.findById(campaigns.findCampaignIdForQuest(quest.id()).orElseThrow()).orElseThrow();
            reset(campaign);
            NpcId npcId = quest.requirements().stream().filter(req -> req instanceof
                    TalkToNpcRequirement)
                    .map(req -> ((TalkToNpcRequirement) req).npcId()).findFirst().orElseThrow();
            var npc = npcDefinitions.stream().filter(value -> value.id().equals(npcId)).findFirst().orElseThrow();
            dialogues.put(npcId, new Dialogue(DialogueId.of("menu_fixture"), "start", Map.of("start",
                    new DialogueNode("A village needs a hand.", List.of(
                            new DialogueChoice("Show me the work.", null, null, null,
                                    DialogueAction.OPEN_QUESTS, List.of())))), List.of(), 0));
            quest.requirements().stream().filter(req -> req instanceof CompletedQuestRequirement)
                    .forEach(req -> QuestStatusSetup.put(questStatuses, PLAYER, ((CompletedQuestRequirement) req).quest(), QuestStatus.COMPLETED));
            CampaignLogs.seed(campaignCache, PLAYER, campaign.getId(), CampaignStatus.IN_PROGRESS);
            CampaignLogs.seedTracked(campaignCache, PLAYER, campaign.getId());

            // Act
            var steps = guidanceQuery.getGuidance(PLAYER).steps();

            // Assert
            assertThat(steps).filteredOn(step -> step.questId().equals(quest.id()))
                    .anySatisfy(step -> {
                        assertThat(step.action()).isEqualTo(CampaignGuidanceAction.UNLOCK_AT_NPC);
                        var waypoint = CampaignGuidanceStepCard.from(step);
                        assertThat(waypoint.locationLabel()).contains(npc.displayName());
                        assertThat(waypoint.location()).contains(new GuidanceLocation(npc.world(), npc.x(), npc.y(), npc.z()));
                    });
            assertThat(QuestStatusSetup.get(questStatuses, PLAYER, quest.id())).contains(QuestStatus.LOCKED);
        }
    }

    @Nested
    class TransitionNotifications {

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void mergeCampaignFeedbackRegardlessOfSubscriberOrder(boolean notificationsFirst) {
            // Arrange
            registerTransitionListeners(notificationsFirst);
            Campaign campaign = campaignDefinitions.stream().filter(value -> !value.getNextCampaigns().isEmpty()).findFirst().orElseThrow();
            reset(campaign);
            CampaignLogs.seed(campaignCache, PLAYER, campaign.getId(), CampaignStatus.IN_PROGRESS);
            CampaignLogs.seedTracked(campaignCache, PLAYER, campaign.getId());
            campaign.getQuests().forEach(id -> QuestStatusSetup.put(questStatuses, PLAYER, id, QuestStatus.COMPLETED));
            QuestId finalQuest = campaign.getCompletion().getFinalQuest();
            QuestStatusSetup.put(questStatuses, PLAYER, QuestId.of(finalQuest.value()), QuestStatus.READY);

            // Act
            questLifecycle.interact(PLAYER, QuestId.of(finalQuest.value()));

            // Assert
            assertThat(notifications).isEmpty();

            // Act
            scheduler.advanceTimeBy(Duration.ofMillis(50));

            // Assert
            assertThat(campaignState.getCampaignStatus(PLAYER, campaign.getId())).contains(CampaignStatus.COMPLETED);
            campaign.getNextCampaigns().forEach(id -> assertThat(campaignState.getCampaignStatus(PLAYER, id)).contains(CampaignStatus.AVAILABLE));
            assertThat(notifications).hasSize(1 + campaign.getNextCampaigns().size());
            assertThat(notifications.getFirst()).isInstanceOfSatisfying(Notification.GuidedTitle.class, notice -> {
                assertThat(notice.key()).isEqualTo("campaign-completed");
                assertThat(notice.guidance()).contains(quests.get(finalQuest).name());
            });
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void guideAfterRealActivationAndUnlocks(boolean notificationsFirst) {
            // Arrange
            registerTransitionListeners(notificationsFirst);
            Campaign campaign = campaignDefinitions.stream().filter(value -> value.getRequirements().isEmpty()).findFirst().orElseThrow();
            reset(campaign);

            // Act
            campaignLifecycle.interact(PLAYER, campaign.getId());

            // Assert
            assertThat(notifications).isEmpty();

            // Act
            scheduler.advanceTimeBy(Duration.ofMillis(50));

            // Assert
            assertThat(guidanceQuery.getGuidance(PLAYER).steps()).isNotEmpty();
            assertThat(notifications).singleElement().isInstanceOfSatisfying(Notification.GuidedTitle.class, notice ->
                    assertThat(notice.key()).isEqualTo("campaign-activated"));
        }
    }

    private void reset(Campaign campaign) {
        quests.keySet().forEach(id -> QuestStatusSetup.put(questStatuses, PLAYER, id, QuestStatus.LOCKED));
        campaignDefinitions.forEach(value -> CampaignLogs.seed(campaignCache, PLAYER, value.getId(),
                value.getRequirements().isEmpty() ? CampaignStatus.AVAILABLE : CampaignStatus.LOCKED));
        completeParents(campaign);
        CampaignLogs.seed(campaignCache, PLAYER, campaign.getId(), CampaignStatus.AVAILABLE);
    }

    private void completeParents(Campaign campaign) {
        campaign.getRequirements().forEach(requirement -> {
            Campaign parent = campaigns.findById(requirement.getCampaign()).orElseThrow();
            completeParents(parent);
            parent.getQuests().forEach(id -> QuestStatusSetup.put(questStatuses, PLAYER, id, QuestStatus.COMPLETED));
            CampaignLogs.seed(campaignCache, PLAYER, parent.getId(), CampaignStatus.COMPLETED);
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

    private Map<DialogueId, Dialogue> loadDialogues() throws Exception {
        Map<DialogueId, Dialogue> result = new LinkedHashMap<>();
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
