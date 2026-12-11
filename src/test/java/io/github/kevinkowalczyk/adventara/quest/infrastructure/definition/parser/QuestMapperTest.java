package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequirementConfig;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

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
                questType: FARMING
                objectives:
                  - key: %s
                    title: Gather logs
                    type: BLOCK_BREAK
                    tag: minecraft:logs
                    amount: %d
                  - key: %s
                    title: Deliver logs
                    type: DELIVERY
                    npc: %s
                    item: %s
                    amount: %d
                rewards:
                  - name: MONEY
                    amount: 10
                  - name: skill_xp_mining
                    amount: 20
                  - name: " Excalibur "
                    amount: 1
                requirements:
                  - type: QUEST
                    quest: earlier_quest
                  - type: SKILL
                    skill: WOODCUTTING
                    level: 2
                  - type: TALK_TO_NPC
                    npc: %s
                """.formatted(QUEST_KEY, PROGRESS_KEY, REQUIRED_AMOUNT,
                DELIVERY_KEY, NpcId.of(NPC_ID), ITEM_KEY, REQUIRED_AMOUNT, NPC_ID);

        // Act
        QuestConfig config = new YamlQuestParserImpl().parse(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));

        // Assert
        assertThat(config.getObjectives()).allMatch(ObjectiveConfig.class::isInstance);
        assertThat(config.getRequirements()).allMatch(RequirementConfig.class::isInstance);

        // Act
        Quest quest = new QuestMapper(new ObjectiveFactory(), new RequirementFactory()).map(config);

        // Assert
        assertThat(quest.objectives()).containsExactly(
                new BlockTagObjective(PROGRESS_KEY, "Gather logs", new BlockTagKey("minecraft:logs"), REQUIRED_AMOUNT),
                new DeliveryObjective(DELIVERY_KEY, "Deliver logs", NpcId.of(NPC_ID), ITEM_KEY, REQUIRED_AMOUNT));
        assertThat(quest.objectives())
                .extracting(Objective::getKey)
                .containsExactly(ObjectiveKey.of("gather_wood"), ObjectiveKey.of("deliver_wood"));
        assertThat(quest.requirements()).containsExactly(
                new CompletedQuestRequirement(QuestId.of("earlier_quest")),
                new SkillLevelRequirement(SkillType.WOODCUTTING, 2),
                new TalkToNpcRequirement(NpcId.of(NPC_ID)));
        assertThat(quest.rewards()).containsExactly(
                new BuiltInReward(RewardType.MONEY, 10),
                new BuiltInReward(RewardType.SKILL_XP_MINING, 20),
                new ItemReward("excalibur", 1));
    }
}
