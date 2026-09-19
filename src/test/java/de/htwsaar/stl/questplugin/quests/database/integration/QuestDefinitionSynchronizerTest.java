package de.htwsaar.stl.questplugin.quests.database.integration;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.npc.NpcRepository;
import de.htwsaar.stl.questplugin.quest.database.QuestDefinitionRecord;
import de.htwsaar.stl.questplugin.quest.database.QuestDefinitionRepository;
import de.htwsaar.stl.questplugin.quest.definition.QuestDefinitionSynchronizer;
import de.htwsaar.stl.questplugin.quest.definition.loader.QuestLoader;
import de.htwsaar.stl.questplugin.quest.definition.registry.QuestRegistry;
import de.htwsaar.stl.questplugin.quest.definition.registry.QuestRegistryImpl;
import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidator;
import de.htwsaar.stl.questplugin.quest.definition.validator.cyclic.CyclicDependencyValidator;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        TestConfig.class,
        QuestDefinitionSynchronizerTest.FixtureConfig.class
})
class QuestDefinitionSynchronizerTest {

    private static final String GATHER_TIMBER_QUEST_ID = "gather_timber_for_the_watch";
    private static final String UPDATED_GATHER_TIMBER_QUEST_NAME = "Gather Timber for the Village Guard";
    private static final QuestType UPDATED_GATHER_TIMBER_QUEST_TYPE = QuestType.FIGHTING;

    private static final String DEFEND_WATCH_QUEST_ID = "defend_the_village_watch";
    private static final String RETIRED_ERRAND_QUEST_ID = "retired_millers_errand";

    @Autowired
    private QuestDefinitionRepository repository;

    private final MutableQuestService service = new MutableQuestService();

    private QuestDefinitionSynchronizer synchronizer;

    @Autowired
    private QuestRegistry registry;

    @BeforeEach
    void setUp() {
        synchronizer = new QuestDefinitionSynchronizer(service, repository);
    }

    @Test
    void synchronize_ShouldUpsertLoadedQuestMetadata() {
        // Arrange
        Quest quest = getQuest(GATHER_TIMBER_QUEST_ID);

        service.setQuests(quest);

        // Act
        synchronizer.synchronize();

        // Assert
        assertThat(repository.findIdByKey(GATHER_TIMBER_QUEST_ID))
                .as("synchronize should upsert quest metadata")
                .isPresent();
    }

    @Test
    void synchronize_ShouldUpdateExistingDefinitionWhenQuestMetadataChanges() {
        // Arrange: first simulated YAML load
        service.setQuests(getQuest(GATHER_TIMBER_QUEST_ID));
        synchronizer.synchronize();

        long initialDatabaseId = repository.findIdByKey(GATHER_TIMBER_QUEST_ID)
                .orElseThrow();

        // Arrange: second simulated YAML load with the same stable key
        Quest changedQuest = getQuest(GATHER_TIMBER_QUEST_ID);
        changedQuest.setName(UPDATED_GATHER_TIMBER_QUEST_NAME);
        changedQuest.setQuestType(UPDATED_GATHER_TIMBER_QUEST_TYPE);
        changedQuest.setDeprecated(true);
        service.setQuests(changedQuest);

        // Act
        synchronizer.synchronize();

        // Assert
        assertThat(repository.findIdByKey(GATHER_TIMBER_QUEST_ID))
                .as("an update must retain the internal database identifier")
                .hasValue(initialDatabaseId);

        assertThat(repository.findByKey(GATHER_TIMBER_QUEST_ID))
                .as("synchronize should update all mutable quest metadata")
                .contains(new QuestDefinitionRecord(
                        GATHER_TIMBER_QUEST_ID,
                        UPDATED_GATHER_TIMBER_QUEST_NAME,
                        UPDATED_GATHER_TIMBER_QUEST_TYPE,
                        true
                ));
    }

