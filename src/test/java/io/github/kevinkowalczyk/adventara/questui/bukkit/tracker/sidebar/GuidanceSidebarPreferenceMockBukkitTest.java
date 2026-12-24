package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.events.tracking.GuidanceSidebarPreferenceChangedEvent;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;

class GuidanceSidebarPreferenceMockBukkitTest extends MockBukkitTestBase {

    @Test
    void defaultIsEnabledAndOnlyTransitionsWriteAndPublish() {
        // Arrange
        var player = server.addPlayer();
        var events = new RecordingDomainEventPublisher();
        var preference = new GuidanceSidebarPreference(events);
        var key = new NamespacedKey("adventara", GuidanceSidebarPreference.KEY);

        // Act
        boolean defaultEnabled = preference.enabled(player);
        preference.setEnabled(player, true);

        // Assert
        assertThat(defaultEnabled).isTrue();
        assertThat(player.getPersistentDataContainer().has(key)).isFalse();
        assertThat(events.events()).isEmpty();

        // Act
        preference.setEnabled(player, false);
        preference.setEnabled(player, false);

        // Assert
        assertThat(preference.enabled(player)).isFalse();
        assertThat(player.getPersistentDataContainer().get(key, PersistentDataType.BYTE))
                .isEqualTo((byte) 0);
        assertThat(events.events()).containsExactly(
                new GuidanceSidebarPreferenceChangedEvent(player.getUniqueId()));

        // Act
        preference.setEnabled(player, true);
        preference.setEnabled(player, true);

        // Assert
        assertThat(preference.enabled(player)).isTrue();
        assertThat(player.getPersistentDataContainer().get(key, PersistentDataType.BYTE))
                .isEqualTo((byte) 1);
        assertThat(events.events()).hasSize(2);
    }
}
