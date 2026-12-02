package io.github.kevinkowalczyk.adventara.campaign.infrastructure.parser;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.exceptions.CampaignParseException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.introspector.Property;
import org.yaml.snakeyaml.introspector.PropertyUtils;

import java.io.InputStream;
import java.util.Objects;

/**
 * Parses one YAML campaign definition and maps kebab-case YAML properties to
 * the camel-case fields of {@link Campaign}.
 */
@Slf4j
@Component
public class YamlCampaignParserImpl implements CampaignParser {

    private final Yaml yaml = createYaml();

    @Override
    public Campaign parse(InputStream inputStream) {
        try {
            Campaign campaign = yaml.loadAs(
                    Objects.requireNonNull(inputStream, "inputStream"),
                    Campaign.class
            );

            if (campaign == null) {
                throw new CampaignParseException("Campaign definition must not be empty");
            }

            return campaign;
        } catch (YAMLException e) {
            log.error("Campaign couldn't be parsed", e);
            throw new CampaignParseException("Campaign couldn't be parsed", e);
        }
    }

    /** Creates the SnakeYAML parser with the property-name conversion used by campaign files. */
    private static Yaml createYaml() {
        Constructor constructor = new Constructor(Campaign.class, new LoaderOptions());
        constructor.setPropertyUtils(new KebabCasePropertyUtils());
        return new Yaml(constructor);
    }

    /** Resolves YAML property names such as {@code final-quest} to Java bean properties. */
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
