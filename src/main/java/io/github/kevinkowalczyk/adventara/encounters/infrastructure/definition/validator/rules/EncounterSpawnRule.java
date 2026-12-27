package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

@Component
public class EncounterSpawnRule implements EncounterValidationRule {

    @Override
    public void validate(EncounterValidationContext context, ConfigProblems problems) {
        var spawn = context.encounter().getSpawn();
        if (spawn == null) {
            problems.add("spawn", "is required");
            return;
        }
        problems.notBlank("spawn.world", spawn.getWorld());
        var center = spawn.getCenter();
        if (center == null) {
            problems.add("spawn.center", "is required");
        } else {
            problems.required("spawn.center.x", center.getX(), "must be finite", x -> true);
            problems.required("spawn.center.z", center.getZ(), "must be finite", z -> true);
        }
        problems.required("spawn.radius", spawn.getRadius(), "must be finite and positive", radius -> radius > 0);
    }
}
