package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.parser.RewardsParserYamlImpl;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.registry.InMemoryRewardItemDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import io.github.kevinkowalczyk.adventara.testsupport.TestRewardItemTypeCatalog;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class BundledRewardsTest {

    @Test
    void bundledRewardsAreValidOnVanillaAndKeepTheFormerBuiltInItems() {
        // Arrange
        var source = new InMemoryRewardItemDefinitionSource(() -> {
            try (InputStream input = Files.newInputStream(Path.of("src/main/resources/rewards.yml"))) {
                return new RewardsParserYamlImpl().parse(input);
            }
        }, new RewardDefinitionValidator(TestRewardItemTypeCatalog.vanilla()), new RewardItemMapper());

        // Act
        var all = source.getAll();

        // Assert
        // Ids used by the bundled quests and by older quest files must stay available.
        assertThat(all).containsKeys(
                "bread", "fish", "steak", "iron_ingot", "emerald", "diamond", "excalibur");
        assertThat(all).hasSizeGreaterThan(50);
        assertThat(all.get("excalibur").displayName()).contains("Excalibur");
        assertThat(all.get("excalibur").enchantments()).hasSize(2);
    }

    @Test
    void vanillaFixtureKnowsRealItemsAndAppliesVanillaEnchantmentRules() {
        // Arrange
        var catalog = TestRewardItemTypeCatalog.vanilla();

        // Act
        var items = catalog.items();
        var enchantableItems = catalog.enchantableItems();
        boolean maceCanDensity = catalog.canEnchant(new ItemKey("minecraft:mace"), "minecraft:density");
        boolean axeCanSharpness = catalog.canEnchant(new ItemKey("minecraft:diamond_axe"), "minecraft:sharpness");
        boolean bowCanSharpness = catalog.canEnchant(new ItemKey("minecraft:bow"), "minecraft:sharpness");
        boolean pickaxeCanSweeping = catalog.canEnchant(new ItemKey("minecraft:iron_pickaxe"), "minecraft:sweeping_edge");

        // Assert
        assertThat(items).hasSizeGreaterThan(1000)
                .contains("minecraft:mace", "minecraft:trial_key").doesNotContain("minecraft:air");
        assertThat(enchantableItems).hasSizeGreaterThan(35).containsKey("minecraft:density");
        assertThat(maceCanDensity).isTrue();
        assertThat(axeCanSharpness).isTrue();
        assertThat(bowCanSharpness).isFalse();
        assertThat(pickaxeCanSweeping).isFalse();
    }
}
