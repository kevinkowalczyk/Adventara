package io.github.kevinkowalczyk.adventara.bootstrap.config;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaValidator;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaParser;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaLoaderYamlImpl;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaCatalog;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement.RequiresRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement.StartRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name.CategoryRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.AreaReferenceRule;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.validator.NpcValidator;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader.YamlAchievementLoaderImpl;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.mapper.AchievementConfigMapper;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.validator.AchievementConfigValidator;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.loader.YamlCampaignLoaderImpl;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.mapper.CampaignMapper;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.parser.YamlCampaignParserImpl;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.validator.CampaignValidator;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.repository.YamlCampaignRepositoryImpl;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.loader.DialogueLoaderYamlImpl;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.mapper.DialogueMapper;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.parser.DialogueParserYamlImpl;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.registry.DialogueRegistry;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.registry.InMemoryDialogueDefinitionSource;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.DialogueValidator;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueConditionsRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueEncountersRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueIdentityRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueNodesRule;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterCatalogQueryService;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.loader.EncounterLoaderYamlImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.mapper.EncounterMapper;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry.EncounterRegistry;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidator;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterFieldsRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterSpawnRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterWavesRule;
import io.github.kevinkowalczyk.adventara.npc.application.service.NpcCatalogQueryService;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.InMemoryNpcDefinitionSource;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.loader.NpcLoaderImpl;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.mapper.NpcDefinitionMapper;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser.NpcParserImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.loader.YamlQuestLoaderImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.ObjectiveFactory;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.QuestMapper;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.registry.QuestRegistryImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidator;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name.SimpleFieldsRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name.UniqueNameRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.DeliveryNpcRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.EncounterObjectiveRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveSourceRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.rewards.RewardsRule;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.service.RewardItemCatalogQueryService;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.loader.RewardsLoaderYamlImpl;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.parser.RewardsParserYamlImpl;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.registry.InMemoryRewardItemDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import io.github.kevinkowalczyk.adventara.testsupport.FakeAchievementSources;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.TestGameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.testsupport.TestRewardItemTypeCatalog;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Loads every definition catalogue from a data folder in the order of a server start, with the production
 * configuration, loaders and validators. Only the plugin and the platform catalogues are replaced.
 */
