package de.htwsaar.stl.adventara.quest.rewards.application.port;

import de.htwsaar.stl.adventara.quest.rewards.domain.RewardItem;
import java.util.Map;

/** The validated reward item definitions loaded from {@code rewards.yml}. */
public interface RewardItemDefinitionSource {

    /** @return immutable definitions keyed by their normalized id */
    Map<String, RewardItem> getAll();
}
