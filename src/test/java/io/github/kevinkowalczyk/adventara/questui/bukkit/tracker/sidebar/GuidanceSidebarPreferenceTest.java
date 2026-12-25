package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class GuidanceSidebarPreferenceTest {

    @Nested
    class IsEnabledValue {

        @Test
        void missingPreferenceDefaultsToEnabled() {
            // Act
            boolean enabled = GuidanceSidebarPreference.isEnabledValue(null);

            // Assert
            assertThat(enabled).isTrue();
        }

        @Test
        void storedZeroDisablesTheSidebar() {
            // Act
            boolean enabled = GuidanceSidebarPreference.isEnabledValue((byte) 0);

            // Assert
            assertThat(enabled).isFalse();
        }

        @Test
        void storedOneEnablesTheSidebar() {
            // Act
            boolean enabled = GuidanceSidebarPreference.isEnabledValue((byte) 1);

            // Assert
            assertThat(enabled).isTrue();
        }
    }
}
