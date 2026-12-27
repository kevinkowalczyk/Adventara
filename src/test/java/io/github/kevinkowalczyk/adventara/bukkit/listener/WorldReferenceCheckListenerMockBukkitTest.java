package io.github.kevinkowalczyk.adventara.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import io.github.kevinkowalczyk.adventara.bukkit.adapter.BukkitWorldCatalog;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.WorldReference;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.WorldReferenceChecker;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.WorldReferenceSource;
import io.github.kevinkowalczyk.adventara.testsupport.LogEvents;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import org.bukkit.event.server.ServerLoadEvent;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorldReferenceCheckListenerMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class OnServerLoad {

        @Test
        void warnsOnlyWhenServerLoadEventFiresAndKeepsPluginEnabled() throws Throwable {
            // Arrange
            server.addSimpleWorld("world");
            WorldReferenceSource source = () -> List.of(
                    WorldReference.inFile("areas.yml", "areas.north_road.world", "wrold"));
            WorldReferenceChecker checker = new WorldReferenceChecker(new BukkitWorldCatalog(), List.of(source));
            WorldReferenceCheckListener listener = new WorldReferenceCheckListener(checker);

            // Act
            List<ILoggingEvent> beforeLoad = LogEvents.during(
                    WorldReferenceChecker.class.getName(),
                    () -> server.getPluginManager().registerEvents(listener, plugin));
            List<ILoggingEvent> onLoad = LogEvents.during(
                    WorldReferenceChecker.class.getName(),
                    () -> server.getPluginManager().callEvent(new ServerLoadEvent(ServerLoadEvent.LoadType.STARTUP)));

            // Assert
            assertThat(beforeLoad).isEmpty();
            assertThat(onLoad).hasSize(1);
            assertThat(onLoad.getFirst().getLevel()).isEqualTo(Level.WARN);
            assertThat(onLoad.getFirst().getFormattedMessage()).isEqualTo("""
                    Worlds that are not loaded (loaded: world):
                    areas.yml: 'areas.north_road.world' is not loaded: wrold""");
            assertThat(plugin.isEnabled()).isTrue();
        }

        @Test
        void doesNotWarnAboutAWorldLoadedBeforeServerLoadEvent() throws Throwable {
            // Arrange
            WorldReferenceSource source = () -> List.of(
                    WorldReference.inDefinition("npcs.yml", "miner", "world", "multiverse_world"));
            WorldReferenceChecker checker = new WorldReferenceChecker(new BukkitWorldCatalog(), List.of(source));
            WorldReferenceCheckListener listener = new WorldReferenceCheckListener(checker);
            server.getPluginManager().registerEvents(listener, plugin);
            server.addSimpleWorld("multiverse_world");

            // Act
            List<ILoggingEvent> events = LogEvents.during(
                    WorldReferenceChecker.class.getName(),
                    () -> server.getPluginManager().callEvent(new ServerLoadEvent(ServerLoadEvent.LoadType.STARTUP)));

            // Assert
            assertThat(events).isEmpty();
            assertThat(plugin.isEnabled()).isTrue();
        }
    }
}
