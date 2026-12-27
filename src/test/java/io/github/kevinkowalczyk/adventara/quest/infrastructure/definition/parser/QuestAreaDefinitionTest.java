package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.AreaReferenceRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.testsupport.TestAreas;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QuestAreaDefinitionTest {
    private final YamlQuestParserImpl parser = new YamlQuestParserImpl();
    private final ObjectiveFactory objectiveFactory = new ObjectiveFactory(TestAreas.catalog());
    private final AreaReferenceRule areaRule = new AreaReferenceRule();
    private final ObjectivesUniqueTargetRule uniqueTargetRule = new ObjectivesUniqueTargetRule();

    @Nested
    class MapArea {

        @Test
        void readsTheStandaloneRadiusTestQuest() throws Exception {
            // Arrange
            try (var input = getClass().getResourceAsStream("/quests/area_test.yml")) {
                QuestConfig config = parser.parse(input);

                // Act
                var errors = validate(areaRule, config);
                var objective = (EntityKillObjective) objectiveFactory.create(
                        "zombies_in_area", config.getObjectives().get("zombies_in_area"));

                // Assert
                assertThat(errors).isEmpty();
                assertThat(objective.area()).contains(
                        new QuestArea(
                                "world",
                                120,
                                -340,
                                20,
                                Optional.of("Oakwood Village")
                        )
                );
                assertThat(objective.amount()).isEqualTo(3);
            }
        }

        @Test
        void readsAnUnnamedAreaAndAllowsSameTargetWithIndependentAreas() {
            // Arrange
            QuestConfig config = parse("""
                    id: village_watch
                    name: Village Watch
                    objectives:
                      village:
                        title: Defend the village
                        type: ENTITY_KILL
                        target: minecraft:zombie
                        amount: 20
                        area: village_gate
                      outside:
                        title: Defeat goblins anywhere
                        type: ENTITY_KILL
                        target: minecraft:zombie
                    """);

            // Act
            var errors = validate(areaRule, config);
            var targetErrors = validate(uniqueTargetRule, config);
            var objective = (EntityKillObjective) objectiveFactory.create(
                    "village", config.getObjectives().get("village"));

            // Assert
            assertThat(errors).isEmpty();
            assertThat(targetErrors).isEmpty();
            assertThat(objective.area()).contains(new QuestArea("world", 0, 0, 10));
            assertThat(objective.area().orElseThrow().contains(new WorldPosition("world", 10, 0)))
                    .isTrue();
        }
    }

    @Nested
    class Validate {

        @Test
        void reportsAnUnknownArea() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      village:
                        type: ENTITY_KILL
                        target: zombie
                        area: nowhere
                    """);

            // Act
            var errors = validate(areaRule, config);

            // Assert
            assertThat(errors).containsExactly("'objectives.village.area' does not exist: nowhere");
        }

        @Test
        void reportsABlankArea() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      village: {type: ENTITY_KILL, target: zombie, area: ''}
                    """);

            // Act
            var errors = validate(areaRule, config);

            // Assert
            assertThat(errors).containsExactly("'objectives.village.area' must not be blank");
        }

        @ParameterizedTest
        @CsvSource({"BLOCK_BREAK, minecraft:oak_log", "DISCOVER_STRUCTURE, VILLAGE", "DELIVERY, minecraft:zombie"})
        void rejectsAreasForNonKillObjectives(String type, String target) {
            // Arrange
            QuestConfig config = parse("""
                    name: Invalid objective
                    objectives:
                      invalid:
                        type: %s
                        target: %s
                        area: village_gate
                    """.formatted(type, target));

            // Act
            var errors = validate(areaRule, config);

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives.invalid.area' is only supported for ENTITY_KILL and VISIT_LOCATION");
        }

        @Test
        void ignoresMissingObjectivesAndObjectivesWithoutAreas() {
            // Arrange
            QuestConfig missingObjectives = new QuestConfig();
            QuestConfig unscoped = parse("objectives:\n  any: {type: ENTITY_KILL, target: minecraft:zombie}");

            // Act
            var missingErrors = validate(areaRule, missingObjectives);
            var unscopedErrors = validate(areaRule, unscoped);

            // Assert
            assertThat(missingErrors).isEmpty();
            assertThat(unscopedErrors).isEmpty();
        }
    }

    private QuestConfig parse(String yaml) {
        return parser.parse(new ByteArrayInputStream(
                yaml.getBytes(StandardCharsets.UTF_8)));
    }

    private static List<String> validate(QuestValidationRule rule, QuestConfig config) {
        ConfigProblems problems = new ConfigProblems();
        rule.validate(new QuestValidationContext(
                config, List.of(config), Set.of(), Set.of(), Set.of(), TestAreas.catalog().ids()), problems);
        return problems.lines();
    }
}
