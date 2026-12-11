package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition;

import static io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.RewardDefinitionTestSupport.parse;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator.RewardValidationResult;
import io.github.kevinkowalczyk.adventara.testsupport.TestRewardItemTypeCatalog;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RewardDefinitionValidatorTest {

    private final RewardDefinitionValidator validator =
            new RewardDefinitionValidator(TestRewardItemTypeCatalog.vanilla());

    private List<String> errors(String yaml) {
        return validator.validate(parse(yaml)).stream().map(RewardValidationResult::toString).toList();
    }

    @Nested
    class Validate {

        @Test
        void acceptsItemsWithAndWithoutNamespaceNameAndFittingEnchantments() {
            // Act
            var valid = errors("""
                    rewards:
                      excalibur:
                        item: minecraft:netherite_sword
                        name: "Excalibur"
                        enchantments:
                          - name: sharpness
                            level: 5
                          - name: minecraft:unbreaking
                            level: 10
                      bread:
                        item: BREAD
                    """);
            var empty = errors("");

            // Assert
            assertThat(valid).isEmpty();
            assertThat(empty).isEmpty();
        }

        @Test
        void reportsEveryItemProblemWithItsPath() {
            // Act
            var problems = errors("""
                    rewards:
                      money:
                        item: gold_nugget
                      Bread:
                        item: bread
                      bread:
                        item: bread
                      nothing:
                        item: " "
                        name: " "
                      unknown:
                        item: minecraft:moon_rock
                      empty:
                    """);

            // Assert
            assertThat(problems).containsExactlyInAnyOrder(
                    "rewards.money: id is reserved for the built-in reward MONEY",
                    "rewards.bread: id duplicates Bread (ids ignore case)",
                    "rewards.nothing.item: must not be blank",
                    "rewards.nothing.name: must not be blank when set",
                    "rewards.unknown.item: unknown item minecraft:moon_rock",
                    "rewards.empty: definition must not be empty");
        }

        @Test
        void reportsUnknownMisplacedDuplicateAndOutOfRangeEnchantments() {
            // Act
            var problems = errors("""
                    rewards:
                      sword:
                        item: diamond_sword
                        enchantments:
                          - name: minecraft:durability
                            level: 3
                          - name: power
                            level: 1
                          - name: sharpness
                            level: 0
                          - name: minecraft:sharpness
                            level: 256
                          - level: 1
                    """);

            // Assert
            assertThat(problems).containsExactly(
                    "rewards.sword.enchantments[1].name: unknown enchantment minecraft:durability",
                    "rewards.sword.enchantments[2].name: minecraft:power cannot be applied to minecraft:diamond_sword",
                    "rewards.sword.enchantments[3].level: must be between 1 and 255",
                    "rewards.sword.enchantments[4].level: must be between 1 and 255",
                    "rewards.sword.enchantments[4].name: duplicate enchantment minecraft:sharpness",
                    "rewards.sword.enchantments[5].name: must not be blank");
        }

        @Test
        void doesNotJudgeEnchantmentsOfAnUnknownItem() {
            // Act
            var problems = errors("""
                    rewards:
                      wand:
                        item: magic_wand
                        enchantments:
                          - name: sharpness
                            level: 1
                    """);

            // Assert
            assertThat(problems).containsExactly("rewards.wand.item: unknown item magic_wand");
        }
    }
}
