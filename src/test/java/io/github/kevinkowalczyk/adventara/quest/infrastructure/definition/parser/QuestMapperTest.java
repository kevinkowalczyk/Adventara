package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.TestAreas;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QuestMapperTest {

    private static final String QUEST_KEY = "supply_run";
    private static final ObjectiveKey PROGRESS_KEY = ObjectiveKey.of("gather_wood");
    private static final ObjectiveKey DELIVERY_KEY = ObjectiveKey.of("deliver_wood");
    private static final String NPC_ID = "watchman";
    private static final String ITEM_KEY = "oak_log";
    private static final int REQUIRED_AMOUNT = 8;

    @Test
    void mapCreatesTypedRuntimeObjectsWithoutChangingYamlMeaning() {
        // Arrange
        String yaml = """
                id: %s
                name: Supply Run
                description: Help the watch.
                start:
                  type: NPC
                  npc: %s
                requires:
                  skills:
                    WOODCUTTING: 2
                  quests: [earlier_quest]
                objectives:
                  %s:
                    title: Gather logs
                    type: BLOCK_BREAK
                    tag: logs
                    amount: %d
                  %s:
                    title: Deliver logs
                    type: DELIVERY
                    npc: %s
                    item: minecraft:%s
                    amount: %d
                rewards:
                  skill-xp:
                    MINING: 20
                  money: 10
                  items:
                    " Excalibur ": 1
                """.formatted(QUEST_KEY, NPC_ID, PROGRESS_KEY.value(), REQUIRED_AMOUNT,
                DELIVERY_KEY.value(), NPC_ID, ITEM_KEY, REQUIRED_AMOUNT);

        // Act
        Quest quest = map(yaml);

        // Assert
        assertThat(quest.id()).isEqualTo(QuestId.of(QUEST_KEY));
        assertThat(quest.questType()).isEqualTo(QuestType.FARMING);
        assertThat(quest.deprecated()).isFalse();
        assertThat(quest.objectives()).containsExactly(
                new BlockTagObjective(PROGRESS_KEY, "Gather logs", new BlockTagKey("minecraft:logs"), REQUIRED_AMOUNT),
                new DeliveryObjective(DELIVERY_KEY, "Deliver logs", NpcId.of(NPC_ID), ITEM_KEY, REQUIRED_AMOUNT));
        assertThat(quest.objectives())
                .extracting(Objective::getKey)
                .containsExactly(ObjectiveKey.of("gather_wood"), ObjectiveKey.of("deliver_wood"));
        assertThat(quest.requirements()).containsExactly(
                new CompletedQuestRequirement(QuestId.of("earlier_quest")),
                new TalkToNpcRequirement(NpcId.of(NPC_ID)),
                new SkillLevelRequirement(SkillType.WOODCUTTING, 2));
        assertThat(quest.rewards()).containsExactly(
                new ItemReward("excalibur", 1),
                new BuiltInReward(RewardType.MONEY, 10),
                new BuiltInReward(RewardType.SKILL_XP_MINING, 20));
    }

    @Test
    void defaultsAnOmittedOrEmptyNamespaceAndAmount() {
        // Arrange
        String yaml = minimal("""
                objectives:
                  stone:
                    title: Mine stone
                    type: BLOCK_BREAK
                    target: stone
                    amount:
                requires:
                start:
                """);

        // Act
        Quest quest = map(yaml);

        // Assert
        assertThat(quest.objectives()).containsExactly(
                new BlockObjective(ObjectiveKey.of("stone"), "Mine stone", BlockKey.minecraft("stone"), 1));
        assertThat(quest.requirements()).isEmpty();
        assertThat(quest.method()).isEqualTo(Availability.DEFAULT);
    }

    @Nested
    class Start {

        @ParameterizedTest
        @CsvSource({"JOURNAL, DEFAULT", "DIALOGUE, DIALOGUE"})
        void decidesTheAvailability(String type, Availability expected) {
            // Arrange
            String yaml = minimal("""
                    start:
                      type: %s
                    objectives:
                      stone: {title: Mine stone, type: BLOCK_BREAK, target: stone}
                    """.formatted(type));

            // Act
            Quest quest = map(yaml);

            // Assert
            assertThat(quest.method()).isEqualTo(expected);
            assertThat(quest.requirements()).isEmpty();
        }

        @Test
        void atAnNpcRequiresTalkingToIt() {
            // Arrange
            String yaml = minimal("""
                    start: {type: NPC, npc: miner}
                    objectives:
                      stone: {title: Mine stone, type: BLOCK_BREAK, target: stone}
                    """);

            // Act
            Quest quest = map(yaml);

            // Assert
            assertThat(quest.method()).isEqualTo(Availability.DEFAULT);
            assertThat(quest.requirements()).containsExactly(new TalkToNpcRequirement(NpcId.of("miner")));
        }
    }

    @Nested
    class Category {

        @Test
        void isDerivedFromTheObjectives() {
            // Arrange
            String yaml = minimal("""
                    objectives:
                      zombies: {title: Fight, type: ENTITY_KILL, target: zombie}
                    """);

            // Act
            Quest quest = map(yaml);

            // Assert
            assertThat(quest.questType()).isEqualTo(QuestType.FIGHTING);
        }

        @Test
        void canBeSetInTheFile() {
            // Arrange
            String yaml = minimal("""
                    category: EXPLORATION
                    objectives:
                      zombies: {title: Fight, type: ENTITY_KILL, target: zombie}
                    """);

            // Act
            Quest quest = map(yaml);

            // Assert
            assertThat(quest.questType()).isEqualTo(QuestType.EXPLORATION);
        }
    }

    private static String minimal(String body) {
        return "id: short\nname: Short\ndescription: Short.\nrewards:\n  money: 1\n" + body;
    }

    private static Quest map(String yaml) {
        var config = new YamlQuestParserImpl().parse(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
        return new QuestMapper(new ObjectiveFactory(TestAreas.catalog())).map(config);
    }
}
