package io.github.kevinkowalczyk.adventara.bukkit.wayfinding;

/** English text for the wayfinder's action bar and sidebar. */
final class WayfinderTexts {
    static final String ARRIVED = "You have arrived";
    static final String STOPPED = "Wayfinding stopped";

    private WayfinderTexts() {
    }

    static String forWorld(String label, String world) {
        return label + " · in world " + world;
    }

    static String forBearing(String label, String arrow, long roundedDistance) {
        return label + "  " + direction(arrow, roundedDistance);
    }

    static String sidebarWorld(String world) {
        return "in world " + world;
    }

    static String sidebarBearing(String arrow, long roundedDistance) {
        return direction(arrow, roundedDistance);
    }

    private static String direction(String arrow, long roundedDistance) {
        return arrow + " " + roundedDistance + " m";
    }
}
