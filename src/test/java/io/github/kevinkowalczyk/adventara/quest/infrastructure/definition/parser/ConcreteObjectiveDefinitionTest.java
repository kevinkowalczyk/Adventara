package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import java.util.Optional;
import java.util.LinkedHashMap;
import java.util.Map;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemTypeCatalog;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.testsupport.TestAreas;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.GameplaySourceCatalog;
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
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.AreaReferenceRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveSourceRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConcreteObjectiveDefinitionTest {

    private final YamlQuestParserImpl parser = new YamlQuestParserImpl();
    private final ObjectiveFactory factory = new ObjectiveFactory(TestAreas.catalog());
    private final AreaReferenceRule areaRule = new AreaReferenceRule();
    private final ObjectivesRule objectivesRule = new ObjectivesRule();
    private final ObjectivesUniqueTargetRule uniqueRule = new ObjectivesUniqueTargetRule();
    private final ObjectiveSourceRule sourceRule = new ObjectiveSourceRule(new GameplaySourceCatalog() {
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
    }, new RewardItemTypeCatalog() {
        @Override
        public boolean supportsItem(ItemKey item) {
            return item.equals(new ItemKey("minecraft:iron_pickaxe"))
                    || item.equals(new ItemKey("minecraft:oak_planks"));
        }

        @Override
        public boolean supportsEnchantment(String enchantment) {
            return false;
        }

        @Override
        public boolean canEnchant(ItemKey item, String enchantment) {
            return false;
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
                      stone:
                        title: Mine stone
                        type: BLOCK_BREAK
                        target: minecraft:stone
                        amount: 8
                      zombies:
                        title: Defend Oakwood
                        type: ENTITY_KILL
                        target: minecraft:zombie
                        amount: 3
                        area: village_gate
                    """);

            // Act
            var sourceErrors = validate(sourceRule, config);
            var areaErrors = validate(areaRule, config);
            var block = (BlockObjective) create(config, "stone");
            var enemy = (EntityKillObjective) create(config, "zombies");

            // Assert
            assertThat(sourceErrors).isEmpty();
            assertThat(areaErrors).isEmpty();
            assertThat(config.getObjectives().get("stone").getTarget()).isEqualTo("minecraft:stone");
            assertThat(block.target()).isEqualTo(BlockKey.minecraft("stone"));
            assertThat(block.amount()).isEqualTo(8);
            assertThat(enemy.target()).isEqualTo(EnemyKey.minecraft("zombie"));
            assertThat(enemy.matches(EnemyKey.minecraft("zombie"), new WorldPosition("world", 5, 0)))
                    .isTrue();
        }

        @Test
        void createsAnExplicitBlockTagObjective() {
            // Arrange
            QuestConfig config = parse("""
                    name: Logs
                    objectives:
                      logs:
                        title: Gather logs
                        type: BLOCK_BREAK
                        tag: minecraft:logs
                    """);

            // Act
            var errors = validate(sourceRule, config);
            var objective = create(config, "logs");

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
                      village:
                        title: Find a village
                        type: DISCOVER_STRUCTURE
                        target: VILLAGE
                    """);

            // Act
            var errors = validate(sourceRule, config);
            var objective = create(config, "village");

            // Assert
            assertThat(errors).isEmpty();
            assertThat(objective).isEqualTo(new StructureObjective(
                    ObjectiveKey.of("village"), "Find a village", StructureType.VILLAGE, 1));
        }

        @Test
        void mapsCraftItemObjectiveAndDerivesFarmingCategory() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      craft_pickaxes:
                        title: Craft Three Iron Pickaxes for Bram
                        type: CRAFT_ITEM
                        item: minecraft:iron_pickaxe
                        amount: 3
                    """);

            // Act
            var fieldErrors = validate(objectivesRule, config);
            var sourceErrors = validate(sourceRule, config);
            var objective = create(config, "craft_pickaxes");

            // Assert
            assertThat(fieldErrors).isEmpty();
            assertThat(sourceErrors).isEmpty();
            assertThat(config.objectiveCategories()).containsExactly(QuestType.FARMING);
            assertThat(objective).isEqualTo(new CraftItemObjective(
                    ObjectiveKey.of("craft_pickaxes"),
                    "Craft Three Iron Pickaxes for Bram",
                    new ItemKey("minecraft:iron_pickaxe"),
                    3));
        }
    }

    @Nested
    class Namespace {

        @Test
        void isOptionalForTargetsAndTags() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      stone:
                        title: Mine stone
                        type: BLOCK_BREAK
                        target: stone
                      logs:
                        title: Gather logs
                        type: BLOCK_BREAK
                        tag: logs
                      zombies:
                        title: Fight
                        type: ENTITY_KILL
                        target: zombie
                    """);

            // Act
            var errors = validate(sourceRule, config);

            // Assert
            assertThat(errors).isEmpty();
            assertThat(create(config, "stone")).isEqualTo(new BlockObjective(
                    ObjectiveKey.of("stone"), "Mine stone", BlockKey.minecraft("stone"), 1));
            assertThat(create(config, "logs")).isEqualTo(new BlockTagObjective(
                    ObjectiveKey.of("logs"), "Gather logs", new BlockTagKey("minecraft:logs"), 1));
            assertThat(create(config, "zombies")).isEqualTo(new EntityKillObjective(
                    ObjectiveKey.of("zombies"), "Fight", EnemyKey.minecraft("zombie"), 1, Optional.empty()));
        }

        @Test
        void stillRejectsAHashBeforeATag() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      logs: {type: BLOCK_BREAK, tag: '#logs'}
                    """);

            // Act
            var errors = validate(sourceRule, config);

            // Assert
            assertThat(errors).singleElement().asString().contains("no canonical key", "#logs");
        }

        @ParameterizedTest
        @CsvSource({"minecraft:oak_log", "oak_log"})
        void isDroppedFromDeliveredItems(String item) {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      logs: {title: Bring logs, type: DELIVERY, npc: miner, item: '%s'}
                    """.formatted(item));

            // Act
            var objective = (DeliveryObjective) create(config, "logs");

            // Assert
            assertThat(objective.item()).isEqualTo("oak_log");
        }

        @ParameterizedTest
        @CsvSource({"minecraft:iron_pickaxe", "iron_pickaxe"})
        void isOptionalForCraftedItems(String item) {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      pickaxe: {title: Craft pickaxe, type: CRAFT_ITEM, item: '%s'}
                    """.formatted(item));

            // Act
            var sourceErrors = validate(sourceRule, config);
            var objective = (CraftItemObjective) create(config, "pickaxe");

            // Assert
            assertThat(sourceErrors).isEmpty();
            assertThat(objective.item()).isEqualTo(new ItemKey("minecraft:iron_pickaxe"));
            assertThat(objective.amount()).isEqualTo(1);
        }
    }

    @Nested
    class ValidateSources {

        @ParameterizedTest
        @CsvSource({
                "BLOCK_BREAK, minecraft:missing, no supported block",
                "BLOCK_BREAK, minecraft:zombie, no supported block",
                "ENTITY_KILL, minecraft:stone, no supported enemy",
                "ENTITY_KILL, custom:missing, no supported enemy",
                "BLOCK_BREAK, Stone, no canonical key",
                "ENTITY_KILL, Minecraft:Zombie, no canonical key",
                "DISCOVER_STRUCTURE, minecraft:stone, unknown",
                "DISCOVER_STRUCTURE, NOT_A_STRUCTURE, unknown"
        })
        void rejectsUnknownMalformedAndWrongKindTargets(String type, String target, String message) {
            // Arrange
            QuestConfig config = parse("""
                    name: Invalid source
                    objectives:
                      invalid:
                        type: %s
                        target: %s
                    """.formatted(type, target));

            // Act
            var errors = validate(sourceRule, config);

            // Assert
            assertThat(errors).singleElement().asString()
                    .startsWith("'objectives.invalid.target' is ").contains(target, message);
        }

        @ParameterizedTest
        @CsvSource({"minecraft:missing, no supported block tag", "Logs, no canonical key"})
        void rejectsUnknownOrMalformedBlockTags(String tag, String message) {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      logs:
                        type: BLOCK_BREAK
                        tag: %s
                    """.formatted(tag));

            // Act
            var errors = validate(sourceRule, config);

            // Assert
            assertThat(errors).singleElement().asString().contains(message);
        }

        @Test
        void leavesMissingObjectivesToTheRequiredFieldsRule() {
            // Arrange
            QuestConfig config = new QuestConfig();
            config.setObjectives(null);

            // Act
            var errors = validate(sourceRule, config);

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
            config.setObjectives(Map.of("missing", missingTarget, "blank", blankTarget));

            // Act
            var errors = validate(sourceRule, config);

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
            objective.setTitle("Missing target");
            objective.setType(type);
            objective.setTarget(target);
            config.setObjectives(Map.of("missing_target", objective));

            // Act
            var sourceErrors = validate(sourceRule, config);
            var requiredFieldErrors = validate(objectivesRule, config);

            // Assert
            assertThat(sourceErrors).isEmpty();
            assertThat(requiredFieldErrors).hasSize(1);
        }

        @ParameterizedTest
        @CsvSource({
                "minecraft:missing, no supported item",
                "minecraft:air, no supported item",
                "Iron_Pickaxe, no canonical key",
                "'#iron_pickaxe', no canonical key"
        })
        void rejectsUnknownAirAndMalformedCraftItems(String item, String message) {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      craft:
                        title: Craft
                        type: CRAFT_ITEM
                        item: '%s'
                    """.formatted(item));

            // Act
            var errors = validate(sourceRule, config);

            // Assert
            assertThat(errors).singleElement().asString()
                    .startsWith("'objectives.craft.item' is ").contains(item, message);
        }
    }

    @Nested
    class ValidateObjectives {

        @Test
        void requiresAnExplicitActionType() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      stone:
                        title: Mine stone
                        target: minecraft:stone
                    """);

            // Act
            var errors = validate(objectivesRule, config);

            // Assert
            assertThat(errors).containsExactly("'objectives.stone.type' is required");
        }

        @ParameterizedTest
        @CsvSource({"'target: minecraft:stone, tag: minecraft:logs'", "''"})
        void requiresExactlyOneTargetOrTagForBlockActions(String fields) {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      logs:
                        title: Logs
                        type: BLOCK_BREAK
                    """);
            var objective = config.getObjectives().get("logs");
            if (!fields.isEmpty()) {
                objective.setTarget("minecraft:stone");
                objective.setTag("minecraft:logs");
            }

            // Act
            var errors = validate(objectivesRule, config);

            // Assert
            assertThat(errors).containsExactly("'objectives.logs' needs exactly one of target or tag");
        }

        @ParameterizedTest
        @ValueSource(strings = {"target", "tag"})
        void rejectsBlankBlockSelectors(String field) {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      block:
                        title: Break blocks
                        type: BLOCK_BREAK
                    """);
            var objective = config.getObjectives().get("block");
            if (field.equals("target")) {
                objective.setTarget(" ");
            } else {
                objective.setTag(" ");
            }

            // Act
            var errors = validate(objectivesRule, config);

            // Assert
            assertThat(errors).containsExactly("'objectives.block." + field + "' must not be blank");
        }

        @ParameterizedTest
        @CsvSource({"ENTITY_KILL, minecraft:zombie", "DISCOVER_STRUCTURE, VILLAGE",
                "DELIVERY, ''"})
        void rejectsBlockTagsForOtherActions(String type, String target) {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      invalid_tag:
                        title: Invalid tag
                        type: %s
                        tag: minecraft:logs
                    """.formatted(type));
            var objective = config.getObjectives().get("invalid_tag");
            if (type.equals("DELIVERY")) {
                objective.setNpc("farmer");
                objective.setItem("minecraft:stone");
            } else {
                objective.setTarget(target);
            }

            // Act
            var errors = validate(objectivesRule, config);

            // Assert
            assertThat(errors).containsExactly("'objectives.invalid_tag.tag' must not be set for " + type);
        }

        @Test
        void rejectsTargetFieldsOnDeliveryObjectives() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      delivery:
                        title: Bring stone
                        type: DELIVERY
                        npc: farmer
                        item: minecraft:stone
                        target: minecraft:stone
                    """);

            // Act
            var errors = validate(objectivesRule, config);
            var sourceErrors = validate(sourceRule, config);

            // Assert
            assertThat(errors).containsExactly("'objectives.delivery.target' must not be set for DELIVERY");
            assertThat(sourceErrors).isEmpty();
        }

        @Test
        void validatesCraftItemFieldsAndPositiveQuantities() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      missing_item:
                        title: Craft nothing
                        type: CRAFT_ITEM
                      bad_amount:
                        title: Craft zero
                        type: CRAFT_ITEM
                        item: iron_pickaxe
                        amount: 0
                      negative_amount:
                        title: Craft negative
                        type: CRAFT_ITEM
                        item: iron_pickaxe
                        amount: -2
                      extra_fields:
                        title: Craft invalid
                        type: CRAFT_ITEM
                        item: iron_pickaxe
                        target: stone
                        tag: logs
                        npc: miner
                    """);

            // Act
            var errors = validate(objectivesRule, config);

            // Assert
            assertThat(errors).containsExactlyInAnyOrder(
                    "'objectives.missing_item.item' must not be blank",
                    "'objectives.bad_amount.amount' must be positive, was 0",
                    "'objectives.negative_amount.amount' must be positive, was -2",
                    "'objectives.extra_fields.target' must not be set for CRAFT_ITEM",
                    "'objectives.extra_fields.tag' must not be set for CRAFT_ITEM",
                    "'objectives.extra_fields.npc' must not be set for CRAFT_ITEM");
        }

        @Test
        void reportsAnEmptyEntryTheSameWayInEveryRule() {
            // Arrange
            QuestConfig config = new QuestConfig();
            Map<String, ObjectiveConfig> objectives = new LinkedHashMap<>();
            objectives.put("empty", null);
            config.setObjectives(objectives);

            // Act
            var errors = validate(objectivesRule, config);
            var sourceErrors = validate(sourceRule, config);
            var uniqueErrors = validate(uniqueRule, config);

            // Assert
            assertThat(errors).containsExactly("'objectives.empty' must not be empty");
            assertThat(sourceErrors).isEqualTo(errors);
            assertThat(uniqueErrors).isEqualTo(errors);
        }
    }

    @Nested
    class ValidateArea {

        @Test
        void rejectsAnAreaForExactBlockObjectives() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      stone:
                        type: BLOCK_BREAK
                        target: minecraft:stone
                        area: village_gate
                    """);

            // Act
            var errors = validate(areaRule, config);

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives.stone.area' is only supported for ENTITY_KILL and VISIT_LOCATION");
        }

        @Test
        void rejectsAnAreaForCraftItemObjectives() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      pickaxes:
                        type: CRAFT_ITEM
                        item: minecraft:iron_pickaxe
                        area: village_gate
                    """);

            // Act
            var errors = validate(areaRule, config);

            // Assert
            assertThat(errors).containsExactly("'objectives.pickaxes.area' is only supported for ENTITY_KILL and VISIT_LOCATION");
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
                      first:
                        title: First
                        type: %s
                        target: minecraft:stone
                      second:
                        title: Second
                        type: %s
                        target: minecraft:stone
                    """.formatted(firstType, secondType));

            // Act
            var errors = validate(uniqueRule, config);

            // Assert
            assertThat(errors).hasSize(expectedErrors);
        }

        @Test
        void detectsDuplicateTagsWithoutConflatingExactKeys() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      first:
                        title: First tag
                        type: BLOCK_BREAK
                        tag: minecraft:logs
                      second:
                        title: Second tag
                        type: BLOCK_BREAK
                        tag: minecraft:logs
                      exact:
                        title: Exact block
                        type: BLOCK_BREAK
                        target: minecraft:logs
                    """);

            // Act
            var errors = validate(uniqueRule, config);

            // Assert
            assertThat(errors).containsExactly("'objectives.first.tag' is used by more than one objective: minecraft:logs",
                            "'objectives.second.tag' is used by more than one objective: minecraft:logs");
        }

        @Test
        void detectsDuplicateCraftItemsAfterNamespaceQualification() {
            // Arrange
            QuestConfig config = parse("""
                    objectives:
                      first:
                        title: First craft
                        type: CRAFT_ITEM
                        item: iron_pickaxe
                      second:
                        title: Second craft
                        type: CRAFT_ITEM
                        item: minecraft:iron_pickaxe
                      break_same:
                        title: Break same key
                        type: BLOCK_BREAK
                        target: minecraft:iron_pickaxe
                    """);

            // Act
            var errors = validate(uniqueRule, config);

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives.first.item' is used by more than one objective: minecraft:iron_pickaxe",
                    "'objectives.second.item' is used by more than one objective: minecraft:iron_pickaxe");
        }
    }

    private Objective create(QuestConfig config, String key) {
        return factory.create(key, config.getObjectives().get(key));
    }

    private QuestConfig parse(String yaml) {
        return parser.parse(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }

    private static List<String> validate(QuestValidationRule rule, QuestConfig config) {
        ConfigProblems problems = new ConfigProblems();
        rule.validate(new QuestValidationContext(config, List.of(config), Set.of(), Set.of(), Set.of(), TestAreas.catalog().ids()), problems);
        return problems.lines();
    }
}
