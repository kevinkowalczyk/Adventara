package io.github.kevinkowalczyk.adventara.blocktracker.application.port.outbound;

/** Asks persistence to load pending chunks and save changed ones. */
public interface PlacedBlockSync {

    /**
     * Requests a load/save pass. Returns immediately; requests are coalesced and the
     * work happens asynchronously. Ignored once shutdown has begun.
     */
    void requestSync();
}
