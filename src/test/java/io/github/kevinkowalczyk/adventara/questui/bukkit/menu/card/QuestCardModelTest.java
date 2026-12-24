package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.StatusStyle;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignSummary;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestView;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class QuestCardModelTest {

    static final CampaignSummary ALARM = new CampaignSummary(
            CampaignId.of("alarm"), "The Ashwood Alarm", 1, List.of(QuestId.of("timber"), QuestId.of("defend")));
    static final Function<QuestId, String> NAMES = id -> "Name of " + id;

    @Nested
    class JournalCard {

        @Test
        void showsCampaignTypeProgressAndObjectives() {
            // Arrange
            QuestView view = view(defend(), QuestStatus.ACTIVE, Map.of(ObjectiveKey.of("zombies"), 8, ObjectiveKey.of("skeletons"), 1));

            // Act
            QuestCard card = QuestCardModel.journalCard(view, Optional.of(ALARM), SidebarPresence.HIDDEN, NAMES);

            // Assert
            assertThat(card.title()).isEqualTo("➜ Defend Ashwood");
            assertThat(card.style()).isEqualTo(StatusStyle.ACTIVE);
            assertThat(card.glint()).isFalse();
            assertThat(card.lore().plainLines()).containsExactly(
                    "The Ashwood Alarm · Combat",
                    "In progress",
                    "",
                    "▰▰▰▰▰▰▰▱▱▱ 9 / 12",
                    "✔ Repel zombies  8/8",
                    "➜ Defeat skeletons  1/4",
                    "",
                    "▸ Left-click · Open details",
                    "▸ Right-click · Track");
            assertThat(card.lore().plainLines()).allSatisfy(line ->
                    assertThat(line.length()).isLessThanOrEqualTo(LoreBuilder.WIDTH));
        }

        @Test
        void offersClaimAndGlintForReadyQuests() {
            // Arrange
            QuestView view = view(defend(), QuestStatus.READY, Map.of());

            // Act
            QuestCard card = QuestCardModel.journalCard(view, Optional.empty(), SidebarPresence.HIDDEN, NAMES);

            // Assert
            assertThat(card.glint()).isTrue();
            assertThat(card.actions()).containsExactly(QuestCardAction.OPEN_DETAILS, QuestCardAction.CLAIM);
            assertThat(card.lore().plainLines())
                    .startsWith("Side quest · Combat", "Ready to claim")
                    .contains("▰▰▰▰▰▰▰▰▰▰ 12 / 12", "✔ Repel zombies  8/8")
                    .endsWith("▸ Left-click · Open details", "▸ Shift + Left-click · Claim rewards");
        }

        @Test
        void offersAcceptForAvailableQuestsWithoutTracking() {
            // Arrange
            QuestView view = view(defend(), QuestStatus.UNLOCKED, Map.of());

            // Act
            QuestCard card = QuestCardModel.journalCard(view, Optional.empty(), SidebarPresence.HIDDEN, NAMES);

            // Assert
            assertThat(card.actions()).containsExactly(QuestCardAction.OPEN_DETAILS, QuestCardAction.ACCEPT);
            assertThat(card.lore().plainLines()).doesNotContain("▰▰▰▰▰▰▰▰▰▰ 12 / 12");
        }

        @Test
        void marksTrackedQuestsAndOffersUntrack() {
            // Arrange
            QuestView view = view(defend(), QuestStatus.ACTIVE, Map.of());

            // Act
            QuestCard card = QuestCardModel.journalCard(view, Optional.empty(), SidebarPresence.PINNED, NAMES);

            // Assert
            assertThat(card.glint()).isTrue();
            assertThat(card.lore().plainLines()).contains(QuestMenuTexts.TRACKED, "▸ Right-click · Untrack");
            assertThat(card.actions()).containsExactly(QuestCardAction.OPEN_DETAILS, QuestCardAction.UNTRACK);
        }

        @Test
        void showsStoryTrackedQuestsAsTrackedWithoutAToggle() {
            // Arrange
            QuestView view = view(defend(), QuestStatus.ACTIVE, Map.of());

            // Act
            QuestCard card = QuestCardModel.journalCard(view, Optional.of(ALARM), SidebarPresence.STORY, NAMES);

            // Assert
            assertThat(card.glint()).isTrue();
            assertThat(card.lore().plainLines()).contains(QuestMenuTexts.SHOWN_BY_STORY)
                    .doesNotContain("▸ Right-click · Track", "▸ Right-click · Untrack");
            assertThat(card.actions()).containsExactly(QuestCardAction.OPEN_DETAILS);
        }

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = {"LOCKED", "COMPLETED"})
        void onlyOpensDetailsForLockedAndCompletedQuests(QuestStatus status) {
            // Arrange
            QuestView view = view(defend(), status, Map.of());

            // Act
            QuestCard card = QuestCardModel.journalCard(view, Optional.empty(), SidebarPresence.HIDDEN, NAMES);

            // Assert
            assertThat(card.actions()).containsExactly(QuestCardAction.OPEN_DETAILS);
        }

        @Test
        void namesUnmetRequirementsOfLockedQuests() {
            // Arrange
            Quest quest = defend().toBuilder()
                    .requirements(List.of(new CompletedQuestRequirement(QuestId.of("timber")), new TalkToNpcRequirement(NpcId.of("farmer"))))
                    .build();

            // Act
            QuestCard card = QuestCardModel.journalCard(
                    view(quest, QuestStatus.LOCKED, Map.of()), Optional.empty(), SidebarPresence.HIDDEN, NAMES);

            // Assert
            assertThat(card.lore().plainLines()).contains("✖ Complete Name of timber", "✖ Talk to Farmer Elin");
        }

        @Test
        void listsAtMostFourObjectivesAndSummarizesTheRest() {
            // Arrange
            List<Objective> objectives = IntStream.range(0, 6)
                    .<Objective>mapToObj(index -> new EntityKillObjective(
                            ObjectiveKey.of("o" + index), "Objective " + index, new EnemyKey("minecraft:zombie"), 1))
                    .toList();
            Quest quest = defend().toBuilder().objectives(objectives).build();

            // Act
            QuestCard card = QuestCardModel.journalCard(view(quest, QuestStatus.UNLOCKED, Map.of()),
                    Optional.empty(), SidebarPresence.HIDDEN, NAMES);

            // Assert
            assertThat(card.lore().plainLines())
                    .contains("➜ Objective 3  0/1", "+2 more")
                    .doesNotContain("➜ Objective 4  0/1");
        }

        @Test
        void shortensLongObjectiveTitlesToTheLineWidth() {
            // Arrange
            Quest quest = defend().toBuilder().objectives(List.of(new EntityKillObjective(
                    ObjectiveKey.of("long"), "Defeat every single raider of the Ember Banner", new EnemyKey("minecraft:pillager"), 10)))
                    .build();

            // Act
            QuestCard card = QuestCardModel.journalCard(view(quest, QuestStatus.ACTIVE, Map.of(ObjectiveKey.of("long"), 3)),
                    Optional.empty(), SidebarPresence.HIDDEN, NAMES);

            // Assert
            assertThat(card.lore().plainLines()).contains("➜ Defeat every single rai…  3/10");
        }
    }

    @Nested
    class NpcCard {

        @Test
        void acceptsLockedQuestsTheNpcCanUnlockInOneClick() {
            // Arrange
            Quest quest = defend().toBuilder().requirements(List.of(new TalkToNpcRequirement(NpcId.of("farmer")))).build();
            QuestView atNpc = new QuestView(quest, QuestStatus.LOCKED, Map.of(),
                    new RequirementContext(Set.of(), List.of(), Optional.of(NpcId.of("farmer"))), Map.of(NpcId.of("farmer"), "Farmer Elin"));

            // Act
            QuestCard card = QuestCardModel.npcCard(atNpc, Optional.empty(), SidebarPresence.HIDDEN, NAMES, NpcId.of("farmer"), Map.of());

            // Assert
            assertThat(card.actions()).containsExactly(QuestCardAction.OPEN_DETAILS, QuestCardAction.ACCEPT);
            assertThat(card.lore().plainLines()).doesNotContain("✖ Talk to Farmer Elin");
        }

        @Test
        void doesNotAcceptLockedQuestsWithOtherUnmetRequirements() {
            // Arrange
            Quest quest = defend().toBuilder().requirements(List.of(
                    new TalkToNpcRequirement(NpcId.of("farmer")), new CompletedQuestRequirement(QuestId.of("timber")))).build();
            QuestView atNpc = new QuestView(quest, QuestStatus.LOCKED, Map.of(),
                    new RequirementContext(Set.of(), List.of(), Optional.of(NpcId.of("farmer"))), Map.of());

            // Act
            QuestCard card = QuestCardModel.npcCard(atNpc, Optional.empty(), SidebarPresence.HIDDEN, NAMES, NpcId.of("farmer"), Map.of());

            // Assert
            assertThat(card.actions()).containsExactly(QuestCardAction.OPEN_DETAILS);
            assertThat(card.lore().plainLines()).contains("✖ Complete Name of timber");
        }

        @Test
        void showsCarriedItemsAndOffersDeliveryOnlyWhenSomethingCanBeDelivered() {
            // Arrange
            Quest quest = Quest.builder().id(QuestId.of("firewood")).name("Firewood for Elin").questType(QuestType.FARMING)
                    .objectives(List.of(new DeliveryObjective(ObjectiveKey.of("logs"), "Bring oak logs", NpcId.of("farmer"), "oak_log", 12)))
                    .build();
            QuestView view = view(quest, QuestStatus.ACTIVE, Map.of(ObjectiveKey.of("logs"), 4));

            // Act
            QuestCard carrying = QuestCardModel.npcCard(view, Optional.empty(), SidebarPresence.HIDDEN, NAMES, NpcId.of("farmer"), Map.of(ObjectiveKey.of("logs"), 20));
            QuestCard empty = QuestCardModel.npcCard(view, Optional.empty(), SidebarPresence.HIDDEN, NAMES, NpcId.of("farmer"), Map.of());

            // Assert
            assertThat(carrying.lore().plainLines()).contains("You carry 8 / 8 Oak Log", "▸ Shift + Left-click · Deliver");
            assertThat(carrying.actions()).contains(QuestCardAction.DELIVER);
            assertThat(empty.lore().plainLines()).contains("You carry 0 / 8 Oak Log");
            assertThat(empty.actions()).doesNotContain(QuestCardAction.DELIVER);
        }

        @Test
        void doesNotOfferDeliveriesMeantForAnotherNpc() {
            // Arrange
            Quest quest = Quest.builder().id(QuestId.of("stones")).name("Stones for the Wall")
                    .objectives(List.of(new DeliveryObjective(ObjectiveKey.of("stone"), "Cobblestone", NpcId.of("captain"), "cobblestone", 32)))
                    .build();

            // Act
            QuestCard card = QuestCardModel.npcCard(view(quest, QuestStatus.ACTIVE, Map.of()),
                    Optional.empty(), SidebarPresence.HIDDEN, NAMES, NpcId.of("farmer"), Map.of(ObjectiveKey.of("stone"), 64));

            // Assert
            assertThat(card.actions()).doesNotContain(QuestCardAction.DELIVER);
            assertThat(card.lore().plainLines()).noneMatch(line -> line.startsWith("You carry"));
        }
    }

    static Quest defend() {
        return Quest.builder()
                .id(QuestId.of("defend"))
                .name("Defend Ashwood")
                .description("Raiders gather north of the village.")
                .questType(QuestType.FIGHTING)
                .objectives(List.of(
                        new EntityKillObjective(ObjectiveKey.of("zombies"), "Repel zombies", new EnemyKey("minecraft:zombie"), 8),
                        new EntityKillObjective(ObjectiveKey.of("skeletons"), "Defeat skeletons", new EnemyKey("minecraft:skeleton"), 4)))
                .build();
    }

    static QuestView view(Quest quest, QuestStatus status, Map<ObjectiveKey, Integer> progress) {
        return new QuestView(quest, status, progress,
                new RequirementContext(Set.of(), List.of(), Optional.empty()),
                Map.of(NpcId.of("farmer"), "Farmer Elin"));
    }
}
