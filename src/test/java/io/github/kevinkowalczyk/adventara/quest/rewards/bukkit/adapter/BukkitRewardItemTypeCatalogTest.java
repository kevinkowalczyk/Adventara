package io.github.kevinkowalczyk.adventara.quest.rewards.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.parser.RewardsParserYamlImpl;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.registry.InMemoryRewardItemDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Checks the catalog and the bundled rewards against the registries of a mocked Paper server. */
class BukkitRewardItemTypeCatalogTest extends MockBukkitTestBase {

    private final BukkitRewardItemTypeCatalog catalog = new BukkitRewardItemTypeCatalog();

    @Nested
    class Catalog {

        @Test
        void knowsRegisteredItemsAndEnchantmentsOnly() {
            // Act
            boolean bread = catalog.supportsItem(new ItemKey("minecraft:bread"));
            boolean moonRock = catalog.supportsItem(new ItemKey("minecraft:moon_rock"));
            boolean air = catalog.supportsItem(new ItemKey("minecraft:air"));
            boolean malformed = catalog.supportsItem(new ItemKey("Not A Key"));
            boolean sharpness = catalog.supportsEnchantment("minecraft:sharpness");
            boolean durability = catalog.supportsEnchantment("minecraft:durability");

            // Assert
            assertThat(bread).isTrue();
            assertThat(moonRock).isFalse();
            assertThat(air).isFalse();
            assertThat(malformed).isFalse();
            assertThat(sharpness).isTrue();
            assertThat(durability).isFalse();
        }

        @Test
        void appliesTheServersEnchantmentRules() {
            // Act
            boolean swordCanSharpness = catalog.canEnchant(new ItemKey("minecraft:diamond_sword"), "minecraft:sharpness");
            boolean bowCanSharpness = catalog.canEnchant(new ItemKey("minecraft:bow"), "minecraft:sharpness");

            // Assert
            assertThat(swordCanSharpness).isTrue();
            assertThat(bowCanSharpness).isFalse();
        }
    }

    @Nested
    class BundledRewards {

        @Test
        void isValidOnTheServerRegistries() throws Exception {
            // Arrange
            var source = new InMemoryRewardItemDefinitionSource(() -> {
                try (InputStream input = Files.newInputStream(Path.of("src/main/resources/rewards.yml"))) {
                    return new RewardsParserYamlImpl().parse(input);
                }
            }, new RewardDefinitionValidator(catalog), new RewardItemMapper());

            // Act
            var all = source.getAll();

            // Assert
            assertThat(all).containsKey("excalibur");
        }
    }
}
