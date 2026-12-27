package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceContact;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceObjective;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceState;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceStep;
import io.github.kevinkowalczyk.adventara.campaign.application.model.GuidanceLocation;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.dialogue.application.model.DialogueQuestOffer;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueQuestOfferQuery;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.campaign.application.model.NpcQuestOffer;
import io.github.kevinkowalczyk.adventara.campaign.application.model.NpcQuestOfferAction;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.NpcQuestOfferQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CampaignGuidanceQueryServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString(
            "76980c44-c48b-4799-b264-8a32bc538f9a");
    private static final CampaignId CAMPAIGN_ID = CampaignId.of("ashwood_alarm");

    @Nested
    class Readiness {

        @ParameterizedTest
        @EnumSource(
                value = PlayerDataReadinessState.class,
                names = {"LOADING", "FAILED", "UNAVAILABLE"})
        void returnsTheReadinessStateBeforeReadingPlayerData(
                PlayerDataReadinessState readinessState
        ) {
            // Arrange
            Fixture fixture = new Fixture();
            fixture.readiness.current = new PlayerDataReadiness(17, readinessState);

            // Act
            CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

            // Assert
            assertThat(guidance)
                    .isEqualTo(new CampaignGuidance(
                            17, guidanceState(readinessState), Optional.empty(), List.of()));
            assertThat(fixture.readiness.reads).isEqualTo(1);
            assertThat(fixture.campaignState.trackedReads).isZero();
            assertThat(fixture.campaigns.reads).isZero();
            assertThat(fixture.quests.reads).isZero();
            assertThat(fixture.statuses.reads).isZero();
            assertThat(fixture.progress.reads).isZero();
            assertThat(fixture.npcs.reads).isZero();
            assertThat(fixture.npcOffers.reads).isZero();
            assertThat(fixture.dialogueOffers.reads).isZero();
        }

        @Test
        void discardsTheSnapshotWhenReadinessGenerationChangesDuringTheQuery() {
            // Arrange
            Fixture fixture = new Fixture();
            fixture.readiness.answers = List.of(
                    new PlayerDataReadiness(1, PlayerDataReadinessState.READY),
                    new PlayerDataReadiness(2, PlayerDataReadinessState.READY));
            fixture.campaigns.questIds = List.of(QuestId.of("ready"));
            Quest ready = quest("ready", "Ready quest", Availability.DEFAULT);
            fixture.quests.definitions.put(ready.id(), ready);
            fixture.statuses.values.put(QuestId.of("ready"), QuestStatus.READY);

            // Act
            CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

            // Assert
            assertThat(guidance).isEqualTo(new CampaignGuidance(
                    2, CampaignGuidanceState.LOADING, Optional.empty(), List.of()));
            assertThat(fixture.readiness.reads).isEqualTo(2);
        }

        @ParameterizedTest
        @EnumSource(value = PlayerDataReadinessState.class, names = {"FAILED", "UNAVAILABLE"})
        void discardsTheSnapshotWhenReadinessIsLostDuringTheQuery(
                PlayerDataReadinessState state
        ) {
            // Arrange
            Fixture fixture = new Fixture();
            fixture.readiness.answers = List.of(
                    new PlayerDataReadiness(1, PlayerDataReadinessState.READY),
                    new PlayerDataReadiness(1, state));
            fixture.campaigns.questIds = List.of(QuestId.of("ready"));
            Quest ready = quest("ready", "Ready quest", Availability.DEFAULT);
            fixture.quests.definitions.put(ready.id(), ready);
            fixture.statuses.values.put(QuestId.of("ready"), QuestStatus.READY);

            // Act
            CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

            // Assert
            assertThat(guidance).isEqualTo(new CampaignGuidance(
                    1, guidanceState(state), Optional.empty(), List.of()));
            assertThat(fixture.readiness.reads).isEqualTo(2);
        }
    }

    @Nested
    class TrackedCampaign {

        @Test
        void distinguishesNoTrackedCampaignFromAnotherActiveCampaign() {
            // Arrange
            Fixture fixture = new Fixture();
            fixture.campaignState.trackedCampaignId = Optional.empty();

            // Act
            CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

            // Assert
            assertThat(guidance.state()).isEqualTo(CampaignGuidanceState.NO_TRACKED_CAMPAIGN);
            assertThat(guidance.campaignId()).isEmpty();
            assertThat(guidance.steps()).isEmpty();
            assertThat(fixture.campaignState.trackedReads).isEqualTo(1);
            assertThat(fixture.campaignState.statusReads).isZero();
            assertThat(fixture.campaigns.reads).isZero();
            assertThat(fixture.quests.reads).isZero();
            assertThat(fixture.npcOffers.reads).isZero();
            assertThat(fixture.dialogueOffers.reads).isZero();
        }

        @Test
        void returnsNoStepsForUntrackedDefinitionOrNonInProgressCampaign() {
            // Arrange
            Fixture unknownCampaign = new Fixture();
            unknownCampaign.campaignState.campaignStatus = Optional.of(CampaignStatus.IN_PROGRESS);
            unknownCampaign.campaigns.definitions.clear();

            Fixture inactiveCampaign = new Fixture();
            inactiveCampaign.campaignState.campaignStatus = Optional.of(CampaignStatus.AVAILABLE);

            // Act
            CampaignGuidance unknown = unknownCampaign.query.getGuidance(PLAYER_ID);
            CampaignGuidance inactive = inactiveCampaign.query.getGuidance(PLAYER_ID);

            // Assert
            assertThat(unknown.state()).isEqualTo(CampaignGuidanceState.NO_STEPS);
            assertThat(unknown.campaignId()).contains(CAMPAIGN_ID);
            assertThat(inactive.state()).isEqualTo(CampaignGuidanceState.NO_STEPS);
            assertThat(inactive.campaignId()).contains(CAMPAIGN_ID);
            assertThat(unknownCampaign.campaignState.statusReads).isEqualTo(1);
            assertThat(unknownCampaign.campaigns.reads).isEqualTo(1);
            assertThat(unknownCampaign.quests.reads).isZero();
            assertThat(unknownCampaign.statuses.reads).isZero();
            assertThat(unknownCampaign.npcOffers.reads).isZero();
            assertThat(unknownCampaign.dialogueOffers.reads).isZero();
            assertThat(inactiveCampaign.campaignState.statusReads).isEqualTo(1);
            assertThat(inactiveCampaign.campaigns.reads).isZero();
            assertThat(inactiveCampaign.npcOffers.reads).isZero();
        }

        @Test
        void followsTheCurrentTrackedCampaignOnEachRead() {
            // Arrange
            Fixture fixture = new Fixture();
            fixture.campaigns.definitions.put(CampaignId.of("side_story"), campaign("side_story"));
            fixture.campaigns.questIds = List.of(QuestId.of("first_quest"));
            fixture.quests.definitions.put(
                    QuestId.of("first_quest"), quest("first_quest", "First quest", Availability.DEFAULT));
            fixture.quests.definitions.put(
                    QuestId.of("second_quest"), quest("second_quest", "Second quest", Availability.DEFAULT));
            fixture.statuses.values.put(QuestId.of("first_quest"), QuestStatus.READY);
            fixture.statuses.values.put(QuestId.of("second_quest"), QuestStatus.ACTIVE);

            // Act
            CampaignGuidance first = fixture.query.getGuidance(PLAYER_ID);
            fixture.campaignState.trackedCampaignId = Optional.of(CampaignId.of("side_story"));
            fixture.campaigns.questIds = List.of(QuestId.of("second_quest"));
            CampaignGuidance second = fixture.query.getGuidance(PLAYER_ID);

            // Assert
            assertThat(first.campaignId()).contains(CAMPAIGN_ID);
            assertThat(first.highlightedStep().orElseThrow().questId()).isEqualTo(QuestId.of("first_quest"));
            assertThat(second.campaignId()).contains(CampaignId.of("side_story"));
            assertThat(second.highlightedStep().orElseThrow().questId()).isEqualTo(QuestId.of("second_quest"));
            assertThat(fixture.campaignState.trackedReads).isEqualTo(2);
            assertThat(fixture.campaignState.statusReads).isEqualTo(2);
        }
    }

    @Nested
    class Routes {

        @Test
        void copiesConfiguredContactAndHorizontalObjectiveLocations() {
            // Arrange
            Fixture fixture = new Fixture();
            fixture.campaigns.questIds = List.of(QuestId.of("hunt"), QuestId.of("offer"));
            fixture.quests.definitions.put(QuestId.of("hunt"), quest("hunt", "Hunt", Availability.DEFAULT)
                    .toBuilder().objectives(List.of(
                            new EntityKillObjective(ObjectiveKey.of("spiders"), "Hunt spiders",
                                    new EnemyKey("minecraft:spider"), 4,
                                    Optional.of(new QuestArea("forest", 12.5, -9, 20))),
                            new VisitLocationObjective(ObjectiveKey.of("tower"), "Scout tower",
                                    new QuestArea("world", 120, -340, 15, Optional.of("Old Watchtower"))),
                            new BlockObjective(ObjectiveKey.of("logs"), "Gather logs", BlockKey.minecraft("oak_log"), 8)))
                    .build());
            fixture.quests.definitions.put(QuestId.of("offer"), quest("offer", "Offer", Availability.DEFAULT));
            fixture.statuses.values.putAll(Map.of(QuestId.of("hunt"), QuestStatus.ACTIVE, QuestId.of("offer"), QuestStatus.LOCKED));
            fixture.progress.values.put(QuestId.of("hunt"), Map.of(ObjectiveKey.of("spiders"), 2));
            fixture.npcs.definitions = List.of(new NpcDefinition(
                    NpcId.of("farmer"), "Farmer Elin", List.of(), "village", 42, 65, -31, 0));
            fixture.npcOffers.byNpc.put(NpcId.of("farmer"), List.of(
                    new NpcQuestOffer(NpcId.of("farmer"), QuestId.of("offer"), NpcQuestOfferAction.UNLOCK_AT_NPC)));

            // Act
            CampaignGuidance result = fixture.query.getGuidance(PLAYER_ID);

            // Assert
            CampaignGuidanceStep hunt = result.steps().getFirst();
            assertThat(hunt.objectives().getFirst().area())
                    .contains(new GuidanceLocation("forest", 12.5, 0, -9));
            assertThat(hunt.objectives().getFirst().current()).isEqualTo(2);
            assertThat(hunt.objectives().get(1).area())
                    .contains(new GuidanceLocation("world", 120, 0, -340));
            assertThat(hunt.objectives().get(2).area()).isEmpty();
            assertThat(result.steps().get(1).contact().orElseThrow().location())
                    .contains(new GuidanceLocation("village", 42, 65, -31));
        }

        @Test
        void composesAllRealRoutesInPriorityCampaignAndNpcOrder() {
            // Arrange
            Fixture fixture = new Fixture();
            fixture.campaigns.questIds = List.of(
                    QuestId.of("unlocked"), QuestId.of("ready_z"), QuestId.of("ready_a"), QuestId.of("active_z"), QuestId.of("active_a"),
                    QuestId.of("dialogue_only"), QuestId.of("npc_unlock"),
                    QuestId.of("completed"), QuestId.of("missing_status"), QuestId.of("missing_definition"), QuestId.of("unlocked"));

            Quest unlocked = quest("unlocked", "  Timber for the Barricades  ",
                    Availability.DEFAULT);
            Quest readyZ = quest("ready_z", "Ready Z", Availability.DEFAULT);
            Quest readyA = quest("ready_a", "Ready A", Availability.DEFAULT);
            Quest activeZ = quest("active_z", "Active Z", Availability.DEFAULT).toBuilder()
                    .objectives(List.of(
                            new BlockObjective(ObjectiveKey.of("logs"), "Gather oak logs", BlockKey.minecraft("oak_log"), 8)))
                    .build();
            Quest activeA = quest("active_a", "Active A", Availability.DEFAULT);
            Quest dialogueOnly = quest("dialogue_only", "Dialogue quest", Availability.DIALOGUE);
            Quest npcUnlock = quest("npc_unlock", "Unlock quest", Availability.DEFAULT);
            Quest completed = quest("completed", "Completed quest", Availability.DEFAULT);
            Quest missingStatus = quest("missing_status", "Missing status", Availability.DEFAULT);
            fixture.quests.definitions.put(unlocked.id(), unlocked);
            fixture.quests.definitions.put(readyZ.id(), readyZ);
            fixture.quests.definitions.put(readyA.id(), readyA);
            fixture.quests.definitions.put(activeZ.id(), activeZ);
            fixture.quests.definitions.put(activeA.id(), activeA);
            fixture.quests.definitions.put(dialogueOnly.id(), dialogueOnly);
            fixture.quests.definitions.put(npcUnlock.id(), npcUnlock);
            fixture.quests.definitions.put(completed.id(), completed);
            fixture.quests.definitions.put(missingStatus.id(), missingStatus);
            fixture.statuses.values.putAll(Map.of(
                    QuestId.of("unlocked"), QuestStatus.UNLOCKED,
                    QuestId.of("ready_z"), QuestStatus.READY,
                    QuestId.of("ready_a"), QuestStatus.READY,
                    QuestId.of("active_z"), QuestStatus.ACTIVE,
                    QuestId.of("active_a"), QuestStatus.ACTIVE,
                    QuestId.of("dialogue_only"), QuestStatus.LOCKED,
                    QuestId.of("npc_unlock"), QuestStatus.LOCKED,
                    QuestId.of("completed"), QuestStatus.COMPLETED,
                    QuestId.of("missing_definition"), QuestStatus.LOCKED));
            fixture.progress.values.put(QuestId.of("active_z"), new HashMap<>(Map.of(ObjectiveKey.of("logs"), 3)));

            NpcDefinition zeta = npc("zeta", "Miner Bram");
            NpcDefinition blankName = npc("beta", null);
            NpcDefinition alpha = npc("alpha", "Farmer Elin  ");
            NpcDefinition duplicateAlpha = npc("alpha", "ignored duplicate name");
            NpcDefinition emptyName = npc("gamma", "   ");
            NpcDefinition epsilon = npc("epsilon", "Merchant Sera");
            fixture.npcs.definitions = List.of(
                    zeta, blankName, alpha, duplicateAlpha, emptyName, epsilon);
            fixture.npcOffers.byNpc.put(NpcId.of("beta"), List.of(new NpcQuestOffer(
                    NpcId.of("beta"), QuestId.of("unlocked"), NpcQuestOfferAction.ACCEPT_AT_NPC)));
            fixture.npcOffers.byNpc.put(NpcId.of("gamma"), List.of(new NpcQuestOffer(
                    NpcId.of("gamma"), QuestId.of("unlocked"), NpcQuestOfferAction.ACCEPT_AT_NPC)));
            fixture.npcOffers.byNpc.put(NpcId.of("zeta"), List.of(
                    new NpcQuestOffer(NpcId.of("zeta"), QuestId.of("unlocked"), NpcQuestOfferAction.ACCEPT_AT_NPC),
                    new NpcQuestOffer(NpcId.of("ghost"), QuestId.of("unlocked"), NpcQuestOfferAction.ACCEPT_AT_NPC),
                    new NpcQuestOffer(NpcId.of("zeta"), QuestId.of("npc_unlock"), NpcQuestOfferAction.UNLOCK_AT_NPC),
                    new NpcQuestOffer(NpcId.of("zeta"), QuestId.of("missing_status"), NpcQuestOfferAction.UNLOCK_AT_NPC),
                    new NpcQuestOffer(NpcId.of("zeta"), QuestId.of("missing_definition"), NpcQuestOfferAction.UNLOCK_AT_NPC),
                    new NpcQuestOffer(NpcId.of("zeta"), QuestId.of("standalone"), NpcQuestOfferAction.UNLOCK_AT_NPC)));
            fixture.dialogueOffers.byNpc.put(NpcId.of("alpha"), List.of(
                    new DialogueQuestOffer(NpcId.of("alpha"), QuestId.of("dialogue_only")),
                    new DialogueQuestOffer(NpcId.of("alpha"), QuestId.of("npc_unlock")),
                    new DialogueQuestOffer(NpcId.of("alpha"), QuestId.of("missing_status"))));
            fixture.dialogueOffers.byNpc.put(NpcId.of("epsilon"), List.of(
                    new DialogueQuestOffer(NpcId.of("epsilon"), QuestId.of("dialogue_only"))));

            // Act
            CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

            // Assert
            assertThat(guidance.state()).isEqualTo(CampaignGuidanceState.AVAILABLE);
            assertThat(guidance.generation()).isEqualTo(1);
            assertThat(guidance.campaignId()).contains(CAMPAIGN_ID);
            assertThat(guidance.steps()).containsExactly(
                    step(QuestId.of("ready_z"), "Ready Z", CampaignGuidanceAction.CLAIM_REWARD),
                    step(QuestId.of("ready_a"), "Ready A", CampaignGuidanceAction.CLAIM_REWARD),
                    new CampaignGuidanceStep(QuestId.of("active_z"), "Active Z",
                            CampaignGuidanceAction.TRACK_OBJECTIVES, Optional.empty(),
                            List.of(new CampaignGuidanceObjective(
                                    ObjectiveKey.of("logs"), "Gather oak logs", 3, 8))),
                    new CampaignGuidanceStep(QuestId.of("active_a"), "Active A",
                            CampaignGuidanceAction.TRACK_OBJECTIVES, Optional.empty(), List.of()),
                    step(QuestId.of("unlocked"), "  Timber for the Barricades  ",
                            CampaignGuidanceAction.ACCEPT_FROM_JOURNAL),
                    contactStep(QuestId.of("unlocked"), "  Timber for the Barricades  ",
                            CampaignGuidanceAction.ACCEPT_AT_NPC, NpcId.of("beta"), "beta"),
                    contactStep(QuestId.of("unlocked"), "  Timber for the Barricades  ",
                            CampaignGuidanceAction.ACCEPT_AT_NPC, NpcId.of("gamma"), "gamma"),
                    contactStep(QuestId.of("unlocked"), "  Timber for the Barricades  ",
                            CampaignGuidanceAction.ACCEPT_AT_NPC, NpcId.of("zeta"), "Miner Bram"),
                    contactStep(QuestId.of("dialogue_only"), "Dialogue quest",
                            CampaignGuidanceAction.ACCEPT_IN_DIALOGUE, NpcId.of("alpha"), "Farmer Elin  "),
                    contactStep(QuestId.of("dialogue_only"), "Dialogue quest",
                            CampaignGuidanceAction.ACCEPT_IN_DIALOGUE, NpcId.of("epsilon"), "Merchant Sera"),
                    contactStep(QuestId.of("npc_unlock"), "Unlock quest",
                            CampaignGuidanceAction.ACCEPT_IN_DIALOGUE, NpcId.of("alpha"), "Farmer Elin  "),
                    contactStep(QuestId.of("npc_unlock"), "Unlock quest",
                            CampaignGuidanceAction.UNLOCK_AT_NPC, NpcId.of("zeta"), "Miner Bram"));
            assertThat(guidance.highlightedStep())
                    .contains(step(QuestId.of("ready_z"), "Ready Z", CampaignGuidanceAction.CLAIM_REWARD));
            assertThat(fixture.npcOffers.requestedNpcIds)
                    .containsExactly(NpcId.of("alpha"), NpcId.of("beta"), NpcId.of("epsilon"), NpcId.of("gamma"), NpcId.of("zeta"));
            assertThat(fixture.dialogueOffers.requestedNpcIds)
                    .containsExactly(NpcId.of("alpha"), NpcId.of("beta"), NpcId.of("epsilon"), NpcId.of("gamma"), NpcId.of("zeta"));
            assertThat(guidance.steps()).noneMatch(step ->
                    step.contact().map(CampaignGuidanceContact::npcId)
                            .filter(NpcId.of("ghost")::equals).isPresent());
            assertThat(fixture.quests.requestedIds).containsExactly(
                    QuestId.of("unlocked"), QuestId.of("ready_z"), QuestId.of("ready_a"), QuestId.of("active_z"), QuestId.of("active_a"), QuestId.of("dialogue_only"),
                    QuestId.of("npc_unlock"), QuestId.of("completed"), QuestId.of("missing_status"), QuestId.of("missing_definition"));
            assertThat(fixture.statuses.reads).isEqualTo(1);
            assertThat(fixture.progress.reads).isEqualTo(2);
            assertThat(fixture.npcs.reads).isEqualTo(1);
            assertThat(guidance.steps()).noneMatch(step ->
                    step.questId().equals(QuestId.of("completed"))
                            || step.questId().equals(QuestId.of("missing_status"))
                            || step.questId().equals(QuestId.of("missing_definition")));
        }

        @Test
        void returnsNoStepsWhenOnlyCompletedOrMissingQuestDataRemain() {
            // Arrange
            Fixture fixture = new Fixture();
            fixture.campaigns.questIds = List.of(QuestId.of("completed"), QuestId.of("missing_status"), QuestId.of("missing_definition"));
            Quest completed = quest("completed", "Already complete", Availability.DEFAULT);
            fixture.quests.definitions.put(completed.id(), completed);
            fixture.statuses.values.put(QuestId.of("completed"), QuestStatus.COMPLETED);
            fixture.statuses.values.put(QuestId.of("missing_definition"), QuestStatus.LOCKED);

            // Act
            CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

            // Assert
            assertThat(guidance.state()).isEqualTo(CampaignGuidanceState.NO_STEPS);
            assertThat(guidance.campaignId()).contains(CAMPAIGN_ID);
            assertThat(guidance.steps()).isEmpty();
            assertThat(fixture.npcs.reads).isEqualTo(1);
            assertThat(fixture.npcOffers.reads).isZero();
            assertThat(fixture.dialogueOffers.reads).isZero();
        }

        @Test
        void offersJournalAcceptanceWithoutAnNpcForAnUnlockedDefaultQuest() {
            // Arrange
            Fixture fixture = new Fixture();
            fixture.campaigns.questIds = List.of(QuestId.of("standalone_contact_free"));
            fixture.quests.definitions.put(QuestId.of("standalone_contact_free"), quest(
                    "standalone_contact_free", "Prepare the road", Availability.DEFAULT));
            fixture.statuses.values.put(QuestId.of("standalone_contact_free"), QuestStatus.UNLOCKED);

            // Act
            CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

            // Assert
            assertThat(guidance.steps()).containsExactly(step(
                    QuestId.of("standalone_contact_free"), "Prepare the road",
                    CampaignGuidanceAction.ACCEPT_FROM_JOURNAL));
            assertThat(fixture.npcOffers.reads).isZero();
            assertThat(fixture.dialogueOffers.reads).isZero();
        }

        @Test
        void showsReachableDialogueAcceptanceForAnUnlockedQuest() {
            // Arrange
            Fixture fixture = new Fixture();
            fixture.campaigns.questIds = List.of(QuestId.of("dialogue_only"));
            Quest dialogueOnly = quest("dialogue_only", "Dialogue quest", Availability.DIALOGUE);
            fixture.quests.definitions.put(dialogueOnly.id(), dialogueOnly);
            fixture.statuses.values.put(QuestId.of("dialogue_only"), QuestStatus.UNLOCKED);
            fixture.dialogueOffers.byNpc.put(NpcId.of("alpha"), List.of(
                    new DialogueQuestOffer(NpcId.of("alpha"), QuestId.of("dialogue_only"))));
            fixture.npcs.definitions = List.of(npc("alpha", "Farmer Elin"));

            // Act
            CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

            // Assert
            assertThat(guidance.state()).isEqualTo(CampaignGuidanceState.AVAILABLE);
            assertThat(guidance.steps()).containsExactly(contactStep(
                    QuestId.of("dialogue_only"), "Dialogue quest", CampaignGuidanceAction.ACCEPT_IN_DIALOGUE,
                    NpcId.of("alpha"), "Farmer Elin"));
        }
    }

    @Nested
    class Refresh {

        @Test
        void recomputesVisibleDialogueAndNpcStepsAsProgressChanges() {
            // Arrange
            Fixture fixture = new Fixture();
            fixture.campaigns.questIds = List.of(QuestId.of("first_story"), QuestId.of("active_goal"), QuestId.of("exploration"));
            Quest firstStory = quest("first_story", "A New Beginning", Availability.DIALOGUE);
            Quest activeGoal = quest("active_goal", "Prepare the village", Availability.DEFAULT).toBuilder()
                    .objectives(List.of(new BlockObjective(
                            ObjectiveKey.of("logs"), "Gather oak logs", BlockKey.minecraft("oak_log"), 8)))
                    .build();
            Quest exploration = quest(
                    "exploration", "Explore the old road", Availability.DEFAULT);
            fixture.quests.definitions.put(QuestId.of("first_story"), firstStory);
            fixture.quests.definitions.put(QuestId.of("active_goal"), activeGoal);
            fixture.quests.definitions.put(QuestId.of("exploration"), exploration);
            fixture.statuses.values.put(QuestId.of("first_story"), QuestStatus.LOCKED);
            fixture.statuses.values.put(QuestId.of("active_goal"), QuestStatus.LOCKED);
            fixture.statuses.values.put(QuestId.of("exploration"), QuestStatus.LOCKED);
            fixture.npcs.definitions = List.of(npc("farmer", "Farmer Elin"));
            fixture.dialogueOffers.byNpc.put(NpcId.of("farmer"), List.of(
                    new DialogueQuestOffer(NpcId.of("farmer"), QuestId.of("first_story"))));

            // Act
            CampaignGuidance first = fixture.query.getGuidance(PLAYER_ID);
            fixture.statuses.values.put(QuestId.of("first_story"), QuestStatus.COMPLETED);
            fixture.dialogueOffers.byNpc.clear();
            fixture.npcOffers.byNpc.put(NpcId.of("farmer"), List.of(new NpcQuestOffer(
                    NpcId.of("farmer"), QuestId.of("exploration"), NpcQuestOfferAction.UNLOCK_AT_NPC)));
            CampaignGuidance second = fixture.query.getGuidance(PLAYER_ID);
            fixture.statuses.values.put(QuestId.of("active_goal"), QuestStatus.ACTIVE);
            fixture.progress.values.put(QuestId.of("active_goal"), Map.of(ObjectiveKey.of("logs"), 5));
            CampaignGuidance third = fixture.query.getGuidance(PLAYER_ID);

            // Assert
            assertThat(first.steps()).containsExactly(contactStep(
                    QuestId.of("first_story"), "A New Beginning", CampaignGuidanceAction.ACCEPT_IN_DIALOGUE,
                    NpcId.of("farmer"), "Farmer Elin"));
            assertThat(second.steps()).containsExactly(contactStep(
                    QuestId.of("exploration"), "Explore the old road", CampaignGuidanceAction.UNLOCK_AT_NPC,
                    NpcId.of("farmer"), "Farmer Elin"));
            assertThat(third.steps()).containsExactly(
                    new CampaignGuidanceStep(QuestId.of("active_goal"), "Prepare the village",
                            CampaignGuidanceAction.TRACK_OBJECTIVES, Optional.empty(),
                            List.of(new CampaignGuidanceObjective(
                                    ObjectiveKey.of("logs"), "Gather oak logs", 5, 8))),
                    contactStep(QuestId.of("exploration"), "Explore the old road",
                            CampaignGuidanceAction.UNLOCK_AT_NPC, NpcId.of("farmer"), "Farmer Elin"));
            assertThat(first.steps()).noneMatch(step -> step.questId().equals(QuestId.of("exploration")));
            assertThat(second.steps()).noneMatch(step -> step.questId().equals(QuestId.of("first_story")));
        }

        @Test
        void returnsAnImmutableSnapshotOfActiveQuestProgress() {
            // Arrange
            Fixture fixture = new Fixture();
            fixture.campaigns.questIds = List.of(QuestId.of("active"));
            List<Objective> activeObjectives = new ArrayList<>(List.of(
                    new BlockObjective(ObjectiveKey.of("logs"), "Gather oak logs", BlockKey.minecraft("oak_log"), 8)));
            Quest active = quest("active", "Active quest", Availability.DEFAULT).toBuilder()
                    .objectives(activeObjectives)
                    .build();
            fixture.quests.definitions.put(active.id(), active);
            fixture.statuses.values.put(QuestId.of("active"), QuestStatus.ACTIVE);
            fixture.progress.values.put(QuestId.of("active"), new HashMap<>(Map.of(ObjectiveKey.of("logs"), 3)));

            // Act
            CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);
            CampaignGuidanceStep activeStep = guidance.highlightedStep().orElseThrow();

            // Assert
            assertThat(activeStep.objectives())
                    .containsExactly(new CampaignGuidanceObjective(
                            ObjectiveKey.of("logs"), "Gather oak logs", 3, 8));

            // Act
            activeObjectives.clear();
            fixture.progress.values.get(QuestId.of("active")).clear();
            fixture.statuses.values.clear();

            // Assert
            assertThat(activeStep.questName()).isEqualTo("Active quest");
            assertThat(activeStep.objectives())
                    .containsExactly(new CampaignGuidanceObjective(
                            ObjectiveKey.of("logs"), "Gather oak logs", 3, 8));
            assertThatThrownBy(() -> guidance.steps().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> activeStep.objectives().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    private static CampaignGuidanceState guidanceState(PlayerDataReadinessState state) {
        return switch (state) {
            case LOADING -> CampaignGuidanceState.LOADING;
            case FAILED -> CampaignGuidanceState.FAILED;
            case UNAVAILABLE -> CampaignGuidanceState.UNAVAILABLE;
            case READY -> throw new IllegalArgumentException("Expected a non-ready state");
        };
    }

    private static CampaignGuidanceStep step(
            QuestId questId, String questName, CampaignGuidanceAction action
    ) {
        return new CampaignGuidanceStep(
                QuestId.of(questId.value()), questName, action, Optional.empty(), List.of());
    }

    private static CampaignGuidanceStep contactStep(
            QuestId questId,
            String questName,
            CampaignGuidanceAction action,
            NpcId npcId,
            String displayName
    ) {
        return new CampaignGuidanceStep(
                QuestId.of(questId.value()), questName, action,
                Optional.of(new CampaignGuidanceContact(npcId, displayName,
                        Optional.of(new GuidanceLocation("world", 0, 64, 0)))), List.of());
    }

    private static Quest quest(String id, String name, Availability availability) {
        return Quest.builder()
                .id(QuestId.of(id))
                .name(name)
                .method(availability)
                .questType(QuestType.EXPLORATION)
                .build();
    }

    private static NpcDefinition npc(String id, String displayName) {
        return new NpcDefinition(NpcId.of(id), displayName, null, "world", 0, 64, 0, 0);
    }

    private static final class Fixture {

        private final FakeReadiness readiness = new FakeReadiness();
        private final FakeCampaignState campaignState = new FakeCampaignState();
        private final FakeCampaignRepository campaigns = new FakeCampaignRepository();
        private final FakeQuestService quests = new FakeQuestService();
        private final FakeQuestStatusService statuses = new FakeQuestStatusService();
        private final FakeQuestProgressService progress = new FakeQuestProgressService();
        private final FakeNpcCatalog npcs = new FakeNpcCatalog();
        private final FakeNpcQuestOfferQuery npcOffers = new FakeNpcQuestOfferQuery();
        private final FakeDialogueQuestOfferQuery dialogueOffers =
                new FakeDialogueQuestOfferQuery();
        private final CampaignGuidanceQuery query = new CampaignGuidanceQueryService(
                readiness, campaignState, campaigns, quests, statuses, progress,
                npcs, npcOffers, dialogueOffers);

        private Fixture() {
            campaigns.definitions.put(CAMPAIGN_ID, campaign(CAMPAIGN_ID.value()));
        }
    }

    private static Campaign campaign(String id) {
        return Campaign.builder()
                .id(CampaignId.of(id))
                .name(id)
                .build();
    }

    private static final class FakeReadiness implements PlayerDataReadinessQuery {

        private PlayerDataReadiness current = new PlayerDataReadiness(
                1, PlayerDataReadinessState.READY);
        private List<PlayerDataReadiness> answers = List.of();
        private int reads;

        @Override
        public PlayerDataReadiness getReadiness(UUID playerId) {
            reads++;
            if (reads <= answers.size()) {
                return answers.get(reads - 1);
            }
            return current;
        }
    }

    private static final class FakeCampaignState implements PlayerCampaignStateReader {

        private Optional<CampaignId> trackedCampaignId = Optional.of(CAMPAIGN_ID);
        private Optional<CampaignStatus> campaignStatus = Optional.of(CampaignStatus.IN_PROGRESS);
        private int trackedReads;
        private int statusReads;

        @Override
        public Optional<CampaignId> getTrackedCampaignId(UUID playerId) {
            trackedReads++;
            return trackedCampaignId;
        }

        @Override
        public Optional<CampaignStatus> getCampaignStatus(UUID playerId, CampaignId campaignId) {
            statusReads++;
            return campaignStatus;
        }

        @Override
        public PlayerCampaignStatuses getCampaignStatuses(UUID playerId) {
            throw new AssertionError("guidance reads the tracked campaign status only");
        }

        @Override
        public Collection<CampaignId> getCampaignIdsWithStatus(UUID playerId, CampaignStatus status) {
            throw new AssertionError("guidance reads the tracked campaign status only");
        }
    }

    private static final class FakeCampaignRepository implements CampaignRepository {

        private final Map<CampaignId, Campaign> definitions = new LinkedHashMap<>();
        private List<QuestId> questIds = List.of();
        private int reads;

        @Override
        public List<Campaign> findAll() {
            reads++;
            return List.copyOf(definitions.values());
        }

        @Override
        public Optional<Campaign> findById(CampaignId campaignId) {
            reads++;
            return Optional.ofNullable(definitions.get(campaignId));
        }

        @Override
        public List<QuestId> getQuestIds(CampaignId campaignId) {
            reads++;
            return questIds;
        }

        @Override
        public Optional<CampaignId> findCampaignIdForQuest(QuestId questId) {
            reads++;
            return Optional.empty();
        }

        @Override
        public Collection<QuestId> getStandaloneQuestIds() {
            reads++;
            return Set.of();
        }
    }

    private static final class FakeQuestService implements QuestCatalogQuery {

        private final Map<QuestId, Quest> definitions = new LinkedHashMap<>();
        private final List<QuestId> requestedIds = new ArrayList<>();
        private int reads;

        @Override
        public Map<QuestId, Quest> allQuests() {
            throw new AssertionError("guidance must not load all quests");
        }

        @Override
        public Map<QuestId, Quest> playableQuests() {
            throw new AssertionError("guidance must not load playable quests");
        }

        @Override
        public Optional<Quest> getQuest(QuestId key) {
            reads++;
            requestedIds.add(key);
            return Optional.ofNullable(definitions.get(key));
        }
    }

    private static final class FakeQuestStatusService implements QuestStatusQuery {

        private final Map<QuestId, QuestStatus> values = new HashMap<>();
        private int reads;

        @Override
        public boolean isActive(UUID player, QuestId questId) {
            throw new AssertionError("guidance should read one status snapshot");
        }

        @Override
        public PlayerQuestStatuses allFor(UUID playerId) {
            reads++;
            return new PlayerQuestStatuses(playerId, values);
        }

        @Override
        public Optional<QuestStatus> statusOf(UUID player, QuestId quest) {
            throw new AssertionError("guidance should read one status snapshot");
        }

        @Override
        public Set<QuestId> keysWithStatus(UUID player, QuestStatus questStatus) {
            throw new AssertionError("guidance should read one status snapshot");
        }
    }

    private static final class FakeQuestProgressService implements QuestProgressQuery {

        private final Map<QuestId, Map<ObjectiveKey, Integer>> values = new HashMap<>();
        private int reads;

        @Override
        public int currentProgress(UUID player, QuestId questId, ObjectiveKey objectiveKey) {
            throw new AssertionError("guidance should copy one progress snapshot");
        }

        @Override
        public Map<ObjectiveKey, Integer> progressOf(UUID player, QuestId questId) {
            reads++;
            return values.getOrDefault(questId, Map.of());
        }

        @Override
        public PlayerQuestProgress allProgressOf(UUID player) {
            throw new AssertionError("guidance reads progress of selected quests only");
        }
    }

    private static final class FakeNpcCatalog implements NpcCatalogQuery {

        private List<NpcDefinition> definitions = List.of();
        private int reads;

        @Override
        public Optional<NpcDefinition> find(NpcId npcId) {
            throw new AssertionError("guidance should use loaded NPC definitions");
        }

        @Override
        public List<NpcDefinition> all() {
            reads++;
            return definitions;
        }

        @Override
        public String displayNameOf(NpcId npcId) {
            return definitions.stream().filter(definition -> definition.id().equals(npcId))
                    .findFirst().map(NpcDefinition::displayName)
                    .filter(name -> !name.isBlank()).orElse(npcId.value());
        }
    }

    private static final class FakeNpcQuestOfferQuery implements NpcQuestOfferQuery {

        private final Map<NpcId, List<NpcQuestOffer>> byNpc = new HashMap<>();
        private final List<NpcId> requestedNpcIds = new ArrayList<>();
        private int reads;

        @Override
        public List<NpcQuestOffer> findOffers(UUID playerId, NpcId npcId) {
            reads++;
            requestedNpcIds.add(npcId);
            return byNpc.getOrDefault(npcId, List.of());
        }
    }

    private static final class FakeDialogueQuestOfferQuery implements DialogueQuestOfferQuery {

        private final Map<NpcId, List<DialogueQuestOffer>> byNpc = new HashMap<>();
        private final List<NpcId> requestedNpcIds = new ArrayList<>();
        private int reads;

        @Override
        public List<DialogueQuestOffer> findReachableOffers(UUID playerId, NpcId npcId) {
            reads++;
            requestedNpcIds.add(npcId);
            return byNpc.getOrDefault(npcId, List.of());
        }
    }
}
