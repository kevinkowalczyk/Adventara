package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionValidator;
import org.springframework.stereotype.Component;

/** Requires a world, a finite center and a positive radius for every area. */
@Component
public class AreaValidator implements DefinitionValidator<AreaFileConfig> {

    @Override
    public void validate(AreaFileConfig config, ConfigProblems problems) {
        problems.eachEntry("areas", config.getAreas(), (path, id, area) -> validateArea(path, area, problems));
    }

    private static void validateArea(String path, AreaConfig area, ConfigProblems problems) {
        problems.notBlank(path + ".world", area.getWorld());
        AreaCenterConfig center = area.getCenter();
        if (center == null) {
            problems.add(path + ".center", "is required");
        } else {
            problems.required(path + ".center.x", center.getX(), "must be finite", x -> true);
            problems.required(path + ".center.z", center.getZ(), "must be finite", z -> true);
        }
        problems.required(path + ".radius", area.getRadius(), "must be finite and positive", radius -> radius > 0);
    }
}
