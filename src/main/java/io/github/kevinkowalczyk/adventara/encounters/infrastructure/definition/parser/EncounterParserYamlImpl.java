package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.CenterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EnemyConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.SpawnConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.WaveConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.exception.EncounterParseException;
import java.io.InputStream;
import java.math.BigInteger;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.TypeDescription;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.introspector.Property;
import org.yaml.snakeyaml.introspector.PropertyUtils;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.Tag;

/** Parses raw encounter definitions, translating kebab-case YAML properties to bean fields. */
@Component
public class EncounterParserYamlImpl implements EncounterParser {
    private final Yaml yaml = createYaml();

    // SnakeYAML keeps mutable parsing state; serialize access to the shared parser instance.
    @Override
    public synchronized EncounterConfig parse(InputStream inputStream) {
        Objects.requireNonNull(inputStream, "inputStream");
        try {
            return yaml.loadAs(inputStream, EncounterConfig.class);
        } catch (RuntimeException exception) {
            throw new EncounterParseException("Could not parse encounter: "
                    + exception.getMessage(), exception);
        }
    }

    private static Yaml createYaml() {
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        Constructor constructor = new EncounterConstructor(options);
        constructor.setPropertyUtils(new KebabCasePropertyUtils());
        registerCollectionTypes(constructor);
        return new Yaml(constructor);
    }

    private static void registerCollectionTypes(Constructor constructor) {
        TypeDescription encounter = new TypeDescription(EncounterConfig.class);
        encounter.addPropertyParameters("waves", WaveConfig.class);
        constructor.addTypeDescription(encounter);

        TypeDescription wave = new TypeDescription(WaveConfig.class);
        wave.addPropertyParameters("enemies", EnemyConfig.class);
        constructor.addTypeDescription(wave);
    }

    /** Rejects shapes and scalar conversions that would lose the original YAML value. */
    private static final class EncounterConstructor extends Constructor {
        private static final Set<Class<?>> CONFIG_TYPES = Set.of(EncounterConfig.class,
                SpawnConfig.class, CenterConfig.class, WaveConfig.class, EnemyConfig.class);

        private EncounterConstructor(LoaderOptions options) {
            super(EncounterConfig.class, options);
        }

        @Override
        protected Object constructObject(Node node) {
            validateMapping(node);
            validateInteger(node);
            return super.constructObject(node);
        }

        private static void validateMapping(Node node) {
            if (CONFIG_TYPES.contains(node.getType()) && !(node instanceof MappingNode)
                    && !Tag.NULL.equals(node.getTag())) {
                throw new IllegalArgumentException("Expected a mapping at " + node.getStartMark());
            }
        }

        private void validateInteger(Node node) {
            if (node.getType() != Integer.class) {
                return;
            }
            if (node instanceof ScalarNode && !Tag.INT.equals(node.getTag())
                    && !Tag.NULL.equals(node.getTag())) {
                throw new IllegalArgumentException("Expected an integer at " + node.getStartMark());
            }
            if (Tag.INT.equals(node.getTag())) {
                // Check before SnakeYAML narrows the original scalar to an Integer bean field.
                Object number = yamlConstructors.get(Tag.INT).construct(node);
                new BigInteger(number.toString()).intValueExact();
            }
        }
    }

    /** Resolves properties such as timeout-seconds to their camel-case Java bean names. */
    private static final class KebabCasePropertyUtils extends PropertyUtils {
        @Override
        public Property getProperty(Class<?> type, String name) {
            return super.getProperty(type, toCamelCase(name));
        }

        private static String toCamelCase(String name) {
            StringBuilder result = new StringBuilder(name.length());
            boolean capitalizeNext = false;

            for (char character : name.toCharArray()) {
                if (character == '-') {
                    capitalizeNext = true;
                } else if (capitalizeNext) {
                    result.append(Character.toUpperCase(character));
                    capitalizeNext = false;
                } else {
                    result.append(character);
                }
            }
            return result.toString();
        }
    }
}
