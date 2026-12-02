package io.github.kevinkowalczyk.adventara.blocktracker.domain;

/** Whether the marker is present, absent, or still awaiting its database load. */
public enum BlockPlacementStatus {
    PLACED,
    NATURAL,
    UNKNOWN
}
