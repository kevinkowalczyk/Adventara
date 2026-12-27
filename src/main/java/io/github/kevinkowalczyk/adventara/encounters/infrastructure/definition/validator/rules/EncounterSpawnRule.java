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
        String area = spawn.getArea();
        if (problems.notBlank("spawn.area", area)) {
            problems.check(context.areaIds().contains(area), "spawn.area", "does not exist: " + area);
        }
        problems.optional("spawn.radius", spawn.getRadius(), "must be finite and positive", radius -> radius > 0);
    }
}
