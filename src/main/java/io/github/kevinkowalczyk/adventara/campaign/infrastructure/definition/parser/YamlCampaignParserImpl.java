package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionParser;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
public class YamlCampaignParserImpl implements CampaignParser {

    private final YamlDefinitionParser<CampaignConfig> yaml =
            new YamlDefinitionParser<>(CampaignConfig.class, "campaign");

    @Override
    public CampaignConfig parse(InputStream inputStream) {
        return yaml.parse(inputStream).orElse(null);
    }
}
