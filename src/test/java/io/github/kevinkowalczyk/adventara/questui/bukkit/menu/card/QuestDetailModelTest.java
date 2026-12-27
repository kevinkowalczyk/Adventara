package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import static io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardModelTest.ALARM;
import static io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardModelTest.NAMES;
import static io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardModelTest.defend;
import static io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardModelTest.view;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetail.ObjectiveEntry;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetail.RequirementEntry;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetail.RewardEntry;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestView;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EncounterObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItemEnchantment;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class QuestDetailModelTest {

    private static final Map<String, RewardItem> REWARD_ITEMS = Map.of(
            "iron_ingot", RewardItem.plain("iron_ingot", new ItemKey("minecraft:iron_ingot")),
            "excalibur", new RewardItem("excalibur", new ItemKey("minecraft:netherite_sword"),
                    Optional.of("Excalibur"), List.of(new RewardItemEnchantment("minecraft:sharpness", 5))),
            "steak", new RewardItem("steak", new ItemKey("minecraft:cooked_beef"), Optional.of("Steak"), List.of()));

    private static final Function<String, Optional<RewardItem>> REWARD_ITEM_LOOKUP =
            id -> Optional.ofNullable(REWARD_ITEMS.get(id));

    private static RewardEntry reward(Reward reward) {
        return QuestDetailModel.reward(reward, REWARD_ITEM_LOOKUP);
    }

    @Nested
    class Of {

        @Test
        void describesStoryCampaignAndObjectiveProgress() {
            // Arrange
            QuestView view = view(defend(), QuestStatus.ACTIVE, Map.of(ObjectiveKey.of("zombies"), 3));

            // Act
            QuestDetail detail = QuestDetailModel.of(view,
                    Optional.of(ALARM), SidebarPresence.HIDDEN, NAMES, Optional.empty(), REWARD_ITEM_LOOKUP);

            // Assert
            assertThat(detail.name()).isEqualTo("Defend Ashwood");
            assertThat(detail.statusLabel()).isEqualTo("In progress");
            assertThat(detail.story().plainLines()).containsExactly("Raiders gather north of the", "village.");
            assertThat(detail.campaign()).contains(ALARM);
            assertThat(detail.objectives()).extracting(ObjectiveEntry::current, ObjectiveEntry::required)
                    .containsExactly(tuple(3, 8), tuple(0, 4));
            assertThat(detail.primaryAction()).contains(QuestCardAction.TRACK);
        }

        @Test
        void acceptsALockedQuestAtTheNpcWhoseTalkRequirementIsTheLastOneMissing() {
            // Arrange
            Quest quest = defend().toBuilder().requirements(List.of(new TalkToNpcRequirement(NpcId.of("farmer")))).build();
            QuestView atNpc = new QuestView(quest, QuestStatus.LOCKED, Map.of(),
                    new RequirementContext(Set.of(), List.of(), Optional.of(NpcId.of("farmer"))), Map.of(NpcId.of("farmer"), "Farmer Elin"));

            // Act
            QuestDetail detail = QuestDetailModel.of(atNpc, Optional.empty(), SidebarPresence.HIDDEN, NAMES, Optional.of(NpcId.of("farmer")), REWARD_ITEM_LOOKUP);

            // Assert
            assertThat(detail.primaryAction()).contains(QuestCardAction.ACCEPT);
            assertThat(detail.requirements()).containsExactly(new RequirementEntry("Talk to Farmer Elin", true));
        }

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = "LOCKED",
                mode = EnumSource.Mode.EXCLUDE)
        void showsRequirementsAsMetOnceTheQuestWasUnlocked(QuestStatus status) {
            // Arrange
            Quest quest = defend().toBuilder().requirements(List.of(new TalkToNpcRequirement(NpcId.of("farmer")))).build();
            QuestView inJournal = new QuestView(quest, status, Map.of(),
                    new RequirementContext(Set.of(), List.of(), Optional.empty()), Map.of(NpcId.of("farmer"), "Farmer Elin"));

            // Act
            QuestDetail detail = QuestDetailModel.of(inJournal, Optional.empty(), SidebarPresence.HIDDEN, NAMES, Optional.empty(), REWARD_ITEM_LOOKUP);

            // Assert
            assertThat(detail.requirements()).containsExactly(new RequirementEntry("Talk to Farmer Elin", true));
        }

        @Test
        void listsRequirementsWithNamesAndWhetherTheyAreMet() {
            // Arrange
            Quest quest = defend().toBuilder().requirements(List.of(
                    new CompletedQuestRequirement(QuestId.of("timber")), new CompletedQuestRequirement(QuestId.of("stones")))).build();
            QuestView view = new QuestView(quest, QuestStatus.LOCKED, Map.of(),
                    new RequirementContext(Set.of(QuestId.of("timber")), List.of(), Optional.empty()), Map.of());

            // Act
            QuestDetail detail = QuestDetailModel.of(view, Optional.empty(), SidebarPresence.HIDDEN, NAMES, Optional.empty(), REWARD_ITEM_LOOKUP);

            // Assert
            assertThat(detail.requirements()).containsExactly(
                    new RequirementEntry("Complete Name of timber", true),
                    new RequirementEntry("Complete Name of stones", false));
            assertThat(detail.primaryAction()).isEmpty();
        }
    }

    @Nested
    class PrimaryAction {

        @ParameterizedTest
        @CsvSource({
                "UNLOCKED, HIDDEN, ACCEPT",
                "READY, HIDDEN, CLAIM",
                "ACTIVE, HIDDEN, TRACK",
                "ACTIVE, PINNED, UNTRACK"
        })
        void matchesTheStatus(QuestStatus status, SidebarPresence sidebar, QuestCardAction expected) {
            // Act
            Optional<QuestCardAction> action = QuestDetailModel.primaryAction(status, sidebar, false);

            // Assert
            assertThat(action).contains(expected);
        }

        @Test
        void offersNoTrackingToggleForStoryQuests() {
            // Act
            Optional<QuestCardAction> active = QuestDetailModel.primaryAction(QuestStatus.ACTIVE, SidebarPresence.STORY, false);
            Optional<QuestCardAction> ready = QuestDetailModel.primaryAction(QuestStatus.READY, SidebarPresence.STORY, false);

            // Assert
            assertThat(active).isEmpty();
            assertThat(ready).contains(QuestCardAction.CLAIM);
        }

        @Test
        void onlyAcceptsLockedQuestsAtTheUnlockingNpc() {
            // Act
            Optional<QuestCardAction> awayFromNpc = QuestDetailModel.primaryAction(QuestStatus.LOCKED, SidebarPresence.HIDDEN, false);
            Optional<QuestCardAction> atNpc = QuestDetailModel.primaryAction(QuestStatus.LOCKED, SidebarPresence.HIDDEN, true);
            Optional<QuestCardAction> completedAtNpc = QuestDetailModel.primaryAction(QuestStatus.COMPLETED, SidebarPresence.HIDDEN, true);

            // Assert
            assertThat(awayFromNpc).isEmpty();
            assertThat(atNpc).contains(QuestCardAction.ACCEPT);
            assertThat(completedAtNpc).isEmpty();
        }
    }

    @Nested
    class Objective {

        @Test
        void picksIconAndExplainsEachObjectiveType() {
            // Arrange
            QuestView view = view(defend(), QuestStatus.ACTIVE, Map.of());

            // Act
            var block = QuestDetailModel.objective(view, new BlockObjective(ObjectiveKey.of("b"), "Harvest", new BlockKey("minecraft:wheat"), 10));
            var blockTag = QuestDetailModel.objective(view, new BlockTagObjective(ObjectiveKey.of("t"), "Chop", new BlockTagKey("minecraft:logs"), 20));
            var coalOre = QuestDetailModel.objective(view, new BlockTagObjective(ObjectiveKey.of("c"), "Mine", new BlockTagKey("minecraft:coal_ores"), 12));
            var structure = QuestDetailModel.objective(view, new StructureObjective(ObjectiveKey.of("s"), "Find", StructureType.values()[0], 1));
            var visit = QuestDetailModel.objective(view, new VisitLocationObjective(ObjectiveKey.of("v"), "Scout tower",
                    new QuestArea("world", 12, 34, 15, Optional.of("Old Watchtower"))));
            var talk = QuestDetailModel.objective(view,
                    new TalkToNpcObjective(ObjectiveKey.of("n"), "Warn Elin", NpcId.of("farmer")));
            var delivery = QuestDetailModel.objective(view, new DeliveryObjective(ObjectiveKey.of("d"), "Bring logs", NpcId.of("farmer"), "oak_log", 12));
            var encounter = QuestDetailModel.objective(view,
                    new EncounterObjective(ObjectiveKey.of("e"), "Win the battle", EncounterId.of("morwens_end")));
            var craft = QuestDetailModel.objective(view, new CraftItemObjective(
                    ObjectiveKey.of("r"), "Forge tools", new ItemKey("minecraft:iron_pickaxe"), 3));

            // Assert
            assertThat(block)
                    .extracting(ObjectiveEntry::iconKey, ObjectiveEntry::details)
                    .containsExactly("minecraft:wheat", List.of("Target: Wheat"));
            assertThat(blockTag)
                    .extracting(ObjectiveEntry::iconKey, ObjectiveEntry::details)
                    .containsExactly("minecraft:oak_log", List.of("Target: any Logs"));
            assertThat(coalOre)
                    .extracting(ObjectiveEntry::iconKey).isEqualTo("minecraft:coal_ore");
            assertThat(structure)
                    .extracting(ObjectiveEntry::iconKey).isEqualTo("minecraft:filled_map");
            assertThat(visit)
                    .extracting(ObjectiveEntry::iconKey, ObjectiveEntry::details)
                    .containsExactly("minecraft:compass", List.of("Location: Old Watchtower"));
            assertThat(talk)
                    .extracting(ObjectiveEntry::iconKey, ObjectiveEntry::details)
                    .containsExactly("minecraft:writable_book", List.of("Talk to: Farmer Elin"));
            assertThat(delivery)
                    .extracting(ObjectiveEntry::iconKey, ObjectiveEntry::details)
                    .containsExactly("minecraft:chest", List.of("Deliver: 12 Oak Log", "To: Farmer Elin"));
            assertThat(encounter)
                    .extracting(ObjectiveEntry::iconKey, ObjectiveEntry::fallbackIconKey, ObjectiveEntry::details)
                    .containsExactly("minecraft:iron_sword", "minecraft:iron_sword",
                            List.of("Encounter: Morwens End"));
            assertThat(craft)
                    .extracting(ObjectiveEntry::iconKey, ObjectiveEntry::fallbackIconKey, ObjectiveEntry::details)
                    .containsExactly("minecraft:iron_pickaxe", "minecraft:crafting_table",
                            List.of("Craft: 3 Iron Pickaxe"));
        }

        @Test
        void showsSpawnEggAndAreaOfKillObjectives() {
            // Arrange
            QuestView view = view(defend(), QuestStatus.ACTIVE, Map.of());
            EntityKillObjective named = new EntityKillObjective(ObjectiveKey.of("k"), "Hunt", new EnemyKey("minecraft:spider"), 4,
                    Optional.of(new QuestArea("world", 10, -20, 30, Optional.of("North Treeline"))));
            EntityKillObjective unnamed = new EntityKillObjective(ObjectiveKey.of("k"), "Hunt", new EnemyKey("minecraft:spider"), 4,
                    Optional.of(new QuestArea("world", 10.5, -20, 30)));

            // Act
            var namedEntry = QuestDetailModel.objective(view, named);
            var unnamedDetails = QuestDetailModel.objective(view, unnamed).details();

            // Assert
            assertThat(namedEntry)
                    .extracting(ObjectiveEntry::iconKey, ObjectiveEntry::fallbackIconKey, ObjectiveEntry::details)
                    .containsExactly("minecraft:spider_spawn_egg", "minecraft:iron_sword",
                            List.of("Target: Spider", "Location: North Treeline"));
            assertThat(unnamedDetails)
                    .containsExactly("Target: Spider", "Near X 10.5, Z -20 (30 blocks)", "World: world");
        }
    }

    @Nested
    class Rewards {

        @Test
        void showsRewardsAsRealItems() {
            // Act
            RewardEntry ingot = reward(new ItemReward("iron_ingot", 8));
            RewardEntry coins = reward(new BuiltInReward(RewardType.MONEY, 24));
            RewardEntry combatXp = reward(new BuiltInReward(RewardType.SKILL_XP_COMBAT, 90));
            RewardEntry excalibur = reward(new ItemReward("excalibur", 1));
            RewardEntry steak = reward(new ItemReward("steak", 3));

            // Assert
            assertThat(ingot)
                    .isEqualTo(new RewardEntry("minecraft:iron_ingot", 8, "8 Iron Ingot", false));
            assertThat(coins)
                    .isEqualTo(new RewardEntry("minecraft:gold_nugget", 24, "24 Coins", false));
            assertThat(combatXp)
                    .isEqualTo(new RewardEntry("minecraft:experience_bottle", 90, "90 Combat XP", false));
            assertThat(excalibur)
                    .isEqualTo(new RewardEntry("minecraft:netherite_sword", 1, "Excalibur", true));
            assertThat(steak)
                    .isEqualTo(new RewardEntry("minecraft:cooked_beef", 3, "3 Steak", false));
        }

        @Test
        void mapsEveryBuiltInAndShowsUnknownItemsByTheirId() {
            // Act
            List<String> iconKeys = new java.util.ArrayList<>();
            for (RewardType type : RewardType.values()) {
                iconKeys.add(reward(new BuiltInReward(type, 2)).iconKey());
            }
            RewardEntry unknown = reward(new ItemReward("removed", 2));

            // Assert
            assertThat(iconKeys).allSatisfy(iconKey -> assertThat(iconKey).startsWith("minecraft:"));
            assertThat(unknown)
                    .isEqualTo(new RewardEntry("minecraft:paper", 2, "2 removed", false));
        }
    }
}
