package io.github.kevinkowalczyk.adventara.skills.bukkit.adapter.passive;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.skills.application.model.PassiveEffectStatus;
import io.github.kevinkowalczyk.adventara.skills.bukkit.passive.AbilityEffectRegistry;
import io.github.kevinkowalczyk.adventara.skills.bukkit.passive.effects.AttackDamageEffect;
import io.github.kevinkowalczyk.adventara.skills.bukkit.passive.effects.MaxHealthEffect;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.bukkit.attribute.Attribute;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BukkitPassiveEffectAdapterMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class Apply {

        @Test
        void replacesRealPlayerAttributesIdempotentlyAndRunsInThePlayerScheduler()
                throws Exception {
            // Arrange
            var player = server.addPlayer("EffectPlayer");
            // Paper players expose this attribute; MockBukkit requires explicit registration.
            player.registerAttribute(Attribute.ATTACK_DAMAGE);
            var registry = new AbilityEffectRegistry(
                    List.of(new MaxHealthEffect(), new AttackDamageEffect()));
            var adapter = new BukkitPassiveEffectAdapter(registry, plugin);

            // Act
            var healthResult = adapter.apply(
                    player.getUniqueId(), AbilityType.MAX_HEALTH, new AbilityValue(1.5));
            var damageResult = adapter.apply(
                    player.getUniqueId(), AbilityType.ATTACK_DAMAGE, new AbilityValue(3.0));

            // Assert
            assertThat(healthResult.toCompletableFuture().isDone()).isFalse();
            assertThat(damageResult.toCompletableFuture().isDone()).isFalse();
            assertThat(player.getAttribute(Attribute.MAX_HEALTH).getBaseValue()).isEqualTo(20.0);
            assertThat(player.getAttribute(Attribute.ATTACK_DAMAGE).getBaseValue()).isEqualTo(2.0);

            // Act
            server.getScheduler().performTicks(2);

            // Assert
            assertThat(healthResult.toCompletableFuture().get(1, TimeUnit.SECONDS).status())
                    .isEqualTo(PassiveEffectStatus.APPLIED);
            assertThat(damageResult.toCompletableFuture().get(1, TimeUnit.SECONDS).status())
                    .isEqualTo(PassiveEffectStatus.APPLIED);
            assertThat(player.getAttribute(Attribute.MAX_HEALTH).getBaseValue()).isEqualTo(30.0);
            assertThat(player.getAttribute(Attribute.ATTACK_DAMAGE).getBaseValue()).isEqualTo(3.0);

            // Act
            new MaxHealthEffect().apply(player, new AbilityValue(1.5));

            // Assert
            assertThat(player.getAttribute(Attribute.MAX_HEALTH).getBaseValue()).isEqualTo(30.0);

            // Act
            new AttackDamageEffect().apply(player, new AbilityValue(3.0));

            // Assert
            assertThat(player.getAttribute(Attribute.ATTACK_DAMAGE).getBaseValue()).isEqualTo(3.0);

            // Act
            var unsupported = adapter.apply(player.getUniqueId(), AbilityType.CRITICAL_CHANCE,
                    new AbilityValue(1.0)).toCompletableFuture().getNow(null);

            // Assert
            assertThat(unsupported.status()).isEqualTo(PassiveEffectStatus.UNSUPPORTED);
        }

        @Test
        void reportsMissingPlayerAttributesInsteadOfSilentlyClaimingSuccess() {
            // Arrange
            var player = server.addPlayer("UnsupportedAttribute");
            var adapter = new BukkitPassiveEffectAdapter(
                    new AbilityEffectRegistry(List.of(new AttackDamageEffect())), plugin);

            // Act
            var result = adapter.apply(player.getUniqueId(), AbilityType.ATTACK_DAMAGE,
                    new AbilityValue(2.0));
            server.getScheduler().performTicks(2);

            // Assert
            assertThat(result.toCompletableFuture().getNow(null).status())
                    .isEqualTo(PassiveEffectStatus.FAILED);
        }
    }

    @Nested
    class Relog {

        @Test
        void rejectsAStaleScheduledEffectAndGivesTheNewPlayerBothEffects()
                throws Exception {
            // Arrange
            var previousPlayer = server.addPlayer("ReloggingPlayer");
            previousPlayer.registerAttribute(Attribute.ATTACK_DAMAGE);
            var adapter = new BukkitPassiveEffectAdapter(
                    new AbilityEffectRegistry(List.of(new MaxHealthEffect(), new AttackDamageEffect())),
                    plugin);
            var staleResult = adapter.apply(previousPlayer.getUniqueId(), AbilityType.MAX_HEALTH,
                    new AbilityValue(1.5));

            // Act
            boolean disconnected = previousPlayer.disconnect();
            PlayerMock replacement = new PlayerMock(server, previousPlayer.getName(),
                    previousPlayer.getUniqueId());
            replacement.registerAttribute(Attribute.ATTACK_DAMAGE);
            server.addPlayer(replacement);
            server.getScheduler().performTicks(2);

            // Assert
            assertThat(disconnected).isTrue();
            assertThat(server.getPlayer(previousPlayer.getUniqueId())).isSameAs(replacement);
            assertThat(staleResult.toCompletableFuture().get(1, TimeUnit.SECONDS).status())
                    .isEqualTo(PassiveEffectStatus.PLAYER_UNAVAILABLE);

            // Act
            var healthResult = adapter.apply(replacement.getUniqueId(), AbilityType.MAX_HEALTH,
                    new AbilityValue(1.5));
            var damageResult = adapter.apply(replacement.getUniqueId(), AbilityType.ATTACK_DAMAGE,
                    new AbilityValue(3.0));
            server.getScheduler().performTicks(2);

            // Assert
            assertThat(healthResult.toCompletableFuture().getNow(null).status())
                    .isEqualTo(PassiveEffectStatus.APPLIED);
            assertThat(damageResult.toCompletableFuture().getNow(null).status())
                    .isEqualTo(PassiveEffectStatus.APPLIED);
            assertThat(replacement.getAttribute(Attribute.MAX_HEALTH).getBaseValue()).isEqualTo(30.0);
            assertThat(replacement.getAttribute(Attribute.ATTACK_DAMAGE).getBaseValue()).isEqualTo(3.0);
        }
    }
}
