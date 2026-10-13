package de.htwsaar.stl.adventara.quest.rewards.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.delivery.domain.ItemKey;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.parser.RewardsParserYamlImpl;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.registry.InMemoryRewardItemDefinitionSource;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** Checks the catalog and the bundled rewards against the registries of a mocked Paper server. */
class BukkitRewardItemTypeCatalogTest {

    private final BukkitRewardItemTypeCatalog catalog = new BukkitRewardItemTypeCatalog();

    @BeforeAll
    static void startServer() {
        MockBukkit.mock();
    }

    @AfterAll
    static void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void catalog_ShouldKnowRegisteredItemsAndEnchantmentsOnly() {
        assertThat(catalog.supportsItem(new ItemKey("minecraft:bread"))).isTrue();
        assertThat(catalog.supportsItem(new ItemKey("minecraft:moon_rock"))).isFalse();
        assertThat(catalog.supportsItem(new ItemKey("minecraft:air"))).isFalse();
        assertThat(catalog.supportsItem(new ItemKey("Not A Key"))).isFalse();
        assertThat(catalog.supportsEnchantment("minecraft:sharpness")).isTrue();
        assertThat(catalog.supportsEnchantment("minecraft:durability")).isFalse();
    }

    @Test
    void catalog_ShouldApplyTheServersEnchantmentRules() {
        assertThat(catalog.canEnchant(new ItemKey("minecraft:diamond_sword"), "minecraft:sharpness")).isTrue();
        assertThat(catalog.canEnchant(new ItemKey("minecraft:bow"), "minecraft:sharpness")).isFalse();
    }

    @Test
    void bundledRewards_ShouldBeValidOnTheServerRegistries() throws Exception {
        var source = new InMemoryRewardItemDefinitionSource(() -> {
            try (InputStream input = Files.newInputStream(Path.of("src/main/resources/rewards.yml"))) {
                return new RewardsParserYamlImpl().parse(input);
            }
        }, new RewardDefinitionValidator(catalog), new RewardItemMapper());

        assertThat(source.getAll()).containsKey("excalibur");
    }
}
