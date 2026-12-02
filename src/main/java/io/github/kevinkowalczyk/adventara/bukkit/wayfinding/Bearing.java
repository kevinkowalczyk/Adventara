package io.github.kevinkowalczyk.adventara.bukkit.wayfinding;

import java.util.Objects;

/** Horizontal distance and screen-relative direction from a player to a target. */
public record Bearing(double horizontalDistance, String arrow) {
    private static final double SECTOR_BOUNDARY_EPSILON = 1.0e-10;
    private static final String[] ARROWS_BY_YAW_SECTOR = {
            "⬆", "⬈", "➡", "⬊", "⬇", "⬋", "⬅", "⬉"
    };

    public Bearing {
        if (!Double.isFinite(horizontalDistance) || horizontalDistance < 0) {
            throw new IllegalArgumentException(
                    "horizontalDistance must be finite and non-negative");
        }
        Objects.requireNonNull(arrow, "arrow");
    }

    /**
     * Calculates a horizontal bearing using Minecraft's yaw convention: yaw 0 faces south (+Z),
     * 90 faces west (-X) and yaw grows while turning right, so a positive relative yaw lies to the
     * player's right.
     *
     * @param playerX current player X coordinate
     * @param playerZ current player Z coordinate
     * @param playerYawDegrees current Bukkit yaw
     * @param targetX target X coordinate
     * @param targetZ target Z coordinate
     * @return target distance and one of the eight screen-relative arrows
     * @throws IllegalArgumentException if any input is not finite
     */
    public static Bearing between(
            double playerX,
            double playerZ,
            double playerYawDegrees,
            double targetX,
            double targetZ
    ) {
        requireFinite(playerX, "playerX");
        requireFinite(playerZ, "playerZ");
        requireFinite(playerYawDegrees, "playerYawDegrees");
        requireFinite(targetX, "targetX");
        requireFinite(targetZ, "targetZ");

        double deltaX = targetX - playerX;
        double deltaZ = targetZ - playerZ;
        double distance = Math.hypot(deltaX, deltaZ);
        double targetYaw = Math.toDegrees(Math.atan2(-deltaX, deltaZ));
        double relativeYaw = normalizeDegrees(targetYaw - playerYawDegrees);
        int sector = (int) Math.floor(
                (relativeYaw + 22.5 + SECTOR_BOUNDARY_EPSILON) / 45.0);
        return new Bearing(distance, ARROWS_BY_YAW_SECTOR[Math.floorMod(sector, 8)]);
    }

    private static double normalizeDegrees(double degrees) {
        double normalized = degrees % 360.0;
        if (normalized >= 180.0) {
            return normalized - 360.0;
        }
        if (normalized < -180.0) {
            return normalized + 360.0;
        }
        return normalized;
    }

    private static void requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
    }
}
