package de.htwsaar.stl.adventara.quest.bukkit.menu.card;

import static de.htwsaar.stl.adventara.quest.bukkit.menu.card.QuestCardModelTest.ALARM;
import static de.htwsaar.stl.adventara.quest.bukkit.menu.card.QuestCardModelTest.NAMES;
import static de.htwsaar.stl.adventara.quest.bukkit.menu.card.QuestCardModelTest.defend;
import static de.htwsaar.stl.adventara.quest.bukkit.menu.card.QuestCardModelTest.view;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import de.htwsaar.stl.adventara.bukkit.gui.guidance.SidebarPresence;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockKey;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockTagKey;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.quest.bukkit.menu.card.QuestDetail.ObjectiveEntry;
import de.htwsaar.stl.adventara.quest.bukkit.menu.card.QuestDetail.RequirementEntry;
import de.htwsaar.stl.adventara.quest.bukkit.menu.card.QuestDetail.RewardEntry;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestView;
import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.Reward;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockTagObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.EntityKillObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.QuestArea;
import de.htwsaar.stl.adventara.quest.domain.model.objective.StructureObjective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.RequirementContext;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class QuestDetailModelTest {

    @Test
    void of_ShouldDescribeStoryCampaignAndObjectiveProgress() {
        QuestDetail detail = QuestDetailModel.of(view(defend(), QuestStatus.ACTIVE, Map.of("zombies", 3)),
                Optional.of(ALARM), SidebarPresence.HIDDEN, NAMES, Optional.empty());

        assertThat(detail.name()).isEqualTo("Defend Ashwood");
        assertThat(detail.statusLabel()).isEqualTo("In progress");
        assertThat(detail.story().plainLines()).containsExactly("Raiders gather north of the", "village.");
        assertThat(detail.campaign()).contains(ALARM);
        assertThat(detail.objectives()).extracting(ObjectiveEntry::current, ObjectiveEntry::required)
                .containsExactly(tuple(3, 8), tuple(0, 4));
        assertThat(detail.primaryAction()).contains(QuestCardAction.TRACK);
    }

    @ParameterizedTest
    @CsvSource({
            "UNLOCKED, HIDDEN, ACCEPT",
            "READY, HIDDEN, CLAIM",
            "ACTIVE, HIDDEN, TRACK",
            "ACTIVE, PINNED, UNTRACK"
    })
    void primaryAction_ShouldMatchTheStatus(QuestStatus status, SidebarPresence sidebar, QuestCardAction expected) {
        assertThat(QuestDetailModel.primaryAction(status, sidebar, false)).contains(expected);
    }

    @Test
    void primaryAction_ShouldOfferNoTrackingToggleForStoryQuests() {
        assertThat(QuestDetailModel.primaryAction(QuestStatus.ACTIVE, SidebarPresence.STORY, false)).isEmpty();
        assertThat(QuestDetailModel.primaryAction(QuestStatus.READY, SidebarPresence.STORY, false))
                .contains(QuestCardAction.CLAIM);
    }

    @Test
    void primaryAction_ShouldOnlyAcceptLockedQuestsAtTheUnlockingNpc() {
        assertThat(QuestDetailModel.primaryAction(QuestStatus.LOCKED, SidebarPresence.HIDDEN, false)).isEmpty();
        assertThat(QuestDetailModel.primaryAction(QuestStatus.LOCKED, SidebarPresence.HIDDEN, true)).contains(QuestCardAction.ACCEPT);
        assertThat(QuestDetailModel.primaryAction(QuestStatus.COMPLETED, SidebarPresence.HIDDEN, true)).isEmpty();
    }

    @Test
    void of_ShouldAcceptALockedQuestAtTheNpcWhoseTalkRequirementIsTheLastOneMissing() {
        Quest quest = defend().toBuilder().requirements(List.of(new TalkToNpcRequirement("farmer"))).build();
        QuestView atNpc = new QuestView(quest, QuestStatus.LOCKED, Map.of(),
                new RequirementContext(Set.of(), List.of(), Optional.of("farmer")), Map.of("farmer", "Farmer Elin"));

        QuestDetail detail = QuestDetailModel.of(atNpc, Optional.empty(), SidebarPresence.HIDDEN, NAMES, Optional.of("farmer"));

        assertThat(detail.primaryAction()).contains(QuestCardAction.ACCEPT);
        assertThat(detail.requirements()).containsExactly(new RequirementEntry("Talk to Farmer Elin", true));
    }

    @ParameterizedTest
    @EnumSource(value = QuestStatus.class, names = "LOCKED",
            mode = EnumSource.Mode.EXCLUDE)
    void of_ShouldShowRequirementsAsMetOnceTheQuestWasUnlocked(QuestStatus status) {
        Quest quest = defend().toBuilder().requirements(List.of(new TalkToNpcRequirement("farmer"))).build();
        QuestView inJournal = new QuestView(quest, status, Map.of(),
                new RequirementContext(Set.of(), List.of(), Optional.empty()), Map.of("farmer", "Farmer Elin"));

        QuestDetail detail = QuestDetailModel.of(inJournal, Optional.empty(), SidebarPresence.HIDDEN, NAMES, Optional.empty());

        assertThat(detail.requirements()).containsExactly(new RequirementEntry("Talk to Farmer Elin", true));
    }

    @Test
    void of_ShouldListRequirementsWithNamesAndWhetherTheyAreMet() {
        Quest quest = defend().toBuilder().requirements(List.of(
                new CompletedQuestRequirement("timber"), new CompletedQuestRequirement("stones"))).build();
        QuestView view = new QuestView(quest, QuestStatus.LOCKED, Map.of(),
                new RequirementContext(Set.of("timber"), List.of(), Optional.empty()), Map.of());

        QuestDetail detail = QuestDetailModel.of(view, Optional.empty(), SidebarPresence.HIDDEN, NAMES, Optional.empty());

        assertThat(detail.requirements()).containsExactly(
                new RequirementEntry("Complete Name of timber", true),
                new RequirementEntry("Complete Name of stones", false));
        assertThat(detail.primaryAction()).isEmpty();
    }

    @Test
    void objective_ShouldPickIconAndExplainEachObjectiveType() {
        QuestView view = view(defend(), QuestStatus.ACTIVE, Map.of());

        assertThat(QuestDetailModel.objective(view, new BlockObjective("b", "Harvest", new BlockKey("minecraft:wheat"), 10)))
                .extracting(ObjectiveEntry::iconKey, ObjectiveEntry::details)
                .containsExactly("minecraft:wheat", List.of("Target: Wheat"));
        assertThat(QuestDetailModel.objective(view, new BlockTagObjective("t", "Chop", new BlockTagKey("minecraft:logs"), 20)))
                .extracting(ObjectiveEntry::iconKey, ObjectiveEntry::details)
                .containsExactly("minecraft:oak_log", List.of("Target: any Logs"));
        assertThat(QuestDetailModel.objective(view, new BlockTagObjective("c", "Mine", new BlockTagKey("minecraft:coal_ores"), 12)))
                .extracting(ObjectiveEntry::iconKey).isEqualTo("minecraft:coal_ore");
        assertThat(QuestDetailModel.objective(view, new StructureObjective("s", "Find", StructureType.values()[0], 1)))
                .extracting(ObjectiveEntry::iconKey).isEqualTo("minecraft:filled_map");
        assertThat(QuestDetailModel.objective(view, new DeliveryObjective("d", "Bring logs", "farmer", "oak_log", 12)))
                .extracting(ObjectiveEntry::iconKey, ObjectiveEntry::details)
                .containsExactly("minecraft:chest", List.of("Deliver: 12 Oak Log", "To: Farmer Elin"));
    }

    @Test
    void objective_ShouldShowSpawnEggAndAreaOfKillObjectives() {
        QuestView view = view(defend(), QuestStatus.ACTIVE, Map.of());
        EntityKillObjective named = new EntityKillObjective("k", "Hunt", new EnemyKey("minecraft:spider"), 4,
                Optional.of(new QuestArea("world", 10, -20, 30, Optional.of("North Treeline"))));
        EntityKillObjective unnamed = new EntityKillObjective("k", "Hunt", new EnemyKey("minecraft:spider"), 4,
                Optional.of(new QuestArea("world", 10.5, -20, 30)));

        assertThat(QuestDetailModel.objective(view, named))
                .extracting(ObjectiveEntry::iconKey, ObjectiveEntry::fallbackIconKey, ObjectiveEntry::details)
                .containsExactly("minecraft:spider_spawn_egg", "minecraft:iron_sword",
                        List.of("Target: Spider", "Location: North Treeline"));
        assertThat(QuestDetailModel.objective(view, unnamed).details())
                .containsExactly("Target: Spider", "Near X 10.5, Z -20 (30 blocks)", "World: world");
    }

    @Test
    void reward_ShouldShowRewardsAsRealItems() {
        assertThat(QuestDetailModel.reward(new Reward(RewardType.IRON_INGOT, 8)))
                .isEqualTo(new RewardEntry("minecraft:iron_ingot", 8, "8 Iron Ingot", false));
        assertThat(QuestDetailModel.reward(new Reward(RewardType.MONEY, 24)))
                .isEqualTo(new RewardEntry("minecraft:gold_nugget", 24, "24 Coins", false));
        assertThat(QuestDetailModel.reward(new Reward(RewardType.SKILL_XP_COMBAT, 90)))
                .isEqualTo(new RewardEntry("minecraft:experience_bottle", 90, "90 Combat XP", false));
        assertThat(QuestDetailModel.reward(new Reward(RewardType.EXCALIBUR, 1)))
                .isEqualTo(new RewardEntry("minecraft:diamond_sword", 1, "Excalibur", true));
        assertThat(QuestDetailModel.reward(new Reward(RewardType.STEAK, 3)).iconKey())
                .isEqualTo("minecraft:cooked_beef");
    }

    @Test
    void reward_ShouldMapEveryRewardType() {
        for (RewardType type : RewardType.values()) {
            assertThat(QuestDetailModel.reward(new Reward(type, 2)).iconKey()).startsWith("minecraft:");
        }
    }
}
