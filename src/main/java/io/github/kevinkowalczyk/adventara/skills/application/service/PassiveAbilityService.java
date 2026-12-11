package io.github.kevinkowalczyk.adventara.skills.application.service;

import io.github.kevinkowalczyk.adventara.skills.application.model.PassiveEffectResult;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.PassiveAbilityUseCase;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.PassiveEffectPort;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.PassiveAbilityUseCase;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinitionIndex;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.springframework.stereotype.Service;

/** Chooses immutable desired values and isolates each platform effect outcome. */
@Service
public class PassiveAbilityService implements PassiveAbilityUseCase {

    private final AbilityDefinitionIndex abilityDefinitions;
    private final PassiveEffectPort passiveEffectPort;

    public PassiveAbilityService(
            List<AbilityDefinition> definitions,
            PassiveEffectPort passiveEffectPort
    ) {
        this.abilityDefinitions = new AbilityDefinitionIndex(definitions);
        this.passiveEffectPort = Objects.requireNonNull(passiveEffectPort, "passiveEffectPort");
    }

    private Map<AbilityType, AbilityValue> selectEffects(SkillType skill, int level) {
        Objects.requireNonNull(skill, "skill");

        Map<AbilityType, AbilityValue> selected = new EnumMap<>(AbilityType.class);
        for (AbilityType abilityType : AbilityType.values()) {
            abilityDefinitions.highestApplicableAbility(skill, abilityType, level)
                    .ifPresent(value -> selected.put(abilityType, value));
        }
        return Collections.unmodifiableMap(selected);
    }

    @Override
    public Map<AbilityType, CompletionStage<PassiveEffectResult>> applyEffects(
            UUID player,
            SkillType skill,
            int level
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");

        Map<AbilityType, CompletionStage<PassiveEffectResult>> outcomes =
                new EnumMap<>(AbilityType.class);
        selectEffects(skill, level).forEach((abilityType, value) ->
                outcomes.put(abilityType, applyEffect(player, abilityType, value)));
        return Collections.unmodifiableMap(outcomes);
    }

    /** Normalizes synchronous, asynchronous and malformed port failures independently per ability. */
    private CompletionStage<PassiveEffectResult> applyEffect(
            UUID player,
            AbilityType abilityType,
            AbilityValue value
    ) {
        try {
            CompletionStage<PassiveEffectResult> outcome =
                    passiveEffectPort.apply(player, abilityType, value);
            if (outcome == null) {
                return failedResult("Passive effect port returned no completion stage");
            }
            return outcome.handle((result, failure) -> {
                if (failure != null) {
                    return PassiveEffectResult.failed(messageFor(failure));
                }
                return Objects.requireNonNullElseGet(result, () -> PassiveEffectResult.failed("Passive effect port returned no result"));
            });
        } catch (RuntimeException failure) {
            return failedResult(messageFor(failure));
        }
    }

    /** Supplies an already completed failure when no asynchronous attempt can be observed. */
    private static CompletionStage<PassiveEffectResult> failedResult(String detail) {
        return CompletableFuture.completedFuture(PassiveEffectResult.failed(detail));
    }

    /** Keeps error details available even when an exception has no diagnostic message. */
    private static String messageFor(Throwable failure) {
        String message = failure.getMessage();
        return message == null || message.isBlank()
                ? failure.getClass().getSimpleName()
                : message;
    }
}