record DefinitionStartup(
        NpcCatalogQueryService npcs,
        RewardItemCatalogQueryService rewards,
        AreaCatalog areas,
        InMemoryQuestDefinitions quests,
        CampaignRepository campaigns,
        EncounterRegistry encounters,
        List<Dialogue> dialogues,
        Map<String, Achievement> achievements
) {

    static DefinitionStartup start(Path dataFolder, boolean defaultContent) throws IOException {
        AppConfig app = new AppConfig();
        DefaultDefinitionConfig defaults = new DefaultDefinitionConfig(plugin(dataFolder, defaultContent));
        var sources = TestGameplaySourceCatalog.vanilla();

        var npcs = new NpcCatalogQueryService(new InMemoryNpcDefinitionSource(new NpcDefinitionConfig().getNpcs(
                dataFolder, defaults,
                new NpcLoaderImpl(dataFolder, new NpcParserImpl(), new NpcValidator(), new NpcDefinitionMapper()))));
        var rewards = new RewardItemCatalogQueryService(new InMemoryRewardItemDefinitionSource(
                new RewardsLoaderYamlImpl(new RewardsParserYamlImpl(), app.rewardsFile(dataFolder, defaults)),
                new RewardDefinitionValidator(TestRewardItemTypeCatalog.vanilla()), new RewardItemMapper()));
        var areas = new AreaCatalog(
                new AreaLoaderYamlImpl(new AreaParser(), app.areaFile(dataFolder, defaults)), new AreaValidator());
        var encounters = new EncounterRegistry(new EncounterLoaderYamlImpl(new EncounterParserYamlImpl(), dataFolder),
                new EncounterValidator(List.of(new EncounterFieldsRule(), new EncounterSpawnRule(),
                        new EncounterWavesRule(sources))),
                new EncounterMapper(areas), areas, app.encounterResourceNames(dataFolder, defaults));
        var encounterCatalog = new EncounterCatalogQueryService(encounters);
        var questRules = List.of(new SimpleFieldsRule(), new UniqueNameRule(), new ObjectivesRule(),
                new AreaReferenceRule(),
                new ObjectiveSourceRule(sources, TestRewardItemTypeCatalog.vanilla()),
                new ObjectivesUniqueTargetRule(),
                new DeliveryNpcRule(), new EncounterObjectiveRule(encounterCatalog), new CategoryRule(),
                new StartRule(), new RequiresRule(), new RewardsRule());
        var loadedQuests = new QuestRegistryImpl(npcs, new YamlQuestLoaderImpl(new YamlQuestParserImpl(), dataFolder),
                new QuestValidator(questRules), app.questResourceNames(dataFolder, defaults),
                new QuestMapper(new ObjectiveFactory(areas)),
                rewards, areas).loadValidatedQuests();
        var questCatalog = InMemoryQuestDefinitions.catalogOf(loadedQuests);
        var campaigns = new YamlCampaignRepositoryImpl(
                new YamlCampaignLoaderImpl(new YamlCampaignParserImpl(), dataFolder), new CampaignValidator(),
                new CampaignMapper(), questCatalog, app.campaignResourceNames(dataFolder, defaults));
        List<Dialogue> dialogues = new ArrayList<>();
        var dialogueRegistry = new DialogueRegistry(
                new DialogueLoaderYamlImpl(new DialogueParserYamlImpl(), dataFolder),
                new DialogueValidator(List.of(new DialogueIdentityRule(), new DialogueNodesRule(),
                        new DialogueConditionsRule(), new DialogueEncountersRule())),
                new DialogueMapper(questCatalog), app.dialogueResourceNames(dataFolder, defaults), questCatalog,
                encounterCatalog) {
            @Override
            public List<Dialogue> loadValidatedDialogues() {
                dialogues.addAll(super.loadValidatedDialogues());
                return dialogues;
            }
        };
        // Building the source also checks the dialogues the NPCs refer to.
        new InMemoryDialogueDefinitionSource(dialogueRegistry, npcs);
        var achievements = new AchievementConfig().achievements(dataFolder, defaults, new YamlAchievementLoaderImpl(
                new YamlAchievementParserImpl(),
                new AchievementConfigValidator(questCatalog, campaigns, new FakeAchievementSources().providers(), sources),
                new AchievementConfigMapper(), dataFolder));
        return new DefinitionStartup(npcs, rewards, areas, new InMemoryQuestDefinitions(loadedQuests), campaigns, encounters,
                dialogues, achievements);
    }

    /** A plugin whose {@code saveResource} copies the shipped files, which test resources must not shadow. */
    private static JavaPlugin plugin(Path dataFolder, boolean defaultContent) {
        JavaPlugin plugin = mock(JavaPlugin.class);
        YamlConfiguration config = new YamlConfiguration();
        config.set("default-content.enabled", defaultContent);
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getResource(anyString())).thenAnswer(call ->
                Files.newInputStream(bundledResources().resolve(call.<String>getArgument(0))));
        doAnswer(call -> {
            Path target = dataFolder.resolve(call.<String>getArgument(0));
            Files.createDirectories(target.getParent());
            if (Files.notExists(target) || call.<Boolean>getArgument(1)) {
                Files.copy(bundledResources().resolve(call.<String>getArgument(0)), target,
                        StandardCopyOption.REPLACE_EXISTING);
            }
            return null;
        }).when(plugin).saveResource(anyString(), anyBoolean());
        return plugin;
    }

    private static Path bundledResources() throws URISyntaxException {
        return Path.of(DefaultDefinitionConfig.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    }
}
