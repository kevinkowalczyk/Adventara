package io.github.kevinkowalczyk.adventara.content;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.service.CampaignRequirementEvaluator;
import io.github.kevinkowalczyk.adventara.dialogue.application.service.DialogueQuestMenuQueryService;
import io.github.kevinkowalczyk.adventara.dialogue.application.service.DialogueQuestOfferQueryService;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.dialogue.domain.selection.DialogueReachability;
import io.github.kevinkowalczyk.adventara.dialogue.domain.selection.DialogueSelector;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Walks the real story order through selected dialogue priorities and visible choices. */
class StoryDialogueFlowTest {
    private final BundledContent content = new BundledContent();
    private final DialogueSelector selector = new DialogueSelector();
    private final DialogueReachability reachability = new DialogueReachability();
    private final UUID player = UUID.randomUUID();

    @Nested
    class Acceptance {

        @Test
        void givesSelectedAcceptanceToFreshAndAlreadyUnlockedPlayers() {
            Set<QuestId> completed = new HashSet<>();
            for (var campaign : storyOrder()) {
                for (QuestId id : campaign.getQuests()) {
                    if (content.quests.get(id).method() == Availability.DIALOGUE) {
                        for (QuestStatus status : List.of(QuestStatus.LOCKED, QuestStatus.UNLOCKED)) {
                            // Arrange
                            ConditionContext context = context(completed, id.value(), status, EncounterStatus.INCOMPLETE);
                            var offers = new DialogueQuestOfferQueryService(content.npcDialogues(), ignored -> context);

                            // Assert
                            assertThat(content.npcs).as("selected acceptance for %s in %s", id, status)
                                    .anySatisfy(npc -> assertThat(offers.findReachableOffers(player, npc.id()))
                                            .anyMatch(offer -> offer.questId().equals(id)));
                        }
                    }
                    completed.add(id);
                }
            }
        }
    }

    @Nested
    class NpcMenus {

        @Test
        void keepsNpcMenusReachableIncludingAfterTheFinale() {
            // Arrange
            Set<QuestId> completed = new HashSet<>();
            var menus = new DialogueQuestMenuQueryService(content.npcDialogues());
            for (var campaign : storyOrder()) {
                for (QuestId id : campaign.getQuests()) {
                    for (QuestStatus status : QuestStatus.values()) {
                        ConditionContext context = context(completed, id.value(), status, EncounterStatus.INCOMPLETE);

                        // Assert
                        assertThat(content.npcs).allSatisfy(npc ->
                                assertThat(menus.isReachable(context, npc.id()))
                                        .as("NPC menu at %s/%s: %s", id, status, npc.id()).isTrue());
                    }
                    completed.add(id);
                }
            }
            ConditionContext finale = context(completed, "", QuestStatus.COMPLETED, EncounterStatus.COMPLETED);

            // Assert
            assertThat(content.npcs).allSatisfy(npc -> assertThat(menus.isReachable(finale, npc.id())).isTrue());
        }
    }

    @Nested
    class Battles {

