package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveAreaRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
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
    private final ObjectiveFactory objectiveFactory = new ObjectiveFactory();
    private final ObjectiveAreaRule areaRule = new ObjectiveAreaRule();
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
                var objective = (EntityKillObjective) objectiveFactory.create(config.getObjectives().getFirst());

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
        void readsCenterAndRadiusAndAllowsSameTargetWithIndependentAreas() {
            // Arrange
            QuestConfig config = parse("""
                    id: village_watch
                    name: Village Watch
                    objectives:
                      - key: village
                        title: Defend the village
                        type: ENTITY_KILL
                        target: minecraft:zombie
                        amount: 20
                        area:
                          world: world
                          center:
                            x: 10
                            z: -10
                          radius: 20
                      - key: outside
                        title: Defeat goblins anywhere
                        type: ENTITY_KILL
                        target: minecraft:zombie
                    """);

            // Act
            var errors = validate(areaRule, config);
            var targetErrors = validate(uniqueTargetRule, config);
            var objective = (EntityKillObjective) objectiveFactory.create(config.getObjectives().getFirst());

            // Assert
            assertThat(errors).isEmpty();
            assertThat(targetErrors).isEmpty();
            assertThat(objective.area()).contains(new QuestArea("world", 10, -10, 20));
            assertThat(objective.area().orElseThrow().contains(new WorldPosition("world", 30, -10)))
                    .isTrue();
        }
    }

    @Nested
    class Validate {

        @ParameterizedTest
        @CsvSource({
                "'{}', area.world",
                "'world: world', area.center",
                "'world: world, center: {x: 0}, radius: 10', area.center.z",
                "'world: world, center: {x: .nan, z: 0}, radius: 10', area.center.x",
                "'world: world, center: {x: 0, z: .inf}, radius: 10', area.center.z",
                "'world: world, center: {x: 0, z: 0}', area.radius",
                "'world: world, center: {x: 0, z: 0}, radius: 0', area.radius",
                "'world: world, center: {x: 0, z: 0}, radius: -10', area.radius",
                "'world: world, center: {x: 0, z: 0}, radius: .nan', area.radius",
                "'world: world, center: {x: 0, z: 0}, radius: .inf', area.radius"
        })
        void reportsIncompleteAndNonFiniteAreaData(String area, String field) {
            // Arrange
            QuestConfig config = parse("""
                    name: Village Watch
                    objectives:
                      - key: village
                        type: ENTITY_KILL
                        target: minecraft:zombie
                        area: {%s}
                    """.formatted(area.equals("{}") ? "" : area));

            // Act
            var errors = validate(areaRule, config);

            // Assert
            assertThat(errors).anyMatch(message -> message.contains(field));
        }

        @ParameterizedTest
        @CsvSource({"BLOCK_BREAK, minecraft:oak_log", "DISCOVER_STRUCTURE, VILLAGE", "DELIVERY, minecraft:zombie"})
        void rejectsAreasForNonKillObjectives(String type, String target) {
            // Arrange
            QuestConfig config = parse("""
                    name: Invalid objective
                    objectives:
                      - key: invalid
                        type: %s
                        target: %s
                        area:
                          world: world
                          center:
                            x: 0
                            z: 0
                          radius: 10
                    """.formatted(type, target));

            // Act
            var errors = validate(areaRule, config);

            // Assert
            assertThat(errors).containsExactly("'objectives[1].area' is only supported for ENTITY_KILL");
        }

        @Test
        void ignoresMissingObjectivesAndObjectivesWithoutAreas() {
            // Arrange
            QuestConfig missingObjectives = new QuestConfig();
            missingObjectives.setObjectives(null);
            QuestConfig unscoped = parse("objectives:\n  - type: ENTITY_KILL\n    target: minecraft:zombie");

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
        rule.validate(new QuestValidationContext(config, List.of(config), Set.of(), Set.of(), Set.of()), problems);
        return problems.lines();
    }
}
