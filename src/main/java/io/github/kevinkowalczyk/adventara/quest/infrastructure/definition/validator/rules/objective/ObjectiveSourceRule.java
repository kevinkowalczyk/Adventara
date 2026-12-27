package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.GameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * Validates target syntax and source availability before creating domain objectives. {@link ObjectivesRule}
 * reports a missing target.
 */
@Component
@RequiredArgsConstructor
public class ObjectiveSourceRule implements QuestValidationRule {

    private final GameplaySourceCatalog sourceCatalog;

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        problems.eachEntry("objectives", context.quest().getObjectives(), (path, key, objective) -> {
            if (objective.getType() == null) {
                return;
            }
            String target = objective.getTarget();
            switch (objective.getType()) {
                case BLOCK_BREAK -> {
                    checkSource(path + ".tag", objective.getTag(), "block tag",
                            tag -> sourceCatalog.supportsBlockTag(new BlockTagKey(tag)), problems);
                    checkSource(path + ".target", target, "block",
                            block -> sourceCatalog.supportsBlock(new BlockKey(block)), problems);
                }
                case ENTITY_KILL -> checkSource(path + ".target", target, "enemy",
                        enemy -> sourceCatalog.supportsEnemy(new EnemyKey(enemy)), problems);
                case DISCOVER_STRUCTURE -> {
                    if (StringUtils.isNotBlank(target)) {
                        problems.constant(path + ".target", StructureType.class, target);
                    }
                }
                case DELIVERY -> {
                    // The item of a delivery is no gameplay source.
                }
                case COMPLETE_ENCOUNTER -> {
                    // Encounter references are validated by EncounterObjectiveRule.
                }
            }
        });
    }

    /** The key constructors reject bad syntax; the platform catalog checks existence and kind. */
    private static void checkSource(
            String path, String key, String kind, Predicate<String> supported, ConfigProblems problems) {
        if (StringUtils.isBlank(key)) {
            return;
        }
        try {
            problems.check(supported.test(key), path, "is unknown or no supported " + kind + ": " + key);
        } catch (IllegalArgumentException exception) {
            problems.add(path, "is no canonical key such as minecraft:stone or minecraft:logs: " + key);
        }
    }
}
