package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.registry;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.definition.registry.QuestRegistry;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.exception.QuestValidateException;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.loader.QuestLoader;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.QuestMapper;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidator;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.cyclic.CyclicDependencyValidator;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardItemCatalogQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Component
public class QuestRegistryImpl implements QuestRegistry {

    private final NpcCatalogQuery npcCatalog;
    private final QuestLoader loader;
    private final QuestValidator validator;
    @Qualifier("questResourceNames")
    private final List<String> resourceNames;
    private final CyclicDependencyValidator cyclicDependencyValidator;
    private final QuestMapper questMapper;
    private final RewardItemCatalogQuery rewardItems;

    @Override
    public List<Quest> loadValidatedQuests() {

        try {
            List<NpcDefinition> npcs = npcCatalog.all();
            List<QuestConfig> configs = loader.loadAll(resourceNames);
            List<ValidationResult> errors = validator.validateAll(configs, npcs, rewardItems.ids());

            if (!errors.isEmpty()) {
                throw new QuestValidateException("Quest validation failed:" + System.lineSeparator()
                        + errors.stream().map(Object::toString).collect(Collectors.joining(System.lineSeparator())));
            }

            boolean cycleFree = cyclicDependencyValidator.validateNoCyclicDependencies(configs);

            if (!cycleFree) {
                log.error(
                        "Quest validation errors: Cyclic dependencies found."
                );
                throw new QuestValidateException("Validation failed! Quests contain cyclic dependencies.");
            }

            return configs.stream().map(questMapper::map).toList();
        } catch (IOException e) {
            log.error(
                    "Failed to load quests."
            );
            throw new QuestValidateException("Validation failed. Couldn't load Quest(s).", e);
        }
    }
}
