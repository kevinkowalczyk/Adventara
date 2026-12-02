package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.parser.RewardsParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RewardsLoaderYamlImpl implements RewardsLoader {

    private final RewardsParser parser;
    private final RewardsFile rewardsFile;

    @Override
    public RewardFileConfig load() throws IOException {
        try (InputStream inputStream = Files.newInputStream(rewardsFile.path())) {
            return parser.parse(inputStream);
        }
    }
}
