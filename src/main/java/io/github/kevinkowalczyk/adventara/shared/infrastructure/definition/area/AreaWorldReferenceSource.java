package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.WorldReference;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.WorldReferenceSource;
import java.util.List;
import org.springframework.stereotype.Component;

/** Reports every world referenced in {@code areas.yml}. */
@Component
public class AreaWorldReferenceSource implements WorldReferenceSource {

    private final AreaCatalog areas;

    public AreaWorldReferenceSource(AreaCatalog areas) {
        this.areas = areas;
    }

    @Override
    public List<WorldReference> worldReferences() {
        return areas.ids().stream()
                .sorted()
                .map(id -> WorldReference.inFile("areas.yml", "areas." + id + ".world", areas.get(id).world()))
                .toList();
    }
}
