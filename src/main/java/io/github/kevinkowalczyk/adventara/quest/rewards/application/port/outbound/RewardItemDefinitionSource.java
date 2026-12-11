package io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound;

import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import java.util.Map;

/** The validated reward item definitions loaded from {@code rewards.yml}. */
public interface RewardItemDefinitionSource {

    /** @return immutable definitions keyed by their normalized id */
    Map<String, RewardItem> getAll();
}
