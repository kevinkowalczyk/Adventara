package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EnemyConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.WaveConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidationResult;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestSourceCatalog;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EncounterWavesRule implements EncounterValidationRule {
    private final QuestSourceCatalog sourceCatalog;

    @Override
    public List<EncounterValidationResult> validate(EncounterValidationContext context) {
        List<WaveConfig> waves = context.encounter().getWaves();
        if (waves == null || waves.isEmpty()) {
            return List.of(context.error("waves", "must contain at least one wave"));
        }
        List<EncounterValidationResult> errors = new ArrayList<>();
        for (int index = 0; index < waves.size(); index++) {
            validateWave(waves.get(index), "waves[" + (index + 1) + "]", context, errors);
        }
        return errors;
    }

    /** Validates one wave before inspecting its individual enemy groups. */
    private void validateWave(WaveConfig wave, String field,
            EncounterValidationContext context, List<EncounterValidationResult> errors) {
        if (wave == null) {
            errors.add(context.error(field, "definition must not be null"));
            return;
        }
        if (wave.getDelaySeconds() != null && wave.getDelaySeconds() < 0) {
            errors.add(context.error(field + ".delay-seconds", "must not be negative"));
        }
        List<EnemyConfig> enemies = wave.getEnemies();
        if (enemies == null || enemies.isEmpty()) {
            errors.add(context.error(field + ".enemies", "must contain at least one enemy group"));
            return;
        }
        for (int index = 0; index < enemies.size(); index++) {
            validateEnemy(enemies.get(index), field + ".enemies[" + (index + 1) + "]",
                    context, errors);
        }
    }

    /** Checks canonical enemy keys against the platform catalog and positive group sizes. */
    private void validateEnemy(EnemyConfig enemy, String field,
            EncounterValidationContext context, List<EncounterValidationResult> errors) {
        if (enemy == null) {
            errors.add(context.error(field, "definition must not be null"));
            return;
        }
        String target = enemy.getTarget();
        if (target == null || target.isBlank()) {
            errors.add(context.error(field + ".target", "must not be blank"));
        } else {
            try {
                if (!sourceCatalog.supportsEnemy(new EnemyKey(target))) {
                    errors.add(context.error(field + ".target",
                            "unknown or unsupported enemy key: " + target));
                }
            } catch (IllegalArgumentException exception) {
                errors.add(context.error(field + ".target", "invalid canonical enemy key: " + target));
            }
        }
        if (enemy.getAmount() == null || enemy.getAmount() <= 0) {
            errors.add(context.error(field + ".amount", "must be a positive integer"));
        }
    }
}
