package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config;

import java.util.Map;
import lombok.Getter;
import lombok.Setter;

/** Raw content of {@code rewards.yml}: reward items keyed by their reference id. */
@Getter @Setter
public class RewardFileConfig {

    private Map<String, RewardItemConfig> rewards;

}