    @Test
    void synchronize_ShouldNotChangeOtherDefinitionsWhenOneQuestChanges() {
        // Arrange: initial YAML load
        Quest initialQuest = getQuest(GATHER_TIMBER_QUEST_ID);
        Quest unaffectedQuest = getQuest(DEFEND_WATCH_QUEST_ID);
        QuestDefinitionRecord expectedUnchangedDefinition = definitionOf(unaffectedQuest);
        service.setQuests(initialQuest, unaffectedQuest);
        synchronizer.synchronize();

        // Arrange: only the timber quest changes in the next YAML load
        Quest changedQuest = getQuest(GATHER_TIMBER_QUEST_ID);
        changedQuest.setName(UPDATED_GATHER_TIMBER_QUEST_NAME);
        service.setQuests(changedQuest, getQuest(DEFEND_WATCH_QUEST_ID));

        // Act
        synchronizer.synchronize();

        // Assert
        assertThat(repository.findByKey(DEFEND_WATCH_QUEST_ID))
                .as("updating one definition must not alter another definition")
                .contains(expectedUnchangedDefinition);
    }

    @Test
    void synchronize_ShouldKeepDefinitionWhenItIsMissingFromLaterYamlLoads() {
        // Arrange: first YAML load contains the retired quest
        Quest retiredQuest = getQuest(RETIRED_ERRAND_QUEST_ID);
        QuestDefinitionRecord expectedDefinition = definitionOf(retiredQuest);
        service.setQuests(retiredQuest);
        synchronizer.synchronize();

        // Act: a later YAML load no longer contains the quest
        service.setQuests();
        synchronizer.synchronize();

        // Assert
        assertThat(repository.findByKey(RETIRED_ERRAND_QUEST_ID))
                .as("missing definitions must remain to preserve player history")
                .contains(expectedDefinition);
    }

    @AfterEach
    void cleanUpDefinitions() {
        repository.deleteByKey(GATHER_TIMBER_QUEST_ID);
        repository.deleteByKey(DEFEND_WATCH_QUEST_ID);
        repository.deleteByKey(RETIRED_ERRAND_QUEST_ID);
    }

    private Quest getQuest(String key) {
        return registry.loadValidatedQuests().stream()
                .filter(quest -> quest.getId().equals(key))
                .findFirst()
                .orElseThrow();
    }

    private QuestDefinitionRecord definitionOf(Quest quest) {
        return new QuestDefinitionRecord(
                quest.getId(),
                quest.getName(),
                quest.getQuestType(),
                quest.isDeprecated()
        );
    }

    @Configuration
    static class FixtureConfig {

        @Bean
        @Primary
        QuestRegistry fixtureQuestRegistry(
                NpcRepository npcRepository,
                QuestLoader questLoader,
                QuestValidator questValidator,
                CyclicDependencyValidator cyclicDependencyValidator
        ) {
            return new QuestRegistryImpl(
                    npcRepository,
                    questLoader,
                    questValidator,
                    List.of(
                            "dao-integration/gather_timber_for_the_watch.yml",
                            "dao-integration/defend_the_village_watch.yml",
                            "dao-integration/retired_millers_errand.yml"
                    ),
                    cyclicDependencyValidator
            );
        }

    }

    private static final class MutableQuestService implements QuestService {

        private Map<String, Quest> quests = Map.of();

        void setQuests(Quest... quests) {
            this.quests = Arrays.stream(quests)
                    .collect(Collectors.toUnmodifiableMap(Quest::getId, Function.identity()));
        }

        @Override
        public Map<String, Quest> getAllQuests() {
            return Map.copyOf(quests);
        }

        @Override
        public Map<String, Quest> getPlayableQuests() {
            return Map.copyOf(quests.entrySet().stream()
                    .filter(x -> !x.getValue().isDeprecated())
                    .collect(Collectors.toUnmodifiableMap(
                            Map.Entry::getKey, Map.Entry::getValue)
                    ));
        }

        @Override
        public Quest getQuest(String key) {
            return quests.get(key);
        }

        @Override
        public Map<String, Quest> getDeprecatedQuests() {
            return Map.copyOf(quests.entrySet().stream()
                    .filter(x -> x.getValue().isDeprecated())
                    .collect(Collectors.toUnmodifiableMap(
                            Map.Entry::getKey, Map.Entry::getValue)
                    ));
        }

        @Override
        public Collection<Requirement> getRequirements(String key) {
            Quest quest = quests.get(key);
            return quest == null ? List.of() : List.copyOf(quest.getRequirements());
        }

        @Override
        public List<Quest> getEligibleOffers(String npcId) {
            return List.of();
        }
    }
}
