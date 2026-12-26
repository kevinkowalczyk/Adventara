package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.parser.CampaignParser;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionDirectory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Loads YAML files from the plugin's {@code campaigns} directory in file name order. */
@Component
public class YamlCampaignLoaderImpl implements CampaignLoader {

    private final CampaignParser campaignParser;
    private final YamlDefinitionDirectory directory;

    public YamlCampaignLoaderImpl(CampaignParser campaignParser, Path dataFolderPath) {
        this.campaignParser = campaignParser;
        this.directory = new YamlDefinitionDirectory(dataFolderPath.resolve("campaigns"));
    }

    @Override
    public List<CampaignConfig> loadAll(List<String> resourceNames) throws IOException {
        return directory.loadAll(resourceNames.stream().sorted().toList(), campaignParser::parse);
    }
}
