package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config;

import lombok.Getter;
import lombok.Setter;

/**
 * Raw reward fields read from YAML before validation. The name is a built-in reward such as
 * {@code MONEY} or the id of an item in {@code rewards.yml}, both in any case.
 */
@Getter @Setter
public class RewardConfig {
    private String name;
    private int amount = 1;
}
