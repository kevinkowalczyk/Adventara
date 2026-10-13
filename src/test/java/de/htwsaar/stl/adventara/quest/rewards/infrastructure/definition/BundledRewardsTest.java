package de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.parser.RewardsParserYamlImpl;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.registry.InMemoryRewardItemDefinitionSource;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import de.htwsaar.stl.adventara.delivery.domain.ItemKey;
import de.htwsaar.stl.adventara.testsupport.TestRewardItemTypeCatalog;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class BundledRewardsTest {

    @Test
    void bundledRewards_ShouldBeValidOnVanillaAndKeepTheFormerBuiltInItems() {
        var source = new InMemoryRewardItemDefinitionSource(() -> {
            try (InputStream input = Files.newInputStream(Path.of("src/main/resources/rewards.yml"))) {
                return new RewardsParserYamlImpl().parse(input);
            }
        }, new RewardDefinitionValidator(TestRewardItemTypeCatalog.vanilla()), new RewardItemMapper());

        // Ids used by the bundled quests and by older quest files must stay available.
        assertThat(source.getAll()).containsKeys(
                "bread", "fish", "steak", "iron_ingot", "emerald", "diamond", "excalibur");
        assertThat(source.getAll()).hasSizeGreaterThan(50);
        assertThat(source.getAll().get("excalibur").displayName()).contains("Excalibur");
        assertThat(source.getAll().get("excalibur").enchantments()).hasSize(2);
    }

    @Test
    void vanillaFixture_ShouldKnowRealItemsAndApplyVanillaEnchantmentRules() {
        var catalog = TestRewardItemTypeCatalog.vanilla();

        assertThat(catalog.items()).hasSizeGreaterThan(1000)
                .contains("minecraft:mace", "minecraft:trial_key").doesNotContain("minecraft:air");
        assertThat(catalog.enchantableItems()).hasSizeGreaterThan(35).containsKey("minecraft:density");
        assertThat(catalog.canEnchant(new ItemKey("minecraft:mace"), "minecraft:density")).isTrue();
        assertThat(catalog.canEnchant(new ItemKey("minecraft:diamond_axe"), "minecraft:sharpness")).isTrue();
        assertThat(catalog.canEnchant(new ItemKey("minecraft:bow"), "minecraft:sharpness")).isFalse();
        assertThat(catalog.canEnchant(new ItemKey("minecraft:iron_pickaxe"), "minecraft:sweeping_edge")).isFalse();
    }
}
