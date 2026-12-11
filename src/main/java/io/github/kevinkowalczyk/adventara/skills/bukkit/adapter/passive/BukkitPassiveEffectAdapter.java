package io.github.kevinkowalczyk.adventara.skills.bukkit.adapter.passive;

import io.github.kevinkowalczyk.adventara.skills.application.model.PassiveEffectResult;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.PassiveEffectPort;
import io.github.kevinkowalczyk.adventara.skills.bukkit.passive.AbilityEffectRegistry;
import io.github.kevinkowalczyk.adventara.skills.bukkit.passive.effects.AbilityEffect;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Component;

/** Applies passive effects in the owning player's entity context. */
@Slf4j
@Component
@RequiredArgsConstructor
public class BukkitPassiveEffectAdapter implements PassiveEffectPort {

    private final AbilityEffectRegistry effectRegistry;
    private final JavaPlugin plugin;

    @Override
    public CompletionStage<PassiveEffectResult> apply(
            UUID playerId,
            AbilityType ability,
            AbilityValue value
    ) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(ability, "ability");
        Objects.requireNonNull(value, "value");
        var effect = effectRegistry.getEffect(ability);
        if (effect.isEmpty()) {
            return CompletableFuture.completedStage(PassiveEffectResult.unsupported());
        }

        Player player = Bukkit.getPlayer(playerId);
        if (player == null) {
            return CompletableFuture.completedStage(PassiveEffectResult.playerUnavailable());
        }

        CompletableFuture<PassiveEffectResult> result = new CompletableFuture<>();
        Runnable applyOnOwner = () -> applyOnOwner(playerId, player, effect.orElseThrow(), value, result);
        Runnable retired = () -> result.completeAsync(PassiveEffectResult::playerUnavailable);
        try {
            boolean accepted = player.getScheduler().execute(plugin, applyOnOwner, retired, 1L);
            if (!accepted) {
                result.complete(PassiveEffectResult.playerUnavailable());
            }
        } catch (RuntimeException failure) {
            log.error("Could not schedule passive effect {} for player {}", ability, playerId, failure);
            result.complete(PassiveEffectResult.failed(failureDetail(failure)));
        }
        return result.minimalCompletionStage();
    }

    /** Rechecks the scheduled player instance and replaces effect state only in its owning context. */
    private void applyOnOwner(
            UUID playerId,
            Player player,
            AbilityEffect effect,
            AbilityValue value,
            CompletableFuture<PassiveEffectResult> result
    ) {
        try {
            if (!player.isOnline()
                    || Bukkit.getPlayer(playerId) != player) {
                result.complete(PassiveEffectResult.playerUnavailable());
                return;
            }

            if (!Bukkit.isOwnedByCurrentRegion(player)) {
                result.complete(PassiveEffectResult.failed("Scheduler does not own the player context"));
                return;
            }
            if (effect.apply(player, value)) {
                result.complete(PassiveEffectResult.applied());
            } else {
                result.complete(PassiveEffectResult.failed(
                        "Required player attribute is unavailable"));
            }
        } catch (RuntimeException failure) {
            log.error("Could not apply passive effect to player {}", playerId, failure);
            result.complete(PassiveEffectResult.failed(failureDetail(failure)));
        }
    }

    /** Retains a diagnostic for scheduler and effect errors without retrying their side effects. */
    private static String failureDetail(RuntimeException failure) {
        String message = failure.getMessage();
        return message == null ? failure.getClass().getSimpleName() : message;
    }
}
