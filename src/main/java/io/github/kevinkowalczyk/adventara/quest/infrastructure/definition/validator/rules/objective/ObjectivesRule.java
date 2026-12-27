package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

/**
 * Requires at least one objective, and for each a title, a positive amount and exactly the fields of its
 * type: progress objectives have a target, visit objectives an area with amount 1, talk objectives an NPC with
 * amount 1, deliveries an NPC and an item, encounters an encounter id, crafts an item.
 */
@Component
public class ObjectivesRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        var objectives = context.quest().getObjectives();
        problems.check(objectives != null && !objectives.isEmpty(), "objectives", "must not be empty");
        problems.eachEntry("objectives", objectives, (path, key, objective) -> {
            problems.notBlank(path + ".title", objective.getTitle());
            problems.required(path + ".amount", objective.getAmount(), "must be positive", amount -> amount > 0);
            if (objective.getType() == null) {
                problems.add(path + ".type", "is required");
            } else {
                validateTypeFields(path, objective, problems);
            }
        });
    }

    private static void validateTypeFields(String path, ObjectiveConfig objective, ConfigProblems problems) {
        ObjectiveType type = objective.getType();
        String target = objective.getTarget();
        String tag = objective.getTag();
        switch (type) {
            case DELIVERY -> {
                problems.notBlank(path + ".npc", objective.getNpc());
                problems.notBlank(path + ".item", objective.getItem());
                mustBeUnset(path + ".target", target, type, problems);
                mustBeUnset(path + ".tag", tag, type, problems);
            }
            case CRAFT_ITEM -> {
                problems.notBlank(path + ".item", objective.getItem());
                mustBeUnset(path + ".target", target, type, problems);
                mustBeUnset(path + ".tag", tag, type, problems);
            }
            case BLOCK_BREAK -> {
                problems.check((target == null) != (tag == null), path, "needs exactly one of target or tag");
                if (target != null) {
                    problems.notBlank(path + ".target", target);
                }
                if (tag != null) {
                    problems.notBlank(path + ".tag", tag);
                }
            }
            case ENTITY_KILL, DISCOVER_STRUCTURE -> {
                problems.notBlank(path + ".target", target);
                mustBeUnset(path + ".tag", tag, type, problems);
            }
            case COMPLETE_ENCOUNTER -> {
                problems.notBlank(path + ".encounter", objective.getEncounter());
                mustBeUnset(path + ".target", target, type, problems);
                mustBeUnset(path + ".tag", tag, type, problems);
                problems.check(objective.getAmount() == null || objective.getAmount() <= 1,
                        path + ".amount", "must be 1 for COMPLETE_ENCOUNTER");
            }
            case VISIT_LOCATION -> {
                problems.notBlank(path + ".area", objective.getArea());
                if (objective.getAmount() != null && objective.getAmount() > 0) {
                    problems.check(objective.getAmount() == 1, path + ".amount",
                            "must be 1 for VISIT_LOCATION");
                }
                mustBeUnset(path + ".target", target, type, problems);
                mustBeUnset(path + ".tag", tag, type, problems);
            }
            case TALK_TO_NPC -> {
                problems.notBlank(path + ".npc", objective.getNpc());
                if (objective.getAmount() != null && objective.getAmount() > 0) {
                    problems.check(objective.getAmount() == 1, path + ".amount",
                            "must be 1 for TALK_TO_NPC");
                }
                mustBeUnset(path + ".target", target, type, problems);
                mustBeUnset(path + ".tag", tag, type, problems);
            }
        }
        if (type != ObjectiveType.DELIVERY && type != ObjectiveType.TALK_TO_NPC) {
            mustBeUnset(path + ".npc", objective.getNpc(), type, problems);
        }
        if (type != ObjectiveType.DELIVERY && type != ObjectiveType.CRAFT_ITEM) {
            mustBeUnset(path + ".item", objective.getItem(), type, problems);
        }
        if (type != ObjectiveType.COMPLETE_ENCOUNTER) {
            mustBeUnset(path + ".encounter", objective.getEncounter(), type, problems);
        }
    }

    private static void mustBeUnset(String path, String value, ObjectiveType type, ConfigProblems problems) {
        problems.check(value == null, path, "must not be set for " + type);
    }
}
