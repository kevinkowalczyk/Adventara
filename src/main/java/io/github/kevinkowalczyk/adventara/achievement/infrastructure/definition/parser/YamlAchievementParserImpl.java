package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementDefinitionConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementRequirementConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.exception.AchievementParseException;
import java.io.InputStream;
import java.math.BigInteger;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.TypeDescription;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.Tag;

@Component
public class YamlAchievementParserImpl implements AchievementParser {
    @Override
    public AchievementFileConfig parse(InputStream inputStream) {
        Objects.requireNonNull(inputStream, "inputStream");
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        Constructor constructor = new Constructor(AchievementFileConfig.class, options) {
            @Override
            protected Object constructObject(Node node) {
                if ((node.getType() == AchievementFileConfig.class
                        || node.getType() == AchievementDefinitionConfig.class
                        || node.getType() == AchievementRequirementConfig.class)
                        && !(node instanceof MappingNode) && !Tag.NULL.equals(node.getTag())) {
                    throw new IllegalArgumentException("Expected a mapping at "
                            + node.getStartMark());
                }
                if (node.getType() == Integer.class && node instanceof ScalarNode scalar
                        && !Tag.INT.equals(scalar.getTag()) && !Tag.NULL.equals(scalar.getTag())) {
                    throw new IllegalArgumentException("Expected an integer at "
                            + scalar.getStartMark());
                }
                // SnakeYAML narrows numeric scalars when binding Integer bean fields.
                // Check the original integer first so overflow cannot become a valid threshold.
                if (node.getType() == Integer.class && Tag.INT.equals(node.getTag())) {
                    Object number = yamlConstructors.get(Tag.INT).construct(node);
                    new BigInteger(number.toString()).intValueExact();
                }
                return super.constructObject(node);
            }
        };
        TypeDescription file = new TypeDescription(AchievementFileConfig.class);
        file.addPropertyParameters("achievements", String.class, AchievementDefinitionConfig.class);
        constructor.addTypeDescription(file);
        TypeDescription definition = new TypeDescription(AchievementDefinitionConfig.class);
        definition.substituteProperty("sort-order", Integer.class, "getSortOrder", "setSortOrder");
        definition.addPropertyParameters("prerequisites", String.class);
        constructor.addTypeDescription(definition);
        constructor.addTypeDescription(new TypeDescription(AchievementRequirementConfig.class));
        try {
            AchievementFileConfig config = new Yaml(constructor).load(inputStream);
            if (config == null) {
                config = new AchievementFileConfig();
                config.setAchievements(Map.of());
            }
            return config;
        } catch (RuntimeException exception) {
            throw new AchievementParseException("Could not parse achievements.yml: "
                    + exception.getMessage(), exception);
        }
    }
}
