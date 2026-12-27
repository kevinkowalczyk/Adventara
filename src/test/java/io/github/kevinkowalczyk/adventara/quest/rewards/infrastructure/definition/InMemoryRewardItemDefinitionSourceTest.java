package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.InvalidDefinitionException;
import static io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.RewardDefinitionTestSupport.parse;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItemEnchantment;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.exception.RewardDefinitionException;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.registry.InMemoryRewardItemDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import io.github.kevinkowalczyk.adventara.testsupport.TestRewardItemTypeCatalog;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class InMemoryRewardItemDefinitionSourceTest {

    private static InMemoryRewardItemDefinitionSource load(String yaml) {
        return new InMemoryRewardItemDefinitionSource(() -> parse(yaml),
                new RewardDefinitionValidator(TestRewardItemTypeCatalog.vanilla()), new RewardItemMapper());
    }

    @Nested
    class Load {

        @Test
        void mapsValidDefinitionsByNormalizedId() {
            // Arrange
            var source = load("""
                    rewards:
                      Excalibur:
                        item: NETHERITE_SWORD
                        name: " Excalibur "
                        enchantments:
                          - name: sharpness
                            level: 5
                      bread:
                        item: minecraft:bread
                    """);

            // Act
            var all = source.getAll();

            // Assert
            assertThat(all).containsOnlyKeys("excalibur", "bread");
            assertThat(all.get("excalibur")).isEqualTo(new RewardItem("excalibur",
                    new ItemKey("minecraft:netherite_sword"), Optional.of("Excalibur"),
                    List.of(new RewardItemEnchantment("minecraft:sharpness", 5))));
            assertThat(all.get("bread"))
                    .isEqualTo(RewardItem.plain("bread", new ItemKey("minecraft:bread")));
        }

        @Test
        void acceptsAFileWithoutRewards() {
            // Act
            var all = load("rewards:").getAll();

            // Assert
            assertThat(all).isEmpty();
        }

        @Test
        void failsWithAllValidationErrors() {
            // Act & Assert
            assertThatThrownBy(() -> load("""
                    rewards:
                      first:
                        item: moon_rock
                      second:
                        item: sun_rock
                    """)).isInstanceOf(InvalidDefinitionException.class)
                    .hasMessageContaining("rewards.yml: ")
                    .hasMessageContaining("rewards.first.item").hasMessageContaining("rewards.second.item");
        }

        @Test
        void failsWhenTheFileCannotBeRead() {
            // Act & Assert
            assertThatThrownBy(() -> new InMemoryRewardItemDefinitionSource(() -> {
                throw new IOException("missing");
            }, new RewardDefinitionValidator(TestRewardItemTypeCatalog.vanilla()), new RewardItemMapper()))
                    .isInstanceOf(RewardDefinitionException.class).hasMessageContaining("rewards.yml");
        }
    }
}
