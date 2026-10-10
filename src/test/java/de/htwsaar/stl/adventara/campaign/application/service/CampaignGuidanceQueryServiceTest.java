package de.htwsaar.stl.adventara.campaign.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidance;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceAction;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceContact;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceObjective;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceState;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceStep;
import de.htwsaar.stl.adventara.campaign.application.port.PlayerCampaignStateReader;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.dialogue.application.model.DialogueQuestOffer;
import de.htwsaar.stl.adventara.dialogue.application.port.inbound.DialogueQuestOfferQuery;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockKey;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import de.htwsaar.stl.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadiness;
import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadinessState;
import de.htwsaar.stl.adventara.quest.application.model.NpcQuestOffer;
import de.htwsaar.stl.adventara.quest.application.model.NpcQuestOfferAction;
import de.htwsaar.stl.adventara.quest.application.port.inbound.NpcQuestOfferQuery;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CampaignGuidanceQueryServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString(
            "76980c44-c48b-4799-b264-8a32bc538f9a");
    private static final String CAMPAIGN_ID = "ashwood_alarm";

    @ParameterizedTest
    @EnumSource(
            value = PlayerDataReadinessState.class,
            names = {"LOADING", "FAILED", "UNAVAILABLE"})
    void getGuidance_ShouldReturnReadinessStateBeforeReadingPlayerData(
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
    void getGuidance_ShouldDistinguishNoTrackedCampaignFromAnotherActiveCampaign() {
        // Arrange
        Fixture fixture = new Fixture();
        fixture.campaignState.trackedCampaign = Optional.empty();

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
    void getGuidance_ShouldReturnNoStepsForUntrackedDefinitionOrNonInProgressCampaign() {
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
    void getGuidance_ShouldComposeAllRealRoutesInPriorityCampaignAndNpcOrder() {
        // Arrange
        Fixture fixture = new Fixture();
        fixture.campaigns.questIds = List.of(
                "unlocked", "ready_z", "ready_a", "active_z", "active_a",
                "dialogue_only", "npc_unlock",
                "completed", "missing_status", "missing_definition", "unlocked");

        Quest unlocked = quest("unlocked", "  Timber for the Barricades  ",
                Availability.DEFAULT);
        Quest readyZ = quest("ready_z", "Ready Z", Availability.DEFAULT);
        Quest readyA = quest("ready_a", "Ready A", Availability.DEFAULT);
        Quest activeZ = quest("active_z", "Active Z", Availability.DEFAULT);
        activeZ.setObjectives(List.of(
                new BlockObjective("logs", "Gather oak logs", BlockKey.minecraft("oak_log"), 8)));
        Quest activeA = quest("active_a", "Active A", Availability.DEFAULT);
        Quest dialogueOnly = quest("dialogue_only", "Dialogue quest", Availability.DIALOGUE);
        Quest npcUnlock = quest("npc_unlock", "Unlock quest", Availability.DEFAULT);
        Quest completed = quest("completed", "Completed quest", Availability.DEFAULT);
        Quest missingStatus = quest("missing_status", "Missing status", Availability.DEFAULT);
        fixture.quests.definitions.put(unlocked.getId(), unlocked);
        fixture.quests.definitions.put(readyZ.getId(), readyZ);
        fixture.quests.definitions.put(readyA.getId(), readyA);
        fixture.quests.definitions.put(activeZ.getId(), activeZ);
        fixture.quests.definitions.put(activeA.getId(), activeA);
        fixture.quests.definitions.put(dialogueOnly.getId(), dialogueOnly);
        fixture.quests.definitions.put(npcUnlock.getId(), npcUnlock);
        fixture.quests.definitions.put(completed.getId(), completed);
        fixture.quests.definitions.put(missingStatus.getId(), missingStatus);
        fixture.statuses.values.putAll(Map.of(
                "unlocked", QuestStatus.UNLOCKED,
                "ready_z", QuestStatus.READY,
                "ready_a", QuestStatus.READY,
                "active_z", QuestStatus.ACTIVE,
                "active_a", QuestStatus.ACTIVE,
                "dialogue_only", QuestStatus.LOCKED,
                "npc_unlock", QuestStatus.LOCKED,
                "completed", QuestStatus.COMPLETED,
                "missing_definition", QuestStatus.LOCKED));
        fixture.progress.values.put("active_z", new HashMap<>(Map.of("logs", 3)));

        NpcDefinition zeta = npc("zeta", "Miner Bram");
        NpcDefinition blankName = npc("beta", null);
        NpcDefinition alpha = npc("alpha", "Farmer Elin  ");
        NpcDefinition duplicateAlpha = npc("alpha", "ignored duplicate name");
        NpcDefinition emptyName = npc("gamma", "   ");
        NpcDefinition epsilon = npc("epsilon", "Merchant Sera");
        fixture.npcs.definitions = List.of(
                zeta, blankName, alpha, duplicateAlpha, emptyName, epsilon);
        fixture.npcOffers.byNpc.put("beta", List.of(new NpcQuestOffer(
                "beta", "unlocked", NpcQuestOfferAction.ACCEPT_AT_NPC)));
        fixture.npcOffers.byNpc.put("gamma", List.of(new NpcQuestOffer(
                "gamma", "unlocked", NpcQuestOfferAction.ACCEPT_AT_NPC)));
        fixture.npcOffers.byNpc.put("zeta", List.of(
                new NpcQuestOffer("zeta", "unlocked", NpcQuestOfferAction.ACCEPT_AT_NPC),
                new NpcQuestOffer("ghost", "unlocked", NpcQuestOfferAction.ACCEPT_AT_NPC),
                new NpcQuestOffer("zeta", "npc_unlock", NpcQuestOfferAction.UNLOCK_AT_NPC),
                new NpcQuestOffer("zeta", "missing_status", NpcQuestOfferAction.UNLOCK_AT_NPC),
                new NpcQuestOffer("zeta", "missing_definition", NpcQuestOfferAction.UNLOCK_AT_NPC),
                new NpcQuestOffer("zeta", "standalone", NpcQuestOfferAction.UNLOCK_AT_NPC)));
        fixture.dialogueOffers.byNpc.put("alpha", List.of(
                new DialogueQuestOffer("alpha", "dialogue_only"),
                new DialogueQuestOffer("alpha", "npc_unlock"),
                new DialogueQuestOffer("alpha", "missing_status")));
        fixture.dialogueOffers.byNpc.put("epsilon", List.of(
                new DialogueQuestOffer("epsilon", "dialogue_only")));

        // Act
        CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

        // Assert
        assertThat(guidance.state()).isEqualTo(CampaignGuidanceState.AVAILABLE);
        assertThat(guidance.generation()).isEqualTo(1);
        assertThat(guidance.campaignId()).contains(CAMPAIGN_ID);
        assertThat(guidance.steps()).containsExactly(
                step("ready_z", "Ready Z", CampaignGuidanceAction.CLAIM_REWARD),
                step("ready_a", "Ready A", CampaignGuidanceAction.CLAIM_REWARD),
                new CampaignGuidanceStep("active_z", "Active Z",
                        CampaignGuidanceAction.TRACK_OBJECTIVES, Optional.empty(),
                        List.of(new CampaignGuidanceObjective(
                                "logs", "Gather oak logs", 3, 8))),
                new CampaignGuidanceStep("active_a", "Active A",
                        CampaignGuidanceAction.TRACK_OBJECTIVES, Optional.empty(), List.of()),
                step("unlocked", "  Timber for the Barricades  ",
                        CampaignGuidanceAction.ACCEPT_FROM_JOURNAL),
                contactStep("unlocked", "  Timber for the Barricades  ",
                        CampaignGuidanceAction.ACCEPT_AT_NPC, "beta", "beta"),
                contactStep("unlocked", "  Timber for the Barricades  ",
                        CampaignGuidanceAction.ACCEPT_AT_NPC, "gamma", "gamma"),
                contactStep("unlocked", "  Timber for the Barricades  ",
                        CampaignGuidanceAction.ACCEPT_AT_NPC, "zeta", "Miner Bram"),
                contactStep("dialogue_only", "Dialogue quest",
                        CampaignGuidanceAction.ACCEPT_IN_DIALOGUE, "alpha", "Farmer Elin  "),
                contactStep("dialogue_only", "Dialogue quest",
                        CampaignGuidanceAction.ACCEPT_IN_DIALOGUE, "epsilon", "Merchant Sera"),
                contactStep("npc_unlock", "Unlock quest",
                        CampaignGuidanceAction.ACCEPT_IN_DIALOGUE, "alpha", "Farmer Elin  "),
                contactStep("npc_unlock", "Unlock quest",
                        CampaignGuidanceAction.UNLOCK_AT_NPC, "zeta", "Miner Bram"));
        assertThat(guidance.highlightedStep())
                .contains(step("ready_z", "Ready Z", CampaignGuidanceAction.CLAIM_REWARD));
        assertThat(fixture.npcOffers.requestedNpcIds)
                .containsExactly("alpha", "beta", "epsilon", "gamma", "zeta");
        assertThat(fixture.dialogueOffers.requestedNpcIds)
                .containsExactly("alpha", "beta", "epsilon", "gamma", "zeta");
        assertThat(guidance.steps()).noneMatch(step ->
                step.contact().map(CampaignGuidanceContact::npcId)
                        .filter("ghost"::equals).isPresent());
        assertThat(fixture.quests.requestedIds).containsExactly(
                "unlocked", "ready_z", "ready_a", "active_z", "active_a", "dialogue_only",
                "npc_unlock", "completed", "missing_status", "missing_definition");
        assertThat(fixture.statuses.reads).isEqualTo(1);
        assertThat(fixture.progress.reads).isEqualTo(2);
        assertThat(fixture.npcs.reads).isEqualTo(1);
        assertThat(guidance.steps()).noneMatch(step ->
                step.questId().equals("completed")
                        || step.questId().equals("missing_status")
                        || step.questId().equals("missing_definition"));
    }

    @Test
    void getGuidance_ShouldRecomputeVisibleDialogueAndNpcStepsAsProgressChanges() {
        // Arrange
        Fixture fixture = new Fixture();
        fixture.campaigns.questIds = List.of("first_story", "active_goal", "exploration");
        Quest firstStory = quest("first_story", "A New Beginning", Availability.DIALOGUE);
        Quest activeGoal = quest("active_goal", "Prepare the village", Availability.DEFAULT);
        activeGoal.setObjectives(List.of(new BlockObjective(
                "logs", "Gather oak logs", BlockKey.minecraft("oak_log"), 8)));
        Quest exploration = quest(
                "exploration", "Explore the old road", Availability.DEFAULT);
        fixture.quests.definitions.put("first_story", firstStory);
        fixture.quests.definitions.put("active_goal", activeGoal);
        fixture.quests.definitions.put("exploration", exploration);
        fixture.statuses.values.put("first_story", QuestStatus.LOCKED);
        fixture.statuses.values.put("active_goal", QuestStatus.LOCKED);
        fixture.statuses.values.put("exploration", QuestStatus.LOCKED);
        fixture.npcs.definitions = List.of(npc("farmer", "Farmer Elin"));
        fixture.dialogueOffers.byNpc.put("farmer", List.of(
                new DialogueQuestOffer("farmer", "first_story")));

        // Act
        CampaignGuidance first = fixture.query.getGuidance(PLAYER_ID);
        fixture.statuses.values.put("first_story", QuestStatus.COMPLETED);
        fixture.dialogueOffers.byNpc.clear();
        fixture.npcOffers.byNpc.put("farmer", List.of(new NpcQuestOffer(
                "farmer", "exploration", NpcQuestOfferAction.UNLOCK_AT_NPC)));
        CampaignGuidance second = fixture.query.getGuidance(PLAYER_ID);
        fixture.statuses.values.put("active_goal", QuestStatus.ACTIVE);
        fixture.progress.values.put("active_goal", Map.of("logs", 5));
        CampaignGuidance third = fixture.query.getGuidance(PLAYER_ID);

        // Assert
        assertThat(first.steps()).containsExactly(contactStep(
                "first_story", "A New Beginning", CampaignGuidanceAction.ACCEPT_IN_DIALOGUE,
                "farmer", "Farmer Elin"));
        assertThat(second.steps()).containsExactly(contactStep(
                "exploration", "Explore the old road", CampaignGuidanceAction.UNLOCK_AT_NPC,
                "farmer", "Farmer Elin"));
        assertThat(third.steps()).containsExactly(
                new CampaignGuidanceStep("active_goal", "Prepare the village",
                        CampaignGuidanceAction.TRACK_OBJECTIVES, Optional.empty(),
                        List.of(new CampaignGuidanceObjective(
                                "logs", "Gather oak logs", 5, 8))),
                contactStep("exploration", "Explore the old road",
                        CampaignGuidanceAction.UNLOCK_AT_NPC, "farmer", "Farmer Elin"));
        assertThat(first.steps()).noneMatch(step -> step.questId().equals("exploration"));
        assertThat(second.steps()).noneMatch(step -> step.questId().equals("first_story"));
    }

    @Test
    void getGuidance_ShouldReturnAnImmutableSnapshotOfActiveQuestProgress() {
        // Arrange
        Fixture fixture = new Fixture();
        fixture.campaigns.questIds = List.of("active");
        List<Objective> activeObjectives = new ArrayList<>(List.of(
                new BlockObjective("logs", "Gather oak logs", BlockKey.minecraft("oak_log"), 8)));
        Quest active = quest("active", "Active quest", Availability.DEFAULT);
        active.setObjectives(activeObjectives);
        fixture.quests.definitions.put(active.getId(), active);
        fixture.statuses.values.put("active", QuestStatus.ACTIVE);
        fixture.progress.values.put("active", new HashMap<>(Map.of("logs", 3)));

        // Act
        CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

        // Assert
        CampaignGuidanceStep activeStep = guidance.highlightedStep().orElseThrow();
        assertThat(activeStep.objectives())
                .containsExactly(new CampaignGuidanceObjective(
                        "logs", "Gather oak logs", 3, 8));
        active.setName("Changed after query");
        activeObjectives.clear();
        fixture.progress.values.get("active").clear();
        fixture.statuses.values.clear();
        assertThat(activeStep.questName()).isEqualTo("Active quest");
        assertThat(activeStep.objectives())
                .containsExactly(new CampaignGuidanceObjective(
                        "logs", "Gather oak logs", 3, 8));
        assertThatThrownBy(() -> guidance.steps().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> activeStep.objectives().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void getGuidance_ShouldReturnNoStepsWhenOnlyCompletedOrMissingQuestDataRemain() {
        // Arrange
        Fixture fixture = new Fixture();
        fixture.campaigns.questIds = List.of("completed", "missing_status", "missing_definition");
        Quest completed = quest("completed", "Already complete", Availability.DEFAULT);
        fixture.quests.definitions.put(completed.getId(), completed);
        fixture.statuses.values.put("completed", QuestStatus.COMPLETED);
        fixture.statuses.values.put("missing_definition", QuestStatus.LOCKED);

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
    void getGuidance_ShouldOfferJournalAcceptanceWithoutAnNpcForUnlockedDefaultQuest() {
        // Arrange
        Fixture fixture = new Fixture();
        fixture.campaigns.questIds = List.of("standalone_contact_free");
        fixture.quests.definitions.put("standalone_contact_free", quest(
                "standalone_contact_free", "Prepare the road", Availability.DEFAULT));
        fixture.statuses.values.put("standalone_contact_free", QuestStatus.UNLOCKED);

        // Act
        CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

        // Assert
        assertThat(guidance.steps()).containsExactly(step(
                "standalone_contact_free", "Prepare the road",
                CampaignGuidanceAction.ACCEPT_FROM_JOURNAL));
        assertThat(fixture.npcOffers.reads).isZero();
        assertThat(fixture.dialogueOffers.reads).isZero();
    }

    @Test
    void getGuidance_ShouldNotInventJournalAcceptanceForUnlockedDialogueQuest() {
        // Arrange
        Fixture fixture = new Fixture();
        fixture.campaigns.questIds = List.of("dialogue_only");
        Quest dialogueOnly = quest("dialogue_only", "Dialogue quest", Availability.DIALOGUE);
        fixture.quests.definitions.put(dialogueOnly.getId(), dialogueOnly);
        fixture.statuses.values.put("dialogue_only", QuestStatus.UNLOCKED);
        fixture.dialogueOffers.byNpc.put("alpha", List.of(
                new DialogueQuestOffer("alpha", "dialogue_only")));
        fixture.npcs.definitions = List.of(npc("alpha", "Farmer Elin"));

        // Act
        CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

        // Assert
        assertThat(guidance.state()).isEqualTo(CampaignGuidanceState.NO_STEPS);
        assertThat(guidance.steps()).isEmpty();
    }

    @Test
    void getGuidance_ShouldFollowTheCurrentTrackedCampaignOnEachRead() {
        // Arrange
        Fixture fixture = new Fixture();
        fixture.campaigns.definitions.put("side_story", campaign("side_story"));
        fixture.campaigns.questIds = List.of("first_quest");
        fixture.quests.definitions.put(
                "first_quest", quest("first_quest", "First quest", Availability.DEFAULT));
        fixture.quests.definitions.put(
                "second_quest", quest("second_quest", "Second quest", Availability.DEFAULT));
        fixture.statuses.values.put("first_quest", QuestStatus.READY);
        fixture.statuses.values.put("second_quest", QuestStatus.ACTIVE);

        // Act
        CampaignGuidance first = fixture.query.getGuidance(PLAYER_ID);
        fixture.campaignState.trackedCampaign = Optional.of("side_story");
        fixture.campaigns.questIds = List.of("second_quest");
        CampaignGuidance second = fixture.query.getGuidance(PLAYER_ID);

        // Assert
        assertThat(first.campaignId()).contains(CAMPAIGN_ID);
        assertThat(first.highlightedStep().orElseThrow().questId()).isEqualTo("first_quest");
        assertThat(second.campaignId()).contains("side_story");
        assertThat(second.highlightedStep().orElseThrow().questId()).isEqualTo("second_quest");
        assertThat(fixture.campaignState.trackedReads).isEqualTo(2);
        assertThat(fixture.campaignState.statusReads).isEqualTo(2);
    }

    @Test
    void getGuidance_ShouldDiscardSnapshotWhenReadinessGenerationChangesDuringQuery() {
        // Arrange
        Fixture fixture = new Fixture();
        fixture.readiness.answers = List.of(
                new PlayerDataReadiness(1, PlayerDataReadinessState.READY),
                new PlayerDataReadiness(2, PlayerDataReadinessState.READY));
        fixture.campaigns.questIds = List.of("ready");
        Quest ready = quest("ready", "Ready quest", Availability.DEFAULT);
        fixture.quests.definitions.put(ready.getId(), ready);
        fixture.statuses.values.put("ready", QuestStatus.READY);

        // Act
        CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

        // Assert
        assertThat(guidance).isEqualTo(new CampaignGuidance(
                2, CampaignGuidanceState.LOADING, Optional.empty(), List.of()));
        assertThat(fixture.readiness.reads).isEqualTo(2);
    }

    @ParameterizedTest
    @EnumSource(value = PlayerDataReadinessState.class, names = {"FAILED", "UNAVAILABLE"})
    void getGuidance_ShouldDiscardSnapshotWhenReadinessIsLostDuringQuery(
            PlayerDataReadinessState state
    ) {
        // Arrange
        Fixture fixture = new Fixture();
        fixture.readiness.answers = List.of(
                new PlayerDataReadiness(1, PlayerDataReadinessState.READY),
                new PlayerDataReadiness(1, state));
        fixture.campaigns.questIds = List.of("ready");
        Quest ready = quest("ready", "Ready quest", Availability.DEFAULT);
        fixture.quests.definitions.put(ready.getId(), ready);
        fixture.statuses.values.put("ready", QuestStatus.READY);

        // Act
        CampaignGuidance guidance = fixture.query.getGuidance(PLAYER_ID);

        // Assert
        assertThat(guidance).isEqualTo(new CampaignGuidance(
                1, guidanceState(state), Optional.empty(), List.of()));
        assertThat(fixture.readiness.reads).isEqualTo(2);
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
            String questId, String questName, CampaignGuidanceAction action
    ) {
        return new CampaignGuidanceStep(
                questId, questName, action, Optional.empty(), List.of());
    }

    private static CampaignGuidanceStep contactStep(
            String questId,
            String questName,
            CampaignGuidanceAction action,
            String npcId,
            String displayName
    ) {
        return new CampaignGuidanceStep(
                questId, questName, action,
                Optional.of(new CampaignGuidanceContact(npcId, displayName)), List.of());
    }

    private static Quest quest(String id, String name, Availability availability) {
        Quest quest = new Quest();
        quest.setId(id);
        quest.setName(name);
        quest.setMethod(availability);
        quest.setQuestType(QuestType.EXPLORATION);
        return quest;
    }

    private static NpcDefinition npc(String id, String displayName) {
        NpcDefinition npc = new NpcDefinition();
        npc.setId(id);
        npc.setDisplayName(displayName);
        return npc;
    }

    private static final class Fixture {

        private final FakeReadiness readiness = new FakeReadiness();
        private final FakeCampaignState campaignState = new FakeCampaignState();
        private final FakeCampaignRepository campaigns = new FakeCampaignRepository();
        private final FakeQuestService quests = new FakeQuestService();
        private final FakeQuestStatusService statuses = new FakeQuestStatusService();
        private final FakeQuestProgressService progress = new FakeQuestProgressService();
        private final FakeNpcRepository npcs = new FakeNpcRepository();
        private final FakeNpcQuestOfferQuery npcOffers = new FakeNpcQuestOfferQuery();
        private final FakeDialogueQuestOfferQuery dialogueOffers =
                new FakeDialogueQuestOfferQuery();
        private final CampaignGuidanceQuery query = new CampaignGuidanceQueryService(
                readiness, campaignState, campaigns, quests, statuses, progress,
                npcs, npcOffers, dialogueOffers);

        private Fixture() {
            campaigns.definitions.put(CAMPAIGN_ID, campaign(CAMPAIGN_ID));
        }
    }

    private static Campaign campaign(String id) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        campaign.setName(id);
        return campaign;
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

        private Optional<String> trackedCampaign = Optional.of(CAMPAIGN_ID);
        private Optional<CampaignStatus> campaignStatus = Optional.of(CampaignStatus.IN_PROGRESS);
        private int trackedReads;
        private int statusReads;

        @Override
        public Optional<String> getTrackedCampaign(UUID playerId) {
            trackedReads++;
            return trackedCampaign;
        }

        @Override
        public Optional<CampaignStatus> getCampaignStatus(UUID playerId, String campaignId) {
            statusReads++;
            return campaignStatus;
        }
    }

    private static final class FakeCampaignRepository implements CampaignRepository {

        private final Map<String, Campaign> definitions = new LinkedHashMap<>();
        private List<String> questIds = List.of();
        private int reads;

        @Override
        public List<Campaign> findAll() {
            reads++;
            return List.copyOf(definitions.values());
        }

        @Override
        public Optional<Campaign> findById(String campaignId) {
            reads++;
            return Optional.ofNullable(definitions.get(campaignId));
        }

        @Override
        public List<String> getQuestKeys(String campaignId) {
            reads++;
            return questIds;
        }

        @Override
        public Optional<String> findCampaignIdForQuest(String questKey) {
            reads++;
            return Optional.empty();
        }

        @Override
        public Set<String> getStandaloneQuestNames() {
            reads++;
            return Set.of();
        }
    }

    private static final class FakeQuestService implements QuestService {

        private final Map<String, Quest> definitions = new LinkedHashMap<>();
        private final List<String> requestedIds = new ArrayList<>();
        private int reads;

        @Override
        public Map<String, Quest> getAllQuests() {
            throw new AssertionError("guidance must not load all quests");
        }

        @Override
        public Map<String, Quest> getPlayableQuests() {
            throw new AssertionError("guidance must not load playable quests");
        }

        @Override
        public Quest getQuest(String key) {
            reads++;
            requestedIds.add(key);
            return definitions.get(key);
        }

        @Override
        public Map<String, Quest> getDeprecatedQuests() {
            throw new AssertionError("guidance must not load deprecated quests");
        }

        @Override
        public Collection<Requirement> getRequirements(String key) {
            throw new AssertionError("guidance does not evaluate requirements directly");
        }

        @Override
        public List<Quest> getEligibleOffers(String npcId) {
            throw new AssertionError("guidance must use the read-only offer query");
        }

        @Override
        public List<Quest> getDeliveryQuests(String npcId) {
            throw new AssertionError("guidance must not query delivery quests");
        }
    }

    private static final class FakeQuestStatusService implements QuestStatusService {

        private final Map<String, QuestStatus> values = new HashMap<>();
        private int reads;

        @Override
        public boolean isActive(UUID player, String questKey) {
            throw new AssertionError("guidance should read one status snapshot");
        }

        @Override
        public Map<String, QuestStatus> getAllFor(UUID playerId) {
            reads++;
            return values;
        }

        @Override
        public QuestStatus getQuestStatus(UUID player, String quest) {
            throw new AssertionError("guidance should read one status snapshot");
        }

        @Override
        public Set<String> getQuestsWithStatus(UUID player, QuestStatus questStatus) {
            throw new AssertionError("guidance should read one status snapshot");
        }

        @Override
        public void updateStatus(UUID player, String questName, QuestStatus questStatus) {
            throw new AssertionError("guidance is read-only");
        }

        @Override
        public void addMissingQuests(UUID player, Collection<Quest> quests) {
            throw new AssertionError("guidance is read-only");
        }

        @Override
        public Collection<Quest> findMissingQuests(UUID player) {
            throw new AssertionError("guidance is read-only");
        }

        @Override
        public void empty() {
            throw new AssertionError("guidance is read-only");
        }
    }

    private static final class FakeQuestProgressService implements QuestProgressService {

        private final Map<String, Map<String, Integer>> values = new HashMap<>();
        private int reads;

        @Override
        public int currentProgress(UUID player, String questKey, String objectiveKey) {
            throw new AssertionError("guidance should copy one progress snapshot");
        }

        @Override
        public void addObjectiveProgress(
                UUID player, String questKey, String objectiveKey, int amount
        ) {
            throw new AssertionError("guidance is read-only");
        }

        @Override
        public void deleteProgress(UUID player, String questKey) {
            throw new AssertionError("guidance is read-only");
        }

        @Override
        public void createProgress(UUID player, String questKey) {
            throw new AssertionError("guidance is read-only");
        }

        @Override
        public Optional<QuestProgress> getTracker(UUID player, String questKey) {
            throw new AssertionError("guidance should copy objective progress");
        }

        @Override
        public Map<String, Integer> getProgress(UUID player, String questKey) {
            reads++;
            return values.getOrDefault(questKey, Map.of());
        }

        @Override
        public Map<String, QuestProgress> getQuestProgress(UUID player) {
            throw new AssertionError("guidance should only read active quest progress");
        }

        @Override
        public boolean isCompleted(UUID player, String questKey, String objectiveKey) {
            throw new AssertionError("guidance should not evaluate progress transitions");
        }

        @Override
        public void completeObjective(UUID player, String questKey, String objectiveKey) {
            throw new AssertionError("guidance is read-only");
        }

        @Override
        public void handleBlockBreak(UUID player,
                de.htwsaar.stl.adventara.gameplay.domain.model.BlockSource source) {
            throw new AssertionError("guidance is read-only");
        }

        @Override
        public void handleEntityKill(UUID player,
                de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey source,
                de.htwsaar.stl.adventara.quest.domain.model.WorldPosition deathPosition) {
            throw new AssertionError("guidance is read-only");
        }

        @Override
        public void handleStructureDiscovery(UUID player,
                de.htwsaar.stl.adventara.exploration.domain.model.StructureType structure) {
            throw new AssertionError("guidance is read-only");
        }
    }

    private static final class FakeNpcRepository implements NpcRepository {

        private List<NpcDefinition> definitions = List.of();
        private int reads;

        @Override
        public Optional<NpcDefinition> find(String npcId) {
            throw new AssertionError("guidance should use loaded NPC definitions");
        }

        @Override
        public List<NpcDefinition> findByChunk(String worldId, int chunkX, int chunkZ) {
            throw new AssertionError("guidance should not query a chunk index");
        }

        @Override
        public List<NpcDefinition> findAll() {
            reads++;
            return definitions;
        }

        @Override
        public boolean exists(String npcId) {
            throw new AssertionError("guidance should use loaded NPC definitions");
        }
    }

    private static final class FakeNpcQuestOfferQuery implements NpcQuestOfferQuery {

        private final Map<String, List<NpcQuestOffer>> byNpc = new HashMap<>();
        private final List<String> requestedNpcIds = new ArrayList<>();
        private int reads;

        @Override
        public List<NpcQuestOffer> findOffers(UUID playerId, String npcId) {
            reads++;
            requestedNpcIds.add(npcId);
            return byNpc.getOrDefault(npcId, List.of());
        }
    }

    private static final class FakeDialogueQuestOfferQuery implements DialogueQuestOfferQuery {

        private final Map<String, List<DialogueQuestOffer>> byNpc = new HashMap<>();
        private final List<String> requestedNpcIds = new ArrayList<>();
        private int reads;

        @Override
        public List<DialogueQuestOffer> findReachableOffers(UUID playerId, String npcId) {
            reads++;
            requestedNpcIds.add(npcId);
            return byNpc.getOrDefault(npcId, List.of());
        }
    }
}
