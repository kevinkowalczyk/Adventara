package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.GameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemTypeCatalog;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.function.Predicate;
import java.util.regex.Pattern;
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

    private static final Pattern CANONICAL_KEY = Pattern.compile("[a-z0-9._-]+:[a-z0-9/._-]+");

    private final GameplaySourceCatalog sourceCatalog;
    private final RewardItemTypeCatalog itemCatalog;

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
                case VISIT_LOCATION -> {
                    // The referenced area is validated by AreaReferenceRule.
                }
                case TALK_TO_NPC -> {
                    // The referenced NPC is validated by DeliveryNpcRule.
                }
                case CRAFT_ITEM -> checkItem(path + ".item", objective.getItem(), problems);
                case DELIVERY -> {
                    // The item of a delivery is no gameplay source.
                }
                case COMPLETE_ENCOUNTER -> {
                    // Encounter references are validated by EncounterObjectiveRule.
                }
            }
        });
    }

    private void checkItem(String path, String item, ConfigProblems problems) {
        if (StringUtils.isBlank(item)) {
            return;
        }
        if (!CANONICAL_KEY.matcher(item).matches()) {
            problems.add(path, "is no canonical key such as minecraft:iron_pickaxe: " + item);
            return;
        }
        problems.check(itemCatalog.supportsItem(new ItemKey(item)), path,
                "is unknown or no supported item: " + item);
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
