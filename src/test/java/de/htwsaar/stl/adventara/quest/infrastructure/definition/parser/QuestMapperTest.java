package de.htwsaar.stl.adventara.quest.infrastructure.definition.parser;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.gameplay.domain.model.BlockTagKey;
import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import de.htwsaar.stl.adventara.quest.domain.model.BuiltInReward;
import de.htwsaar.stl.adventara.quest.domain.model.ItemReward;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockTagObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.RequirementConfig;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class QuestMapperTest {

    private static final String QUEST_KEY = "supply_run";
    private static final String PROGRESS_KEY = "gather_wood";
    private static final String DELIVERY_KEY = "deliver_wood";
    private static final String NPC_KEY = "watchman";
    private static final String ITEM_KEY = "oak_log";
    private static final int REQUIRED_AMOUNT = 8;

    @Test
    void map_ShouldCreateTypedRuntimeObjectsWithoutChangingYamlMeaning() {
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
                DELIVERY_KEY, NPC_KEY, ITEM_KEY, REQUIRED_AMOUNT, NPC_KEY);

        QuestConfig config = new YamlQuestParserImpl().parse(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));

        assertThat(config.getObjectives()).allMatch(ObjectiveConfig.class::isInstance);
        assertThat(config.getRequirements()).allMatch(RequirementConfig.class::isInstance);

        Quest quest = new QuestMapper(new ObjectiveFactory(), new RequirementFactory()).map(config);

        assertThat(quest.objectives()).containsExactly(
                new BlockTagObjective(PROGRESS_KEY, "Gather logs", new BlockTagKey("minecraft:logs"), REQUIRED_AMOUNT),
                new DeliveryObjective(DELIVERY_KEY, "Deliver logs", NPC_KEY, ITEM_KEY, REQUIRED_AMOUNT));
        assertThat(quest.requirements()).containsExactly(
                new CompletedQuestRequirement("earlier_quest"),
                new SkillLevelRequirement(de.htwsaar.stl.adventara.skills.domain.model.SkillType.WOODCUTTING, 2),
                new TalkToNpcRequirement(NPC_KEY));
        assertThat(quest.rewards()).containsExactly(
                new BuiltInReward(RewardType.MONEY, 10),
                new BuiltInReward(RewardType.SKILL_XP_MINING, 20),
                new ItemReward("excalibur", 1));
    }
}
