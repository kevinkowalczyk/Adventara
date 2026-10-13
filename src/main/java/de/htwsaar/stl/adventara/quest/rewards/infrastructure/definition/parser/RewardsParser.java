package de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import java.io.InputStream;

public interface RewardsParser {

    /** @return the raw file; an empty file yields a config without rewards */
    RewardFileConfig parse(InputStream inputStream);
}
