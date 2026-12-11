package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.blocktracker.application.port.outbound.PlacedBlockSync;

import java.util.concurrent.atomic.AtomicInteger;

/** Counts sync requests so tests can complete loads and saves themselves, deterministically. */
public final class RecordingPlacedBlockSync implements PlacedBlockSync {

    private final AtomicInteger requests = new AtomicInteger();

    @Override
    public void requestSync() {
        requests.incrementAndGet();
    }

    public int requests() {
        return requests.get();
    }
}
