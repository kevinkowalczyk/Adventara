package io.github.kevinkowalczyk.adventara.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class BukkitWorldCatalogMockBukkitTest extends MockBukkitTestBase {

    private final BukkitWorldCatalog catalog = new BukkitWorldCatalog();

    @Nested
    class LoadedWorldNames {

        @Test
        void returnsExactNamesOfLoadedWorlds() {
            // Arrange
            server.addSimpleWorld("world");
            server.addSimpleWorld("QuestWorld");

            // Act
            Set<String> names = catalog.loadedWorldNames();

            // Assert
            assertThat(names).contains("world", "QuestWorld").doesNotContain("questworld");
        }
    }
}
