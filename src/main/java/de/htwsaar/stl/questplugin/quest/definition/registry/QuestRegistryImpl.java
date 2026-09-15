package de.htwsaar.stl.questplugin.quest.definition.registry;

import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import de.htwsaar.stl.questplugin.npc.NpcRepository;
import de.htwsaar.stl.questplugin.quest.definition.exception.QuestValidateException;
import de.htwsaar.stl.questplugin.quest.definition.loader.QuestLoader;
import de.htwsaar.stl.questplugin.quest.definition.validator.cyclic.CyclicDependencyValidator;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidator;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Component
public class QuestRegistryImpl implements QuestRegistry {

    private final NpcRepository npcRepository;
    private final QuestLoader loader;
    private final QuestValidator validator;
    @Qualifier("questResourceNames")
    private final List<String> resourceNames;
    private final CyclicDependencyValidator cyclicDependencyValidator;

    @Override
    public List<Quest> loadValidatedQuests() {

        try {
            List<NpcDefinition> npcs = npcRepository.findAll();
            List<Quest> quests = loader.loadAll(resourceNames);
            List<ValidationResult> errors = validator.validateAll(quests, npcs);

            if (!errors.isEmpty()) {
                log.error(
                        "Quest validation errors: {}",
                        errors.size()
                );

                errors.forEach(e -> log.error(e.toString()));

                throw new QuestValidateException(
                        "Validation failed! See error messages for more details."
                );
            }

            boolean cycleFree = cyclicDependencyValidator.validateNoCyclicDependencies(quests);

            if (!cycleFree) {
                log.error(
                        "Quest validation errors: Cyclic dependencies found."
                );
                throw new QuestValidateException("Validation failed! Quests contain cyclic dependencies.");
            }

            return quests;
        } catch (IOException e) {
            log.error(
                    "Failed to load quests."
            );
            throw new QuestValidateException("Validation failed. Couldn't load Quest(s).", e);
        }
    }
}
