package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area;

import java.io.IOException;

public interface AreaLoader {

    /** @return the raw content of the operator's {@code areas.yml}; without areas if it is missing or empty */
    AreaFileConfig load() throws IOException;
}
