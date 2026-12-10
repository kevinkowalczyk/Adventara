package io.github.kevinkowalczyk.adventara.skills.application.port.outbound;

import io.github.kevinkowalczyk.adventara.skills.application.model.PassiveEffectResult;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

/** Applies desired passive state through one platform adapter for all registered effects. */
public interface PassiveEffectPort {

    /**
     * Replaces the adapter-owned value for an ability; it does not add an incremental bonus.
     * Repeating the same request must leave the same desired effect state without stacked
     * modifiers. Health replaces its base value with 20 times this multiplier; attack damage
     * replaces its base with 1 times this multiplier. Existing external base changes are
     * overwritten as before; unrelated attribute modifiers are left intact.
     * Unselected abilities are untouched, including when no definition is applicable.
     *
     * <p>May be called from any thread. The adapter schedules all player/attribute mutations
     * in the receiving player's owning scheduler and reports actual execution or retirement.
     * The result must not report success merely because a task was accepted. No automatic
     * retry or offline queue is promised. Completion callbacks must not assume a player context.
     *
     * @param playerId non-null UUID of the recipient
     * @param ability non-null identity of the ability whose desired value is assigned
     * @param value non-null selected domain value, using the existing configured balance
     * @return stage reporting applied, unavailable, unsupported or failed; missing attributes
     *         count as failed application, not success
     */
    CompletionStage<PassiveEffectResult> apply(UUID playerId, AbilityType ability, AbilityValue value);
}
