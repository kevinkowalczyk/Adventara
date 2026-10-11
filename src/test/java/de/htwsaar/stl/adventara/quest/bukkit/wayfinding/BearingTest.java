package de.htwsaar.stl.adventara.quest.bukkit.wayfinding;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BearingTest {

    @Test
    void bearing_ShouldMeasureHorizontalDistanceAndPointForward() {
        Bearing bearing = Bearing.between(0, 0, 180, 0, -5);

        assertThat(bearing.horizontalDistance()).isEqualTo(5.0);
        assertThat(bearing.arrow()).isEqualTo("⬆");
    }

    @Test
    void bearing_ShouldMapAllEightRelativeDirections() {
        assertThat(Bearing.between(0, 0, 0, 0, 10).arrow()).isEqualTo("⬆");
        assertThat(Bearing.between(0, 0, 0, 10, 10).arrow()).isEqualTo("⬈");
        assertThat(Bearing.between(0, 0, 0, 10, 0).arrow()).isEqualTo("➡");
        assertThat(Bearing.between(0, 0, 0, 10, -10).arrow()).isEqualTo("⬊");
        assertThat(Bearing.between(0, 0, 0, 0, -10).arrow()).isEqualTo("⬇");
        assertThat(Bearing.between(0, 0, 0, -10, -10).arrow()).isEqualTo("⬋");
        assertThat(Bearing.between(0, 0, 0, -10, 0).arrow()).isEqualTo("⬅");
        assertThat(Bearing.between(0, 0, 0, -10, 10).arrow()).isEqualTo("⬉");
    }

    @Test
    void bearing_ShouldUseConsistentHalfOpenBoundaries() {
        assertThat(Bearing.between(0, 0, 0, -Math.sin(Math.toRadians(22.49)),
                Math.cos(Math.toRadians(22.49))).arrow()).isEqualTo("⬆");
        assertThat(Bearing.between(0, 0, 0, -Math.sin(Math.toRadians(22.5)),
                Math.cos(Math.toRadians(22.5))).arrow()).isEqualTo("⬉");
        assertThat(Bearing.between(0, 0, 0, Math.sin(Math.toRadians(22.5)),
                Math.cos(Math.toRadians(22.5))).arrow()).isEqualTo("⬆");
    }
}
