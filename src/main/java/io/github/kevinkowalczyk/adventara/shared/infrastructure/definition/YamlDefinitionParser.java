package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.introspector.Property;
import org.yaml.snakeyaml.introspector.PropertyUtils;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.Tag;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Binds one YAML document to a mutable configuration class. All definition files share these rules:
 *
 * <ul>
 *     <li>property names may be written in kebab case ({@code final-quest}) or camel case ({@code finalQuest});</li>
 *     <li>duplicate keys and unknown properties are rejected;</li>
 *     <li>a configuration object must be a mapping;</li>
 *     <li>an integer property must be an unquoted integer within the {@code int} range.</li>
 * </ul>
 *
 * <p>Whether the values make sense is not checked here; that is the job of the feature's validator.
 * Instances are thread-safe.</p>
 *
 * @param <T> configuration class of the whole document
 */
public final class YamlDefinitionParser<T> {

    private final Class<T> type;
    private final String description;

    /**
     * @param type configuration class with a no-argument constructor and setters
     * @param description what is parsed, for error messages, e.g. {@code quest} or {@code rewards.yml}
     */
    public YamlDefinitionParser(Class<T> type, String description) {
        this.type = Objects.requireNonNull(type, "type");
        this.description = Objects.requireNonNull(description, "description");
    }

    /**
     * Like {@link #parse(InputStream)}, but reports a rejected document of a former format as such.
     *
     * @param formerFormat found somewhere in a document of the former format and nowhere in a current one
     * @param hint what to tell whoever wrote such a document
     * @throws FormerFormatException if the rejected document is written in the former format
     */
    public Optional<T> parse(InputStream inputStream, Pattern formerFormat, String hint) {
        Objects.requireNonNull(inputStream, "inputStream");
        byte[] content;
        try {
            content = inputStream.readAllBytes();
        } catch (IOException exception) {
            throw new DefinitionParseException("Could not read " + description, exception);
        }
        try {
            return parse(new ByteArrayInputStream(content));
        } catch (DefinitionParseException exception) {
            if (formerFormat.matcher(new String(content, StandardCharsets.UTF_8)).find()) {
                throw new FormerFormatException(hint, exception);
            }
            throw exception;
        }
    }

    /**
     * Reads the document without closing the stream.
     *
     * @return the bound configuration, or empty for an empty document
     * @throws DefinitionParseException if the YAML is malformed or breaks one of the rules above
     */
    public Optional<T> parse(InputStream inputStream) {
        Objects.requireNonNull(inputStream, "inputStream");
        try {
            // SnakeYAML keeps parsing state in the instance, so every document gets its own.
            return Optional.ofNullable(createYaml().loadAs(inputStream, type));
        } catch (RuntimeException exception) {
            throw new DefinitionParseException(
                    "Could not parse " + description + ": " + exception.getMessage(), exception);
        }
    }

    private Yaml createYaml() {
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        Constructor constructor = new StrictConstructor(type, options);
        constructor.setPropertyUtils(new KebabCasePropertyUtils());
        return new Yaml(constructor);
    }

    /** Rejects shapes and numbers that SnakeYAML would otherwise convert silently. */
    private static final class StrictConstructor extends Constructor {

        private StrictConstructor(Class<?> type, LoaderOptions options) {
            super(type, options);
        }

        @Override
        protected Object constructObject(Node node) {
            requireMapping(node);
            requireInteger(node);
            return super.constructObject(node);
        }

        /** Without this check an empty list in place of an object would become an empty object. */
        private static void requireMapping(Node node) {
            if (isConfigurationClass(node.getType()) && !(node instanceof MappingNode)
                    && !Tag.NULL.equals(node.getTag())) {
                throw new IllegalArgumentException("Expected a mapping at " + node.getStartMark());
            }
        }

        private void requireInteger(Node node) {
            if (node.getType() != Integer.class && node.getType() != int.class) {
                return;
            }
            if (Tag.INT.equals(node.getTag())) {
                // SnakeYAML narrows large numbers to int; check the original value first.
                Object number = yamlConstructors.get(Tag.INT).construct(node);
                new BigInteger(number.toString()).intValueExact();
            } else if (node instanceof ScalarNode && !Tag.NULL.equals(node.getTag())) {
                throw new IllegalArgumentException("Expected an integer at " + node.getStartMark());
            }
        }

        private static boolean isConfigurationClass(Class<?> type) {
            return !type.isPrimitive() && !type.isArray() && !type.isEnum() && !type.getName().startsWith("java.");
        }
    }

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
                } else {
                    result.append(capitalizeNext ? Character.toUpperCase(character) : character);
                    capitalizeNext = false;
                }
            }
            return result.toString();
        }
    }
}
