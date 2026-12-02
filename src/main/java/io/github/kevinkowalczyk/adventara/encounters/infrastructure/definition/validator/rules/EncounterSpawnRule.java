package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidationResult;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class EncounterSpawnRule implements EncounterValidationRule {
    @Override
    public List<EncounterValidationResult> validate(EncounterValidationContext context) {
        var spawn = context.encounter().getSpawn();
        if (spawn == null) {
            return List.of(context.error("spawn", "is required"));
        }
        List<EncounterValidationResult> errors = new ArrayList<>();
        if (spawn.getWorld() == null || spawn.getWorld().isBlank()) {
            errors.add(context.error("spawn.world", "must not be blank"));
        }
        var center = spawn.getCenter();
        if (center == null) {
            errors.add(context.error("spawn.center", "is required"));
        } else {
            validateCoordinate(center.getX(), "spawn.center.x", context, errors);
            validateCoordinate(center.getZ(), "spawn.center.z", context, errors);
        }
        Double radius = spawn.getRadius();
        if (radius == null || !Double.isFinite(radius) || radius <= 0) {
            errors.add(context.error("spawn.radius", "must be finite and positive"));
        }
        return errors;
    }

    private static void validateCoordinate(Double value, String field,
            EncounterValidationContext context, List<EncounterValidationResult> errors) {
        if (value == null || !Double.isFinite(value)) {
            errors.add(context.error(field, "must be a finite coordinate"));
        }
    }
}
