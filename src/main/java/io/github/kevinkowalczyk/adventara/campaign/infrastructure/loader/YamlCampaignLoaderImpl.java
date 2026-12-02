package io.github.kevinkowalczyk.adventara.campaign.infrastructure.loader;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.exceptions.CampaignParseException;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.parser.CampaignParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Loads YAML files from the plugin's {@code campaigns} directory. Files are
 * processed in a stable order; a malformed definition is logged and skipped
 * so that other campaign files remain usable.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class YamlCampaignLoaderImpl implements CampaignLoader {

    private final CampaignParser campaignParser;
    private final Path dataFolderPath;

    @Override
    public List<Campaign> loadAll(List<String> resourceNames) throws IOException {
        List<Campaign> campaigns = new ArrayList<>();

        for (String resourceName : resourceNames.stream().sorted(Comparator.naturalOrder()).toList()) {
            if (!isYaml(resourceName)) {
                continue;
            }

            Path file = dataFolderPath.resolve("campaigns").resolve(resourceName);
            try (InputStream inputStream = Files.newInputStream(file)) {
                Campaign campaign = campaignParser.parse(inputStream);
                if (campaign != null) {
                    campaigns.add(campaign);
                }
            } catch (CampaignParseException exception) {
                log.error("Failed to parse campaign from {}", resourceName, exception);
            }
        }

        return List.copyOf(campaigns);
    }

    /** Returns whether a configured resource name has a supported YAML extension. */
    private boolean isYaml(String resourceName) {
        return resourceName.endsWith(".yml") || resourceName.endsWith(".yaml");
    }
}
