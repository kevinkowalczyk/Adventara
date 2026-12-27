package io.github.kevinkowalczyk.adventara.shared.application.port.outbound;

import java.util.Set;

/** Provides the exact names of the worlds that are currently loaded on the server. */
public interface WorldCatalog {

    /** @return exact, case-sensitive names of all currently loaded worlds */
    Set<String> loadedWorldNames();
}
