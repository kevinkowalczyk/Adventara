package de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.parser.RewardsParserYamlImpl;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.registry.InMemoryRewardItemDefinitionSource;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import de.htwsaar.stl.adventara.testsupport.TestRewardItemTypeCatalog;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class BundledRewardsTest {

    @Test
    void bundledRewards_ShouldBeValidAndCoverTheFormerBuiltInItems() {
        var source = new InMemoryRewardItemDefinitionSource(() -> {
            try (InputStream input = Files.newInputStream(Path.of("src/main/resources/rewards.yml"))) {
                return new RewardsParserYamlImpl().parse(input);
            }
        }, new RewardDefinitionValidator(TestRewardItemTypeCatalog.vanilla()), new RewardItemMapper());

        assertThat(source.getAll()).containsOnlyKeys(
                "bread", "fish", "steak", "iron_ingot", "emerald", "diamond", "excalibur");
        assertThat(source.getAll().get("excalibur").displayName()).contains("Excalibur");
        assertThat(source.getAll().get("excalibur").enchantments()).hasSize(2);
    }
}
