package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area;

import java.util.Map;
import lombok.Getter;
import lombok.Setter;

/** Raw content of {@code areas.yml}: areas keyed by their reference id. */
@Getter @Setter
public class AreaFileConfig {

    private Map<String, AreaConfig> areas;

}
