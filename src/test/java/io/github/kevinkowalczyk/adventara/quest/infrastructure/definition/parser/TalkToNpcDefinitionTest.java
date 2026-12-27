package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.AreaReferenceRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.DeliveryNpcRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.testsupport.TestAreas;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class TalkToNpcDefinitionTest {

    private static final Set<String> KNOWN_NPCS = Set.of("miner", "farmer");

    private final YamlQuestParserImpl parser = new YamlQuestParserImpl();
    private final ObjectiveFactory objectiveFactory = new ObjectiveFactory(TestAreas.catalog());
    private final List<QuestValidationRule> rules = List.of(
            new ObjectivesRule(),
            new DeliveryNpcRule(),
            new AreaReferenceRule());

    @Nested
    class Parsing {

        @Test
        void parsesTalkToNpcWithDefaultAmountAndExplorationCategory() {
            // Arrange
            QuestConfig config = parse("""
                    id: warn_the_watch
                    name: Warn the Watch
                    objectives:
                      warn_bram:
                        title: Warn Bram
                        type: TALK_TO_NPC
                        npc: miner
                    """);

            // Act
            List<String> errors = validate(config);
            TalkToNpcObjective objective = (TalkToNpcObjective) objectiveFactory.create(
                    "warn_bram", config.getObjectives().get("warn_bram"));

            // Assert
            assertThat(errors).isEmpty();
            assertThat(config.objectiveCategories()).containsExactly(QuestType.EXPLORATION);
            assertThat(objective.getAmount()).isEqualTo(1);
            assertThat(objective.npcId()).isEqualTo(NpcId.of("miner"));
        }
    }

    @Nested
    class Validation {

        @Test
        void identifiesUnknownNpcIdsInTheQuestDefinition() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      warn_bram:
                        title: Warn Bram
                        type: TALK_TO_NPC
                        npc: ghost_npc
                    """);

            // Act
            List<String> errors = validate(config);

            // Assert
            assertThat(errors).containsExactly("'objectives.warn_bram.npc' does not exist: ghost_npc");
        }

        @Test
        void rejectsMissingNpcAmountAboveOneAndDisallowedFields() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      missing_npc:
                        title: Warn someone
                        type: TALK_TO_NPC
                      bad_amount:
                        title: Warn twice
                        type: TALK_TO_NPC
                        npc: miner
                        amount: 2
                      extra_fields:
                        title: Extra fields
                        type: TALK_TO_NPC
                        npc: miner
                        target: minecraft:zombie
                        tag: minecraft:logs
                        item: oak_log
                        area: village_gate
                    """);

            // Act
            List<String> errors = validate(config);

            // Assert
            assertThat(errors).containsExactlyInAnyOrder(
                    "'objectives.missing_npc.npc' must not be blank",
                    "'objectives.bad_amount.amount' must be 1 for TALK_TO_NPC",
                    "'objectives.extra_fields.target' must not be set for TALK_TO_NPC",
                    "'objectives.extra_fields.tag' must not be set for TALK_TO_NPC",
                    "'objectives.extra_fields.item' must not be set for TALK_TO_NPC",
                    "'objectives.extra_fields.area' is only supported for ENTITY_KILL and VISIT_LOCATION");
        }
    }

    private QuestConfig parse(String yaml) {
        return parser.parse(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }

    private List<String> validate(QuestConfig config) {
        ConfigProblems problems = new ConfigProblems();
        QuestValidationContext context = new QuestValidationContext(
                config, List.of(config), Set.of(), KNOWN_NPCS, Set.of(), TestAreas.catalog().ids());
        rules.forEach(rule -> rule.validate(context, problems));
        return problems.lines();
    }
}
