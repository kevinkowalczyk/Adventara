package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestSourceCatalog;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveAreaRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveSourceRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConcreteObjectiveDefinitionTest {

    private final YamlQuestParserImpl parser = new YamlQuestParserImpl();
    private final ObjectiveFactory factory = new ObjectiveFactory();
    private final ObjectiveAreaRule areaRule = new ObjectiveAreaRule();
    private final ObjectivesRule objectivesRule = new ObjectivesRule();
    private final ObjectivesUniqueTargetRule uniqueRule = new ObjectivesUniqueTargetRule();
    private final ObjectiveSourceRule sourceRule = new ObjectiveSourceRule(new QuestSourceCatalog() {
        @Override
        public boolean supportsBlock(BlockKey key) {
            return key.equals(BlockKey.minecraft("stone"));
        }

        @Override
        public boolean supportsEnemy(EnemyKey key) {
            return key.equals(EnemyKey.minecraft("zombie"));
        }

        @Override
        public boolean supportsBlockTag(BlockTagKey key) {
            return key.equals(new BlockTagKey("minecraft:logs"));
        }
    });

    @Nested
    class Parse {

        @Test
        void retainsRawKeysAndMapsExactBlockAndEnemyObjectives() {
            // Arrange
            QuestConfig config = parse("""
                    name: Stone and zombies
                    objectives:
                      - key: stone
                        title: Mine stone
                        type: BLOCK_BREAK
                        target: minecraft:stone
                        amount: 8
                      - key: zombies
                        title: Defend Oakwood
                        type: ENTITY_KILL
                        target: minecraft:zombie
                        amount: 3
                        area:
                          world: world
                          center:
                            x: 10
                            z: 20
                          radius: 5
                    """);

            // Act
            var sourceErrors = sourceRule.validate(context(config));
            var areaErrors = areaRule.validate(context(config));
            var block = (BlockObjective) factory.create(config.getObjectives().getFirst());
            var enemy = (EntityKillObjective) factory.create(config.getObjectives().getLast());

            // Assert
            assertThat(sourceErrors).isEmpty();
            assertThat(areaErrors).isEmpty();
            assertThat(config.getObjectives().getFirst().getTarget()).isEqualTo("minecraft:stone");
            assertThat(block.target()).isEqualTo(BlockKey.minecraft("stone"));
            assertThat(block.amount()).isEqualTo(8);
            assertThat(enemy.target()).isEqualTo(EnemyKey.minecraft("zombie"));
            assertThat(enemy.matches(EnemyKey.minecraft("zombie"), new WorldPosition("world", 15, 20)))
                    .isTrue();
        }

        @Test
        void createsAnExplicitBlockTagObjective() {
            // Arrange
            QuestConfig config = parse("""
                    name: Logs
                    objectives:
                      - key: logs
                        title: Gather logs
                        type: BLOCK_BREAK
                        tag: minecraft:logs
                    """);

            // Act
            var errors = sourceRule.validate(context(config));
            var objective = factory.create(config.getObjectives().getFirst());

            // Assert
            assertThat(errors).isEmpty();
            assertThat(objective).isEqualTo(new BlockTagObjective(
                    ObjectiveKey.of("logs"), "Gather logs", new BlockTagKey("minecraft:logs"), 1));
        }

        @Test
        void mapsTheExistingStructureVocabularyDirectly() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      - key: village
                        title: Find a village
                        type: DISCOVER_STRUCTURE
                        target: VILLAGE
                    """);

            // Act
            var errors = sourceRule.validate(context(config));
            var objective = factory.create(config.getObjectives().getFirst());

            // Assert
            assertThat(errors).isEmpty();
            assertThat(objective).isEqualTo(new StructureObjective(
                    ObjectiveKey.of("village"), "Find a village", StructureType.VILLAGE, 1));
        }
    }

    @Nested
    class ValidateSources {

        @ParameterizedTest
        @CsvSource({
                "BLOCK_BREAK, minecraft:missing, unsupported block",
                "BLOCK_BREAK, minecraft:zombie, unsupported block",
                "ENTITY_KILL, minecraft:stone, unsupported enemy",
                "ENTITY_KILL, custom:missing, unsupported enemy",
                "BLOCK_BREAK, stone, invalid target",
                "ENTITY_KILL, Minecraft:Zombie, invalid target",
                "DISCOVER_STRUCTURE, minecraft:stone, unknown structure target",
                "DISCOVER_STRUCTURE, NOT_A_STRUCTURE, unknown structure target"
        })
        void rejectsUnknownMalformedAndWrongKindTargets(String type, String target, String message) {
            // Arrange
            QuestConfig config = parse("""
                    name: Invalid source
                    objectives:
                      - key: invalid
                        type: %s
                        target: %s
                    """.formatted(type, target));

            // Act
            var errors = sourceRule.validate(context(config));

            // Assert
            assertThat(errors).extracting(ValidationResult::message)
                    .singleElement().asString().contains("invalid", target, message);
        }

        @ParameterizedTest
        @CsvSource({"minecraft:missing, unsupported block tag", "logs, invalid tag"})
        void rejectsUnknownOrMalformedBlockTags(String tag, String message) {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      - key: logs
                        type: BLOCK_BREAK
                        tag: %s
                    """.formatted(tag));

            // Act
            var errors = sourceRule.validate(context(config));

            // Assert
            assertThat(errors).extracting(ValidationResult::message)
                    .singleElement().asString().contains(message);
        }

        @Test
        void leavesMissingObjectivesToTheRequiredFieldsRule() {
            // Arrange
            QuestConfig config = new QuestConfig();
            config.setObjectives(null);

            // Act
            var errors = sourceRule.validate(context(config));

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void skipsIncompleteFieldsWithoutInterpretingThemAsKeys() {
            // Arrange
            QuestConfig config = new QuestConfig();
            ObjectiveConfig missingTarget = new ObjectiveConfig();
            ObjectiveConfig blankTarget = new ObjectiveConfig();
            blankTarget.setType(ObjectiveType.ENTITY_KILL);
            blankTarget.setTarget(" ");
            config.setObjectives(Arrays.asList(null, missingTarget, blankTarget));

            // Act
            var errors = sourceRule.validate(context(config));

            // Assert
            assertThat(errors).isEmpty();
        }

        @ParameterizedTest
        @CsvSource({"BLOCK_BREAK,", "BLOCK_BREAK, ''", "BLOCK_BREAK, ' '",
                "DISCOVER_STRUCTURE,", "DISCOVER_STRUCTURE, ''", "DISCOVER_STRUCTURE, ' '"})
        void leavesMissingBlockAndStructureTargetsToRequiredFields(ObjectiveType type, String target) {
            // Arrange
            QuestConfig config = new QuestConfig();
            ObjectiveConfig objective = new ObjectiveConfig();
            objective.setKey("missing_target");
            objective.setTitle("Missing target");
            objective.setType(type);
            objective.setTarget(target);
            config.setObjectives(List.of(objective));

            // Act
            var sourceErrors = sourceRule.validate(context(config));
            var requiredFieldErrors = objectivesRule.validate(context(config));

            // Assert
            assertThat(sourceErrors).isEmpty();
            assertThat(requiredFieldErrors).hasSize(1);
        }
    }

    @Nested
    class ValidateObjectives {

        @Test
        void requiresAnExplicitActionType() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      - key: stone
                        title: Mine stone
                        target: minecraft:stone
                    """);

            // Act
            var errors = objectivesRule.validate(context(config));

            // Assert
            assertThat(errors).extracting(ValidationResult::message)
                    .containsExactly("Objective 'stone' must define type");
        }

        @ParameterizedTest
        @CsvSource({"'target: minecraft:stone, tag: minecraft:logs'", "''"})
        void requiresExactlyOneTargetOrTagForBlockActions(String fields) {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      - key: logs
                        title: Logs
                        type: BLOCK_BREAK
                    """);
            var objective = config.getObjectives().getFirst();
            if (!fields.isEmpty()) {
                objective.setTarget("minecraft:stone");
                objective.setTag("minecraft:logs");
            }

            // Act
            var errors = objectivesRule.validate(context(config));

            // Assert
            assertThat(errors).extracting(ValidationResult::message)
                    .containsExactly("Objective 'logs' must define exactly one of target or tag");
        }

        @ParameterizedTest
        @CsvSource({"target, has no target", "tag, tag must not be blank"})
        void rejectsBlankBlockSelectors(String field, String expectedMessage) {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      - key: block
                        title: Break blocks
                        type: BLOCK_BREAK
                    """);
            var objective = config.getObjectives().getFirst();
            if (field.equals("target")) {
                objective.setTarget(" ");
            } else {
                objective.setTag(" ");
            }

            // Act
            var errors = objectivesRule.validate(context(config));

            // Assert
            assertThat(errors).extracting(ValidationResult::message)
                    .singleElement().asString().contains(expectedMessage);
        }

        @ParameterizedTest
        @CsvSource({"ENTITY_KILL, minecraft:zombie", "DISCOVER_STRUCTURE, VILLAGE",
                "DELIVERY, ''"})
        void rejectsBlockTagsForOtherActions(String type, String target) {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      - key: invalid_tag
                        title: Invalid tag
                        type: %s
                        tag: minecraft:logs
                    """.formatted(type));
            var objective = config.getObjectives().getFirst();
            if (type.equals("DELIVERY")) {
                objective.setNpc("farmer");
                objective.setItem("minecraft:stone");
            } else {
                objective.setTarget(target);
            }

            // Act
            var errors = objectivesRule.validate(context(config));

            // Assert
            assertThat(errors).extracting(ValidationResult::message)
                    .containsExactly("Objective \"invalid_tag\" must not define tag");
        }

        @Test
        void rejectsTargetFieldsOnDeliveryObjectives() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      - key: delivery
                        title: Bring stone
                        type: DELIVERY
                        npc: farmer
                        item: minecraft:stone
                        target: minecraft:stone
                    """);

            // Act
            var errors = objectivesRule.validate(context(config));
            var sourceErrors = sourceRule.validate(context(config));

            // Assert
            assertThat(errors).extracting(ValidationResult::message)
                    .containsExactly("Objective \"delivery\" must not define target");
            assertThat(sourceErrors).isEmpty();
        }

        @Test
        void reportsNullObjectivesAndLeavesOtherRulesSafe() {
            // Arrange
            QuestConfig config = new QuestConfig();
            config.setObjectives(Arrays.asList((ObjectiveConfig) null));

            // Act
            var errors = objectivesRule.validate(context(config));
            var sourceErrors = sourceRule.validate(context(config));
            var uniqueErrors = uniqueRule.validate(context(config));

            // Assert
            assertThat(errors).extracting(ValidationResult::message)
                    .containsExactly("Objective must not be null");
            assertThat(sourceErrors).isEmpty();
            assertThat(uniqueErrors).isEmpty();
        }
    }

    @Nested
    class ValidateArea {

        @Test
        void rejectsAnAreaForExactBlockObjectives() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      - key: stone
                        type: BLOCK_BREAK
                        target: minecraft:stone
                        area:
                          world: world
                          center:
                            x: 0
                            z: 0
                          radius: 5
                    """);

            // Act
            var errors = areaRule.validate(context(config));

            // Assert
            assertThat(errors).extracting(ValidationResult::message)
                    .containsExactly("Objective 'stone': area is only supported for entity kill targets");
        }
    }

    @Nested
    class ValidateUniqueTargets {

        @ParameterizedTest
        @CsvSource({"BLOCK_BREAK, BLOCK_BREAK, 2", "BLOCK_BREAK, ENTITY_KILL, 0", "DISCOVER_STRUCTURE, DISCOVER_STRUCTURE, 2"})
        void distinguishesActionTypes(String firstType, String secondType, int expectedErrors) {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      - key: first
                        title: First
                        type: %s
                        target: minecraft:stone
                      - key: second
                        title: Second
                        type: %s
                        target: minecraft:stone
                    """.formatted(firstType, secondType));

            // Act
            var errors = uniqueRule.validate(context(config));

            // Assert
            assertThat(errors).hasSize(expectedErrors);
        }

        @Test
        void detectsDuplicateTagsWithoutConflatingExactKeys() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      - key: first
                        title: First tag
                        type: BLOCK_BREAK
                        tag: minecraft:logs
                      - key: second
                        title: Second tag
                        type: BLOCK_BREAK
                        tag: minecraft:logs
                      - key: exact
                        title: Exact block
                        type: BLOCK_BREAK
                        target: minecraft:logs
                    """);

            // Act
            var errors = uniqueRule.validate(context(config));

            // Assert
            assertThat(errors).extracting(ValidationResult::message)
                    .containsExactly("Objective \"First tag\" has no unique target",
                            "Objective \"Second tag\" has no unique target");
        }
    }

    private QuestConfig parse(String yaml) {
        return parser.parse(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }

    private QuestValidationContext context(QuestConfig config) {
        return new QuestValidationContext(config, List.of(config), Set.of(), Set.of(), Set.of());
    }
}
