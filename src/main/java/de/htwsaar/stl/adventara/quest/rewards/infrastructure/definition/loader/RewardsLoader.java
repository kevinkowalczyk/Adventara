package de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.loader;

import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import java.io.IOException;

public interface RewardsLoader {

    /** @return the raw content of the operator's {@code rewards.yml} */
    RewardFileConfig load() throws IOException;
}
