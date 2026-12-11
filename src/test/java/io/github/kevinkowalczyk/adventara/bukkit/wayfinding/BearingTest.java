package io.github.kevinkowalczyk.adventara.bukkit.wayfinding;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Minecraft yaw: 0 = south (+Z), 90 = west (-X), 180 = north (-Z), -90 = east (+X). */
class BearingTest {

    private static final double SOUTH = 0;
    private static final double WEST = 90;
    private static final double NORTH = 180;
    private static final double EAST = -90;

    @Nested
    class Between {

        @Test
        void measuresHorizontalDistanceAndPointsForward() {
            // Act
            Bearing bearing = Bearing.between(0, 0, NORTH, 0, -5);

            // Assert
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
        void mapsAllEightDirectionsForAPlayerFacingNorth(double x, double z, String arrow) {
            // Act
            String actual = Bearing.between(0, 0, NORTH, x, z).arrow();

            // Assert
            assertThat(actual).isEqualTo(arrow);
        }

        @Test
        void putsEastOnTheRightWhenFacingNorthAndOnTheLeftWhenFacingSouth() {
            // Act
            String facingNorth = Bearing.between(0, 0, NORTH, 10, 0).arrow();
            String facingSouth = Bearing.between(0, 0, SOUTH, 10, 0).arrow();

            // Assert
            assertThat(facingNorth).isEqualTo("➡");
            assertThat(facingSouth).isEqualTo("⬅");
        }

        @Test
        void turnsWithThePlayer() {
            // Arrange: a target due south while the player faces each cardinal direction.

            // Act
            String facingSouth = Bearing.between(0, 0, SOUTH, 0, 10).arrow();
            String facingEast = Bearing.between(0, 0, EAST, 0, 10).arrow();
            String facingNorth = Bearing.between(0, 0, NORTH, 0, 10).arrow();
            String facingWest = Bearing.between(0, 0, WEST, 0, 10).arrow();

            // Assert
            assertThat(facingSouth).isEqualTo("⬆");
            assertThat(facingEast).isEqualTo("➡");
            assertThat(facingNorth).isEqualTo("⬇");
            assertThat(facingWest).isEqualTo("⬅");
        }

        @Test
        void usesConsistentHalfOpenBoundaries() {
            // Arrange: facing south, -X (west) lies to the right.

            // Act
            String justBelowBoundary = Bearing.between(0, 0, SOUTH, -Math.sin(Math.toRadians(22.49)),
                    Math.cos(Math.toRadians(22.49))).arrow();
            String atBoundary = Bearing.between(0, 0, SOUTH, -Math.sin(Math.toRadians(22.5)),
                    Math.cos(Math.toRadians(22.5))).arrow();
            String mirroredAtBoundary = Bearing.between(0, 0, SOUTH, Math.sin(Math.toRadians(22.5)),
                    Math.cos(Math.toRadians(22.5))).arrow();

            // Assert
            assertThat(justBelowBoundary).isEqualTo("⬆");
            assertThat(atBoundary).isEqualTo("⬈");
            assertThat(mirroredAtBoundary).isEqualTo("⬆");
        }
    }
}
