package io.github.kevinkowalczyk.adventara.skills.bukkit.progressbar;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.coalescing.PlayerTaskCoalescer;
import io.github.kevinkowalczyk.adventara.skills.domain.events.ExperienceGainEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.experience.Experience;
import io.github.kevinkowalczyk.adventara.skills.domain.model.LevelUpResult;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * Reference MockBukkit adapter test: the base class starts the global server and holds the
 * MockBukkit resource lock; time advances only through scheduler ticks. See docs/testing.md.
 */
class BossBarTrackerMockBukkitTest extends MockBukkitTestBase {

    private PlayerMock player;
    private BossBarTracker tracker;

    @BeforeEach
    void createTracker() {
        player = server.addPlayer("Miner");
        tracker = new BossBarTracker(new PlayerTaskCoalescer(plugin), plugin);
    }

    @Nested
    class QueueUpdate {

        @Test
        void showsTheSkillProgressOnAPlayerBossbar() {
            // Arrange
            ExperienceGainEvent event = event(SkillType.MINING, 250, new LevelUpResult(0, 3,
                    Experience.fromWholeXp(25), Experience.fromWholeXp(100)));

            // Act
            tracker.queueUpdate(player, event);
            server.getScheduler().performTicks(2);

            // Assert
            assertThat(player.getBossBars()).hasSize(1);
            BossBar bossBar = player.getBossBars().iterator().next();
            assertThat(bossBar.progress()).isEqualTo(0.25f);
            assertThat(plain(bossBar.name())).contains("MINING", "Lvl 3", "25/100");
        }

        @Test
        void hidesTheBossbarAgainAfterItsDisplayTime() {
            // Arrange
            tracker.queueUpdate(player, event(SkillType.MINING, 250, new LevelUpResult(0, 3,
                    Experience.fromWholeXp(25), Experience.fromWholeXp(100))));
            server.getScheduler().performTicks(2);

            // Act
            server.getScheduler().performTicks(60);

            // Assert
            assertThat(player.getBossBars()).isEmpty();
        }

        @Test
        void rendersOnlyTheLatestOfSeveralPendingEvents() {
            // Arrange
            ExperienceGainEvent first = event(SkillType.MINING, 100, new LevelUpResult(1, 2,
                    Experience.fromWholeXp(10), Experience.fromWholeXp(100)));
            ExperienceGainEvent latest = event(SkillType.COMBAT, 400, new LevelUpResult(8, 9,
                    Experience.fromWholeXp(80), Experience.fromWholeXp(100)));

            // Act
            tracker.queueUpdate(player, first);
            tracker.queueUpdate(player, latest);
            server.getScheduler().performTicks(2);

            // Assert
            assertThat(player.getBossBars()).hasSize(1);
            BossBar bossBar = player.getBossBars().iterator().next();
            assertThat(plain(bossBar.name())).contains("COMBAT", "Lvl 9", "80/100");
            assertThat(bossBar.progress()).isEqualTo(0.8f);
            assertThat(bossBar.color()).isEqualTo(BossBar.Color.RED);
        }
    }

    private ExperienceGainEvent event(SkillType skill, int amount, LevelUpResult result) {
        UUID playerId = player.getUniqueId();
        return new ExperienceGainEvent(playerId, amount, skill, XpSource.BLOCK_BREAK, result);
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }
}
