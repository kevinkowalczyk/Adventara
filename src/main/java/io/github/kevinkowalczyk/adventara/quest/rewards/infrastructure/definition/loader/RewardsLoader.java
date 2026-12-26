package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import java.io.IOException;

public interface RewardsLoader {

    /** @return the raw content of the operator's {@code rewards.yml}; without rewards if it is missing or empty */
    RewardFileConfig load() throws IOException;
}
