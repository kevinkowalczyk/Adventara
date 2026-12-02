package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardItemConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardItemEnchantmentConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.exception.RewardParseException;
import java.io.InputStream;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.TypeDescription;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;

@Component
public class RewardsParserYamlImpl implements RewardsParser {

    private final Yaml yaml = createYaml();

    // SnakeYAML keeps mutable parsing state; serialize access to the shared parser instance.
    @Override
    public synchronized RewardFileConfig parse(InputStream inputStream) {
        Objects.requireNonNull(inputStream, "inputStream");
        try {
            RewardFileConfig config = yaml.loadAs(inputStream, RewardFileConfig.class);
            return config == null ? new RewardFileConfig() : config;
        } catch (RuntimeException exception) {
            throw new RewardParseException("Could not parse rewards: " + exception.getMessage(), exception);
        }
    }

    private static Yaml createYaml() {
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        Constructor constructor = new Constructor(RewardFileConfig.class, options);

        TypeDescription file = new TypeDescription(RewardFileConfig.class);
        file.addPropertyParameters("rewards", String.class, RewardItemConfig.class);
        constructor.addTypeDescription(file);

        TypeDescription item = new TypeDescription(RewardItemConfig.class);
        item.addPropertyParameters("enchantments", RewardItemEnchantmentConfig.class);
        constructor.addTypeDescription(item);
        return new Yaml(constructor);
    }
}
