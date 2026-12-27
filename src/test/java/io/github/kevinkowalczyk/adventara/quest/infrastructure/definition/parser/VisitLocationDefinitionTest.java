package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.AreaReferenceRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaCatalog;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaFileConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaValidator;
import io.github.kevinkowalczyk.adventara.testsupport.TestAreas;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VisitLocationDefinitionTest {

    @TempDir
    Path tempDir;

    private AreaCatalog areas;
    private YamlQuestParserImpl parser;
    private ObjectiveFactory objectiveFactory;
    private List<QuestValidationRule> rules;

    @BeforeEach
    void setUp() throws Exception {
        Path areasFile = tempDir.resolve("areas.yml");
        Files.writeString(areasFile, """
                areas:
                  old_watchtower:
                    name: Old Watchtower
                    world: world
                    center:
                      x: 120
                      z: -340
                    radius: 20
                """);
        areas = TestAreas.catalog(areasFile);
        parser = new YamlQuestParserImpl();
        objectiveFactory = new ObjectiveFactory(areas);
        rules = List.of(
                new ObjectivesRule(),
                new AreaReferenceRule(),
                new ObjectivesUniqueTargetRule());
    }

    @Nested
    class Parsing {

        @Test
        void parsesVisitLocationWithDefaultAmountAndExplorationCategory() {
            // Arrange
            QuestConfig config = parse("""
                    id: scout_watchtower
                    name: Scout the Watchtower
                    objectives:
                      reach_the_watchtower:
                        title: Scout the Old Watchtower
                        type: VISIT_LOCATION
                        area: old_watchtower
                    """);

            // Act
            List<String> errors = validate(config);
            VisitLocationObjective objective = (VisitLocationObjective) objectiveFactory.create(
                    "reach_the_watchtower", config.getObjectives().get("reach_the_watchtower"));

            // Assert
            assertThat(errors).isEmpty();
            assertThat(config.objectiveCategories()).containsExactly(QuestType.EXPLORATION);
            assertThat(objective.getAmount()).isEqualTo(1);
            assertThat(objective.area()).isEqualTo(new QuestArea(
                    "world", 120, -340, 20, Optional.of("Old Watchtower")));
        }
    }

    @Nested
    class Validation {

        @Test
        void reportsMissingAreaAndRejectsExtraFieldsOrAmountAboveOne() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      missing_area:
                        title: Reach somewhere
                        type: VISIT_LOCATION
                      bad_amount:
                        title: Visit twice
                        type: VISIT_LOCATION
                        area: old_watchtower
                        amount: 2
                      extra_fields:
                        title: Mixed fields
                        type: VISIT_LOCATION
                        area: old_watchtower
                        target: minecraft:zombie
                        tag: minecraft:logs
                        npc: miner
                        item: oak_log
                    """);

            // Act
            List<String> errors = validate(config);

            // Assert
            assertThat(errors).containsExactlyInAnyOrder(
                    "'objectives.missing_area.area' must not be blank",
                    "'objectives.bad_amount.amount' must be 1 for VISIT_LOCATION",
                    "'objectives.extra_fields.target' must not be set for VISIT_LOCATION",
                    "'objectives.extra_fields.tag' must not be set for VISIT_LOCATION",
                    "'objectives.extra_fields.npc' must not be set for VISIT_LOCATION",
                    "'objectives.extra_fields.item' must not be set for VISIT_LOCATION",
                    "'objectives.bad_amount.area' is used by more than one objective: old_watchtower",
                    "'objectives.extra_fields.area' is used by more than one objective: old_watchtower");
        }

        @Test
        void reportsUnknownAreaId() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      reach_the_watchtower:
                        title: Scout the Old Watchtower
                        type: VISIT_LOCATION
                        area: missing_tower
                    """);

            // Act
            List<String> errors = validate(config);

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives.reach_the_watchtower.area' does not exist: missing_tower");
        }

        @Test
        void reportsInvalidAreaDefinitionsAtLoadTime() {
            // Arrange
            AreaConfig invalid = new AreaConfig();
            invalid.setName("Old Watchtower");
            invalid.setWorld(" ");
            invalid.setRadius(0.0);
            AreaFileConfig file = new AreaFileConfig();
            file.setAreas(new LinkedHashMap<>(Map.of("old_watchtower", invalid)));
            ConfigProblems problems = new ConfigProblems();

            // Act
            new AreaValidator().validate(file, problems);

            // Assert
            assertThat(problems.lines()).contains(
                    "'areas.old_watchtower.world' must not be blank",
                    "'areas.old_watchtower.center' is required",
                    "'areas.old_watchtower.radius' must be finite and positive, was 0.0");
        }
    }

    private QuestConfig parse(String yaml) {
        return parser.parse(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }

    private List<String> validate(QuestConfig config) {
        ConfigProblems problems = new ConfigProblems();
        QuestValidationContext context = new QuestValidationContext(
                config, List.of(config), Set.of(), Set.of(), Set.of(), areas.ids());
        rules.forEach(rule -> rule.validate(context, problems));
        return problems.lines();
    }
}
