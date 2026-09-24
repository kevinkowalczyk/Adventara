package de.htwsaar.stl.questplugin.quests.parser;

import de.htwsaar.stl.questplugin.quest.definition.config.QuestConfig;
import de.htwsaar.stl.questplugin.quest.definition.config.ObjectiveConfig;
import de.htwsaar.stl.questplugin.quest.definition.config.RequirementConfig;
import de.htwsaar.stl.questplugin.quest.definition.parser.QuestMapper;
import de.htwsaar.stl.questplugin.quest.definition.parser.ObjectiveFactory;
import de.htwsaar.stl.questplugin.quest.definition.parser.RequirementFactory;
import de.htwsaar.stl.questplugin.quest.definition.parser.YamlQuestParserImpl;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.enums.RewardType;
import de.htwsaar.stl.questplugin.quest.model.*;
import de.htwsaar.stl.questplugin.quest.model.objective.DeliveryObjective;
import de.htwsaar.stl.questplugin.quest.model.objective.ProgressObjective;
import de.htwsaar.stl.questplugin.quest.model.requirement.CompletedQuestRequirement;
import de.htwsaar.stl.questplugin.quest.model.requirement.SkillLevelRequirement;
import de.htwsaar.stl.questplugin.quest.model.requirement.TalkToNpcRequirement;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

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
                    target: WOOD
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

        assertThat(quest.getObjectives()).containsExactly(
                new ProgressObjective(PROGRESS_KEY, "Gather logs", QuestTargetType.WOOD, REQUIRED_AMOUNT),
                new DeliveryObjective(DELIVERY_KEY, "Deliver logs", NPC_KEY, ITEM_KEY, REQUIRED_AMOUNT));
        assertThat(quest.getRequirements()).containsExactly(
                new CompletedQuestRequirement("earlier_quest"),
                new SkillLevelRequirement(de.htwsaar.stl.questplugin.skills.domain.model.SkillType.WOODCUTTING, 2),
                new TalkToNpcRequirement(NPC_KEY));
        assertThat(quest.getRewards())
                .singleElement()
                .satisfies(reward -> {
                    assertThat(reward.getName()).isEqualTo(RewardType.MONEY);
                    assertThat(reward.getAmount()).isEqualTo(10);
                });
    }
}
