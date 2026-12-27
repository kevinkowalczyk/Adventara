package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.validator.NpcValidator;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.application.service.NpcCatalogQueryService;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.InMemoryNpcDefinitionSource;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.loader.NpcLoaderImpl;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.mapper.NpcDefinitionMapper;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser.NpcParserImpl;
import io.github.kevinkowalczyk.adventara.quest.domain.definition.registry.QuestRegistry;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.loader.YamlQuestLoaderImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.ObjectiveFactory;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.QuestMapper;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.RequirementFactory;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.registry.QuestRegistryImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidatorImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.cyclic.CyclicDependencyValidatorImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name.SimpleFieldsRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name.UniqueNameRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveAreaRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveSourceRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueKeyRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement.RequirementTypeRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement.RequirementValidationRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement.UniqueNpcRequirementRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.rewards.RewardsRule;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardItemCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.service.RewardItemCatalogQueryService;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.loader.RewardsFile;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.loader.RewardsLoaderYamlImpl;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.parser.RewardsParserYamlImpl;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.registry.InMemoryRewardItemDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * The quest YAML fixtures under {@code src/test/resources}, loaded with the production loader,
 * parser, mapper, validator and registry classes, without Spring.
 *
 * <p>The NPC and reward catalogues the quest validator needs are loaded the same way. The quest
 * IDs below are the village-story quests of {@code quests/dao-integration}.</p>
 */
public final class QuestDefinitionFixtures {

    public static final QuestId GATHER_TIMBER_QUEST_ID = QuestId.of("gather_timber_for_the_watch");
    public static final QuestId DEFEND_WATCH_QUEST_ID = QuestId.of("defend_the_village_watch");
    public static final QuestId RETIRED_ERRAND_QUEST_ID = QuestId.of("retired_millers_errand");
    public static final QuestId DISCOVER_ANCIENT_CITY_QUEST_ID = QuestId.of("discover_ancient_echoes");
    public static final QuestId DELIVER_BARRICADE_SUPPLIES_QUEST_ID = QuestId.of("deliver_barricade_supplies");

    /** The five village-story quests, relative to the {@code quests} folder. */
    public static final List<String> DAO_INTEGRATION_RESOURCES = List.of(
            "dao-integration/gather_timber_for_the_watch.yml",
            "dao-integration/defend_the_village_watch.yml",
            "dao-integration/retired_millers_errand.yml",
            "dao-integration/discover_ancient_echoes.yml",
            "dao-integration/deliver_barricade_supplies.yml"
    );

    /** The plugin data folder of the test resources, as {@code TestConfig} resolves it. */
    static final Path DATA_FOLDER = Path.of("src/test/resources");

    private QuestDefinitionFixtures() {
    }

    /**
     * The YAML files directly inside {@code quests} (the set {@code TestConfig} loads), sorted by
     * name. The subfolder {@code dao-integration} is not included.
     */
    public static List<String> topLevelResources() {
        Path directory = DATA_FOLDER.resolve("quests");
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(path -> !Files.isDirectory(path))
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".yml") || name.endsWith(".yaml"))
                    .sorted()
                    .toList();
        } catch (IOException exception) {
            throw new UncheckedIOException("could not list " + directory, exception);
        }
    }

    /**
     * Builds the quest registry the way production does: NPCs and rewards first, then every named
     * quest file is parsed, validated, checked for cycles and mapped to domain quests.
     */
    public static QuestRegistry registry(List<String> resourceNames) {
        NpcCatalogQuery npcs = new NpcCatalogQueryService(new InMemoryNpcDefinitionSource(npcDefinitions()));
        RewardItemCatalogQuery rewardItems = new RewardItemCatalogQueryService(new InMemoryRewardItemDefinitionSource(
                new RewardsLoaderYamlImpl(new RewardsParserYamlImpl(),
                        new RewardsFile(DATA_FOLDER.resolve("rewards.yml"))),
                new RewardDefinitionValidator(TestRewardItemTypeCatalog.vanilla()),
                new RewardItemMapper()));
        QuestMapper mapper = new QuestMapper(new ObjectiveFactory(), new RequirementFactory());

        return new QuestRegistryImpl(
                npcs,
                new YamlQuestLoaderImpl(new YamlQuestParserImpl(), DATA_FOLDER),
                new QuestValidatorImpl(List.of(
                        new SimpleFieldsRule(),
                        new UniqueNameRule(),
                        new ObjectivesRule(),
                        new ObjectiveAreaRule(),
                        new ObjectiveSourceRule(TestGameplaySourceCatalog.vanilla()),
                        new ObjectivesUniqueTargetRule(),
                        new ObjectivesUniqueKeyRule(),
                        new RequirementTypeRule(),
                        new RequirementValidationRule(),
                        new UniqueNpcRequirementRule(),
                        new RewardsRule())),
                resourceNames,
                new CyclicDependencyValidatorImpl(),
                mapper,
                rewardItems);
    }

    private static List<NpcDefinition> npcDefinitions() {
        return new NpcLoaderImpl(DATA_FOLDER, new NpcParserImpl(), new NpcValidator(), new NpcDefinitionMapper())
                .loadAllNpcs();
    }
}
