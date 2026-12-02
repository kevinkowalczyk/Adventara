package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition;

import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.parser.RewardsParserYamlImpl;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

final class RewardDefinitionTestSupport {

    private RewardDefinitionTestSupport() {
    }

    static RewardFileConfig parse(String yaml) {
        return new RewardsParserYamlImpl().parse(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }
}
