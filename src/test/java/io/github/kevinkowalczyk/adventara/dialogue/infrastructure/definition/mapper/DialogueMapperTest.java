package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.QuestCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.SkillCondition;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.parser.DialogueParserYamlImpl;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class DialogueMapperTest {

    private static final QuestId PATROL = QuestId.of("patrol");
    private static final QuestId TRAINING = QuestId.of("training");

    private final DialogueMapper mapper = new DialogueMapper(InMemoryQuestDefinitions.catalogOf(List.of(
            Quest.builder().id(PATROL).name("Patrol").description("Walk the wall.")
                    .method(Availability.DIALOGUE).questType(QuestType.FIGHTING)
                    .objectives(List.of()).rewards(List.of())
                    .requirements(List.of(new CompletedQuestRequirement(TRAINING),
                            new TalkToNpcRequirement(NpcId.of("captain")),
                            new SkillLevelRequirement(SkillType.COMBAT, 3)))
                    .build())));

    @Nested
    class QuestRequirements {

        @Test
        void becomeConditionsOfTheChoiceThatAcceptsTheQuestBehindItsOwn() {
            // Act
            var conditions = choices().getFirst().conditions();

            // Assert
            assertThat(conditions).containsExactly(
                    new QuestCondition(PATROL, QuestStatus.LOCKED),
                    new QuestCondition(TRAINING, QuestStatus.COMPLETED),
                    new SkillCondition(SkillType.COMBAT, 3));
        }

        @Test
        void doNotAffectOtherChoices() {
            // Act
            var conditions = choices().getLast().conditions();

            // Assert
            assertThat(conditions).isEmpty();
        }
    }

    private List<DialogueChoice> choices() {
        String yaml = """
                id: captain_patrol
                start: greeting
                nodes:
                  greeting:
                    text: Will you walk the wall?
                    choices:
                      - text: I will.
                        action: ACCEPT_QUEST
                        quest: patrol
                        condition:
                          quests:
                            - {id: patrol, status: LOCKED}
                      - text: Not today.
                        action: CLOSE
                """;
        var config = new DialogueParserYamlImpl().parse(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
        return mapper.apply(config).nodes().get("greeting").choices();
    }
}
