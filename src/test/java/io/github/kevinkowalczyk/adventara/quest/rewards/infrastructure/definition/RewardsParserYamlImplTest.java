package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition;

import static io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.RewardDefinitionTestSupport.parse;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.exception.RewardParseException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RewardsParserYamlImplTest {

    @Nested
    class Parse {

        @Test
        void readsItemsNamesAndEnchantmentsInOrder() {
            // Arrange
            var config = parse("""
                    rewards:
                      excalibur:
                        item: minecraft:netherite_sword
                        name: "Excalibur"
                        enchantments:
                          - name: minecraft:sharpness
                            level: 5
                          - name: unbreaking
                            level: 3
                      bread:
                        item: bread
                    """);

            // Act
            var excalibur = config.getRewards().get("excalibur");

            // Assert
            assertThat(config.getRewards()).containsOnlyKeys("excalibur", "bread");
            assertThat(excalibur.getItem()).isEqualTo("minecraft:netherite_sword");
            assertThat(excalibur.getName()).isEqualTo("Excalibur");
            assertThat(excalibur.getEnchantments()).extracting(e -> e.getName() + ":" + e.getLevel())
                    .containsExactly("minecraft:sharpness:5", "unbreaking:3");
            assertThat(config.getRewards().get("bread").getEnchantments()).isNull();
        }

        @Test
        void treatsAnEmptyFileAsNoRewards() {
            // Act
            var empty = parse("").getRewards();
            var commentsOnly = parse("# only comments").getRewards();

            // Assert
            assertThat(empty).isNull();
            assertThat(commentsOnly).isNull();
        }

        @Test
        void rejectsDuplicateIdsUnknownFieldsAndNonNumericLevels() {
            // Act & Assert
            assertThatThrownBy(() -> parse("""
                    rewards:
                      bread:
                        item: bread
                      bread:
                        item: bread
                    """)).isInstanceOf(RewardParseException.class);
            assertThatThrownBy(() -> parse("""
                    rewards:
                      bread:
                        item: bread
                        amount: 32
                    """)).isInstanceOf(RewardParseException.class);
            assertThatThrownBy(() -> parse("""
                    rewards:
                      sword:
                        item: diamond_sword
                        enchantments:
                          - name: sharpness
                            level: five
                    """)).isInstanceOf(RewardParseException.class);
        }
    }
}
