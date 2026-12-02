package io.github.kevinkowalczyk.adventara.dialogue.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.dialogue.application.model.LockResult;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class BukkitDialogueMovementLockMockBukkitTest extends MockBukkitTestBase {
    @Test
    void lockAppliesMovementEffectsAndUnlockRestoresFoodAndPriorSlowness() {
        var player = server.addPlayer();
        player.setFoodLevel(20);
        player.setVelocity(new Vector(1, 2, 3));
        PotionEffect prior = new PotionEffect(PotionEffectType.SLOWNESS, 400, 2, true, false, false);
        player.addPotionEffect(prior);
        var lock = new BukkitDialogueMovementLock();

        assertThat(lock.lock(player.getUniqueId())).isEqualTo(LockResult.LOCKED);
        assertThat(lock.isLocked(player.getUniqueId())).isTrue();
        assertThat(player.getFoodLevel()).isEqualTo(5);
        assertThat(player.getVelocity()).isEqualTo(new Vector());
        assertThat(player.getPotionEffect(PotionEffectType.SLOWNESS).getAmplifier()).isEqualTo(6);
        assertThat(lock.lock(player.getUniqueId())).isEqualTo(LockResult.LOCKED);

        lock.unlock(player.getUniqueId());

        assertThat(lock.isLocked(player.getUniqueId())).isFalse();
        assertThat(player.getFoodLevel()).isEqualTo(20);
        assertThat(player.getPotionEffect(PotionEffectType.SLOWNESS)).isEqualTo(prior);
        lock.unlock(player.getUniqueId());
        assertThat(player.getFoodLevel()).isEqualTo(20);
    }

    @Test
    void alreadyHungryPlayerKeepsFoodLevelAndUnknownPlayerIsUnavailable() {
        var player = server.addPlayer();
        player.setFoodLevel(3);
        var lock = new BukkitDialogueMovementLock();

        assertThat(lock.lock(player.getUniqueId())).isEqualTo(LockResult.LOCKED);
        assertThat(player.getFoodLevel()).isEqualTo(3);
        lock.releaseAll();
        assertThat(player.getFoodLevel()).isEqualTo(3);
        assertThat(lock.lock(java.util.UUID.randomUUID())).isEqualTo(LockResult.PLAYER_UNAVAILABLE);
    }

    @Test
    void shutdownReleasesEveryActiveLockAndRestoresPlayerState() {
        var first = server.addPlayer("First");
        var second = server.addPlayer("Second");
        first.setFoodLevel(18);
        second.setFoodLevel(12);
        var lock = new BukkitDialogueMovementLock();
        lock.lock(first.getUniqueId());
        lock.lock(second.getUniqueId());

        lock.releaseAll();

        assertThat(lock.isLocked(first.getUniqueId())).isFalse();
        assertThat(lock.isLocked(second.getUniqueId())).isFalse();
        assertThat(first.getFoodLevel()).isEqualTo(18);
        assertThat(second.getFoodLevel()).isEqualTo(12);
        assertThat(first.hasPotionEffect(PotionEffectType.SLOWNESS)).isFalse();
        assertThat(second.hasPotionEffect(PotionEffectType.SLOWNESS)).isFalse();
    }

    @Test
    void playerRidingAnotherEntityIsRefusedAndLeftUntouched() {
        var world = server.addSimpleWorld("lock-world");
        var player = server.addPlayer();
        player.setFoodLevel(20);
        var boat = world.spawnEntity(new org.bukkit.Location(world, 0, 64, 0),
                org.bukkit.entity.EntityType.OAK_BOAT);
        boat.addPassenger(player);
        var lock = new BukkitDialogueMovementLock();

        assertThat(player.isInsideVehicle()).isTrue();
        assertThat(lock.lock(player.getUniqueId())).isEqualTo(LockResult.REFUSED);
        assertThat(lock.isLocked(player.getUniqueId())).isFalse();
        assertThat(player.getFoodLevel()).isEqualTo(20);
        assertThat(player.hasPotionEffect(PotionEffectType.SLOWNESS)).isFalse();
    }
}
