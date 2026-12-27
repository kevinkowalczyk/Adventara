package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import java.util.List;

/** Reports all world references configured in one definition source. */
public interface WorldReferenceSource {

    /** @return world references configured in this source */
    List<WorldReference> worldReferences();
}