        @Test
        void startsAndRetriesBattlesOnlyWhileTheirMatchingQuestIsActive() {
            // Arrange
            Map<String, String> encounters = new HashMap<>();
            content.dialogueConfigs.forEach(dialogue -> dialogue.getNodes().values().forEach(node ->
                    node.getChoices().stream().filter(choice -> "START_ENCOUNTER".equals(choice.getAction()))
                            .forEach(choice -> {
                                assertThat(choice.getCondition()).isNotNull();
                                assertThat(choice.getCondition().getQuests()).hasSize(1);
                                var quest = choice.getCondition().getQuests().getFirst();
                                assertThat(quest.getStatus()).isEqualTo("ACTIVE");
                                assertThat(content.quests).containsKey(QuestId.of(quest.getId()));
                                String old = encounters.putIfAbsent(quest.getId(), choice.getEncounter());
                                if (old != null) { assertThat(old).isEqualTo(choice.getEncounter()); }
                            })));

            // Assert
            assertThat(encounters.values()).containsExactlyInAnyOrderElementsOf(
                    content.encounters.stream().map(encounter -> encounter.getId()).toList());
            Set<QuestId> completed = new HashSet<>();
            for (var campaign : storyOrder()) {
                for (QuestId id : campaign.getQuests()) {
                    if (encounters.containsKey(id.value())) {
                        for (EncounterStatus encounterStatus : List.of(EncounterStatus.INCOMPLETE,
                                EncounterStatus.FAILED, EncounterStatus.COMPLETED)) {
                            for (QuestStatus questStatus : List.of(QuestStatus.LOCKED, QuestStatus.UNLOCKED,
                                    QuestStatus.ACTIVE, QuestStatus.READY, QuestStatus.COMPLETED)) {
                                // Act
                                var context = context(completed, id.value(), questStatus, encounterStatus);
                                var starts = content.npcs.stream().flatMap(npc -> choices(npc.id(), context).stream())
                                        .filter(choice -> choice.action() == DialogueAction.START_ENCOUNTER)
                                        .map(DialogueChoice::encounter).toList();

                                // Assert
                                if (questStatus == QuestStatus.ACTIVE) {
                                    assertThat(starts).as("battle %s after %s", id, encounterStatus)
                                            .containsExactly(EncounterId.of(encounters.get(id.value())));
                                } else {
                                    assertThat(starts).as("no premature/reward-ready start for %s/%s", id, questStatus).isEmpty();
                                }
                            }
                        }
                    }
                    completed.add(id);
                }
            }
        }
    }

    @Nested
    class Narrative {

        @Test
        void describeTheStoryWithoutGuiInstructions() {
            // Arrange
            String uiInstructions = "(?i).*(accept.{0,25}journal|click|hotbar|gui|menu|sidebar).*";

            // Assert
            assertThat(content.quests.values()).allSatisfy(quest ->
                    assertThat(quest.description()).doesNotMatch(uiInstructions));
            assertThat(content.campaigns).allSatisfy(campaign ->
                    assertThat(campaign.getDescription()).doesNotMatch(uiInstructions));
            assertThat(content.dialogues.values()).allSatisfy(dialogue ->
                    assertThat(dialogue.nodes().values()).allSatisfy(node ->
                            assertThat(node.text()).doesNotMatch(uiInstructions)));
        }
    }

    private List<Campaign> storyOrder() {
        var remaining = new java.util.ArrayList<>(content.campaigns);
        var ordered = new java.util.ArrayList<Campaign>();
        Map<CampaignId, CampaignStatus> states = new HashMap<>();
        while (!remaining.isEmpty()) {
            Campaign next = remaining.stream().filter(campaign ->
                    CampaignRequirementEvaluator.areMet(campaign, states)).findFirst().orElseThrow();
            ordered.add(next);
            states.put(next.getId(), CampaignStatus.COMPLETED);
            remaining.remove(next);
        }
        return ordered;
    }

    private List<DialogueChoice> choices(NpcId npcId, ConditionContext context) {
        return selector.select(context, content.npcDialogues().findByNpcId(npcId))
                .map(dialogue -> reachability.terminalChoices(dialogue, context)).orElse(List.of());
    }

    private ConditionContext context(Set<QuestId> completed, String current, QuestStatus status,
            EncounterStatus encounterStatus) {
        Map<QuestId, QuestStatus> statuses = new HashMap<>();
        content.quests.keySet().forEach(id -> statuses.put(id,
                completed.contains(id) ? QuestStatus.COMPLETED : QuestStatus.LOCKED));
        if (!current.isEmpty()) { statuses.put(QuestId.of(current), status); }
        Map<EncounterId, EncounterStatus> encounters = new HashMap<>();
        content.encounters.forEach(encounter -> encounters.put(EncounterId.of(encounter.getId()), encounterStatus));
        var skills = Arrays.stream(SkillType.values()).map(skill -> new SkillSnapshot(100, 0, skill)).toList();
        return new ConditionContext(statuses, skills, encounters);
    }
}
