package de.htwsaar.stl.adventara.skills.bukkit.progressbar;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.bukkit.coalescing.PlayerTaskCoalescer;
import de.htwsaar.stl.adventara.skills.domain.events.ExperienceGainEvent;
import de.htwsaar.stl.adventara.skills.domain.experience.Experience;
import de.htwsaar.stl.adventara.skills.domain.model.LevelUpResult;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.model.XpSource;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class BossBarTrackerMockBukkitTest extends MockBukkitTestBase {

    @Test
    void experienceGainCreatesAndEventuallyHidesPlayerBossbar() {
        var player = server.addPlayer("Miner");
        BossBarTracker tracker = new BossBarTracker(new PlayerTaskCoalescer(plugin), plugin);
        ExperienceGainEvent event = event(player.getUniqueId(), SkillType.MINING, 250,
                new LevelUpResult(0, 3, Experience.fromWholeXp(25),
                        Experience.fromWholeXp(100)));

        tracker.queueUpdate(player, event);
        server.getScheduler().performTicks(2);

        assertThat(player.getBossBars()).hasSize(1);
        BossBar bossBar = player.getBossBars().iterator().next();
        assertThat(bossBar.progress()).isEqualTo(0.25f);
        assertThat(plain(bossBar.name())).contains("MINING", "Lvl 3", "25/100");
        server.getScheduler().performTicks(60);
        assertThat(player.getBossBars()).isEmpty();
    }

    @Test
    void coalescedUpdatesRenderTheLatestPendingExperienceEvent() {
        var player = server.addPlayer("RapidMiner");
        BossBarTracker tracker = new BossBarTracker(new PlayerTaskCoalescer(plugin), plugin);
        ExperienceGainEvent first = event(player.getUniqueId(), SkillType.MINING, 100,
                new LevelUpResult(1, 2, Experience.fromWholeXp(10),
                        Experience.fromWholeXp(100)));
        ExperienceGainEvent latest = event(player.getUniqueId(), SkillType.COMBAT, 400,
                new LevelUpResult(8, 9, Experience.fromWholeXp(80),
                        Experience.fromWholeXp(100)));

        tracker.queueUpdate(player, first);
        tracker.queueUpdate(player, latest);
        server.getScheduler().performTicks(2);

        assertThat(player.getBossBars()).hasSize(1);
        BossBar bossBar = player.getBossBars().iterator().next();
        assertThat(plain(bossBar.name())).contains("COMBAT", "Lvl 9", "80/100");
        assertThat(bossBar.progress()).isEqualTo(0.8f);
        assertThat(bossBar.color()).isEqualTo(BossBar.Color.RED);
    }

    private static ExperienceGainEvent event(java.util.UUID player, SkillType skill, int amount,
            LevelUpResult result) {
        return new ExperienceGainEvent(player, amount, skill, XpSource.BLOCK_BREAK, result);
    }

    private static String plain(net.kyori.adventure.text.Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }
}
