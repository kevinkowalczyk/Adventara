package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestSourceCatalog;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Validates raw target syntax and source availability before creating domain objectives. */
@Component
@RequiredArgsConstructor
public class ObjectiveSourceRule implements QuestValidationRule {

    private final QuestSourceCatalog sourceCatalog;

    @Override
    public List<ValidationResult> validate(QuestValidationContext context) {
        if (context.quest().getObjectives() == null) {
            return List.of();
        }
        List<ValidationResult> errors = new ArrayList<>();
        for (ObjectiveConfig objective : context.quest().getObjectives()) {
            if (objective == null || objective.getType() == null) {
                continue;
            }
            String error = validateTarget(objective);
            if (error != null) {
                errors.add(new ValidationResult(context.quest().getName(),
                        "Objective '" + objective.getKey() + "': " + error));
            }
        }
        return errors;
    }

    /** Converts only the source key; the platform catalog supplies existence and kind checks. */
    private String validateTarget(ObjectiveConfig objective) {
        try {
            return switch (objective.getType()) {
                case BLOCK_BREAK -> validateBlock(objective);
                case ENTITY_KILL -> validateEnemy(objective.getTarget());
                case DISCOVER_STRUCTURE -> validateStructure(objective.getTarget());
                case DELIVERY -> null;
            };
        } catch (IllegalArgumentException exception) {
            String field = objective.getTag() == null ? "target" : "tag";
            String value = objective.getTag() == null ? objective.getTarget() : objective.getTag();
            return "invalid " + field + " '" + value
                    + "'; use a canonical namespaced key such as minecraft:stone or minecraft:logs";
        }
    }

    /** Rejects unknown or unsuitable living-enemy identities after syntax validation. */
    private String validateEnemy(String target) {
        if (target == null || target.isBlank()) {
            return null;
        }
        return sourceCatalog.supportsEnemy(new EnemyKey(target))
                ? null : "unknown or unsupported enemy target '" + target + "'";
    }

    /** Checks one exact block source or one block tag without accessing live world objects. */
    private String validateBlock(ObjectiveConfig objective) {
        if (objective.getTag() != null && !objective.getTag().isBlank()) {
            return sourceCatalog.supportsBlockTag(new BlockTagKey(objective.getTag()))
                    ? null : "unknown or unsupported block tag '" + objective.getTag() + "'";
        }
        if (objective.getTarget() == null || objective.getTarget().isBlank()) {
            return null;
        }
        return sourceCatalog.supportsBlock(new BlockKey(objective.getTarget()))
                ? null : "unknown or unsupported block target '" + objective.getTarget() + "'";
    }

    /** Structure targets use the existing platform-independent exploration vocabulary. */
    private String validateStructure(String target) {
        if (target == null || target.isBlank()) {
            return null;
        }
        try {
            StructureType.valueOf(target);
            return null;
        } catch (IllegalArgumentException exception) {
            return "unknown structure target '" + target + "'";
        }
    }
}
