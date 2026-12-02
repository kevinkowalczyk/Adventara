package io.github.kevinkowalczyk.adventara.bukkit.wayfinding;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Minecraft yaw: 0 = south (+Z), 90 = west (-X), 180 = north (-Z), -90 = east (+X). */
class BearingTest {

    private static final double SOUTH = 0;
    private static final double WEST = 90;
    private static final double NORTH = 180;
    private static final double EAST = -90;

    @Test
    void bearing_ShouldMeasureHorizontalDistanceAndPointForward() {
        Bearing bearing = Bearing.between(0, 0, NORTH, 0, -5);

        assertThat(bearing.horizontalDistance()).isEqualTo(5.0);
        assertThat(bearing.arrow()).isEqualTo("⬆");
    }

    @ParameterizedTest(name = "facing north, target at ({0}, {1}) -> {2}")
    @CsvSource({
            "0, -10, ⬆",
            "10, -10, ⬈",
            "10, 0, ➡",
            "10, 10, ⬊",
            "0, 10, ⬇",
            "-10, 10, ⬋",
            "-10, 0, ⬅",
            "-10, -10, ⬉"
    })
    void bearing_ShouldMapAllEightDirectionsForAPlayerFacingNorth(double x, double z, String arrow) {
        assertThat(Bearing.between(0, 0, NORTH, x, z).arrow()).isEqualTo(arrow);
    }

    @Test
    void bearing_ShouldPutEastOnTheRightWhenFacingNorthAndOnTheLeftWhenFacingSouth() {
        assertThat(Bearing.between(0, 0, NORTH, 10, 0).arrow()).isEqualTo("➡");
        assertThat(Bearing.between(0, 0, SOUTH, 10, 0).arrow()).isEqualTo("⬅");
    }

    @Test
    void bearing_ShouldTurnWithThePlayer() {
        // A target due south while the player faces each cardinal direction.
        assertThat(Bearing.between(0, 0, SOUTH, 0, 10).arrow()).isEqualTo("⬆");
        assertThat(Bearing.between(0, 0, EAST, 0, 10).arrow()).isEqualTo("➡");
        assertThat(Bearing.between(0, 0, NORTH, 0, 10).arrow()).isEqualTo("⬇");
        assertThat(Bearing.between(0, 0, WEST, 0, 10).arrow()).isEqualTo("⬅");
    }

    @Test
    void bearing_ShouldUseConsistentHalfOpenBoundaries() {
        // Facing south: -X (west) lies to the right.
        assertThat(Bearing.between(0, 0, SOUTH, -Math.sin(Math.toRadians(22.49)),
                Math.cos(Math.toRadians(22.49))).arrow()).isEqualTo("⬆");
        assertThat(Bearing.between(0, 0, SOUTH, -Math.sin(Math.toRadians(22.5)),
                Math.cos(Math.toRadians(22.5))).arrow()).isEqualTo("⬈");
        assertThat(Bearing.between(0, 0, SOUTH, Math.sin(Math.toRadians(22.5)),
                Math.cos(Math.toRadians(22.5))).arrow()).isEqualTo("⬆");
    }
}
