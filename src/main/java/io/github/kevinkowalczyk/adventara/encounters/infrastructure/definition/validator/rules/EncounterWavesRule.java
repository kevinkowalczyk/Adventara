package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.gameplay.domain.GameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EnemyConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EncounterWavesRule implements EncounterValidationRule {

    private final GameplaySourceCatalog sourceCatalog;

    @Override
    public void validate(EncounterValidationContext context, ConfigProblems problems) {
        problems.eachRequired("waves", context.encounter().getWaves(), (path, wave) -> {
            problems.optional(path + ".delay-seconds", wave.getDelaySeconds(), "must not be negative",
                    seconds -> seconds >= 0);
            problems.eachRequired(path + ".enemies", wave.getEnemies(), (enemyPath, enemy) ->
                    validateEnemy(enemy, enemyPath, problems));
        });
    }

    /** Checks canonical enemy keys against the platform catalog and positive group sizes. */
    private void validateEnemy(EnemyConfig enemy, String path, ConfigProblems problems) {
        String target = enemy.getTarget();
        if (problems.notBlank(path + ".target", target)) {
            try {
                problems.check(sourceCatalog.supportsEnemy(new EnemyKey(target)), path + ".target",
                        "is unknown or no supported enemy: " + target);
            } catch (IllegalArgumentException exception) {
                problems.add(path + ".target", "is no canonical key such as minecraft:zombie: " + target);
            }
        }
        problems.required(path + ".amount", enemy.getAmount(), "must be positive", amount -> amount > 0);
    }
}
