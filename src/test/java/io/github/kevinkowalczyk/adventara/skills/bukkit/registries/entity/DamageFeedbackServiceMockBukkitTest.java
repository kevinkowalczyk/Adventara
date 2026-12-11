package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.model.DamageContext;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.Random;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.TextDisplay;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class DamageFeedbackServiceMockBukkitTest extends MockBukkitTestBase {

    private static final long RANDOM_SEED = 5721L;

    @Test
    @Disabled("MockBukkit: DisplayMock.setBillboard() is not implemented.")
    void damageIndicatorUsesSeededOffsetsAndIsRemovedAfterTwentyTicks() {
        // Arrange
        var world = server.addSimpleWorld("feedback-world");
        world.loadChunk(0, 0);
        var attacker = server.addPlayer("Attacker");
        var target = world.spawnEntity(new Location(world, 4, 65, 4), EntityType.ZOMBIE);
        Location targetLocation = target.getLocation();
        var context = new DamageContext(attacker, target, 7.5);
        Random random = new Random(RANDOM_SEED);
        Random expectedRandom = new Random(RANDOM_SEED);

        double offsetX = expectedRandom.nextDouble(-0.5, 0.5);
        double offsetY = expectedRandom.nextDouble(0.8, 1.4);
        double offsetZ = expectedRandom.nextDouble(-0.5, 0.5);
        DamageFeedbackService feedback = new DamageFeedbackService(
                plugin, (origin, bound) -> random.nextDouble(origin, bound));

        // Act
        feedback.damage(context);

        // Assert
        var indicators = world.getEntities().stream()
                .filter(TextDisplay.class::isInstance).map(TextDisplay.class::cast).toList();
        assertThat(indicators).hasSize(1);
        TextDisplay indicator = indicators.getFirst();
        assertThat(PlainTextComponentSerializer.plainText().serialize(indicator.text()))
                .isEqualTo("-7.5");
        assertThat(indicator.getLocation().getX())
                .isCloseTo(targetLocation.getX() + offsetX, within(1.0e-9));
        assertThat(indicator.getLocation().getY())
                .isCloseTo(targetLocation.getY() + offsetY, within(1.0e-9));
        assertThat(indicator.getLocation().getZ())
                .isCloseTo(targetLocation.getZ() + offsetZ, within(1.0e-9));

        // Act
        server.getScheduler().performTicks(19);

        // Assert
        assertThat(world.getEntities()).contains(indicator);

        // Act
        server.getScheduler().performTicks(1);

        // Assert
        assertThat(world.getEntities()).doesNotContain(indicator);
    }
}
