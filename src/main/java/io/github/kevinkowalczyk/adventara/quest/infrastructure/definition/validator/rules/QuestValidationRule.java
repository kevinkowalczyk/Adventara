package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionValidator;

/** Checks one aspect of a quest. {@code QuestValidator} picks up every rule that is a Spring bean. */
public interface QuestValidationRule extends DefinitionValidator<QuestValidationContext> {
}
