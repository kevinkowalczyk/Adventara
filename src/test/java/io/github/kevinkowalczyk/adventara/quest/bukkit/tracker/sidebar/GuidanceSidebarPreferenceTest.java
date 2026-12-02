package io.github.kevinkowalczyk.adventara.quest.bukkit.tracker.sidebar;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GuidanceSidebarPreferenceTest {

    @Test
    void missingPreferenceDefaultsToEnabled() {
        assertThat(GuidanceSidebarPreference.isEnabledValue(null)).isTrue();
    }

    @Test
    void storedZeroDisablesTheSidebar() {
        assertThat(GuidanceSidebarPreference.isEnabledValue((byte) 0)).isFalse();
    }

    @Test
    void storedOneEnablesTheSidebar() {
        assertThat(GuidanceSidebarPreference.isEnabledValue((byte) 1)).isTrue();
    }
}
