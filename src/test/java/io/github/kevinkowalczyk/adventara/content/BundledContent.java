package io.github.kevinkowalczyk.adventara.content;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaValidator;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaParser;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaCatalog;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.parser.RewardsParserYamlImpl;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.registry.InMemoryRewardItemDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import io.github.kevinkowalczyk.adventara.testsupport.TestRewardItemTypeCatalog;
import io.github.kevinkowalczyk.adventara.bootstrap.config.DefaultDefinitionConfig;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.mapper.CampaignMapper;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.parser.YamlCampaignParserImpl;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.mapper.DialogueMapper;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.parser.DialogueParserYamlImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.mapper.NpcDefinitionMapper;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser.NpcParserImpl;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.ObjectiveFactory;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.QuestMapper;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryDialogueDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import java.io.InputStream;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Loads shipped resources directly; test resources cannot shadow the production catalogue. */
public final class BundledContent {
    final List<QuestConfig> questConfigs = DefaultDefinitionConfig.QUEST_FILES.stream()
            .map(file -> read("quests/" + file, input -> new YamlQuestParserImpl().parse(input))).toList();
    final List<CampaignConfig> campaignConfigs = DefaultDefinitionConfig.CAMPAIGN_FILES.stream()
            .map(file -> read("campaigns/" + file, input -> new YamlCampaignParserImpl().parse(input))).toList();
    final List<Campaign> campaigns = campaignConfigs.stream().map(new CampaignMapper()::map).toList();
    final List<DialogueConfig> dialogueConfigs = DefaultDefinitionConfig.DIALOGUE_FILES.stream()
            .map(file -> read("dialogues/" + file, input -> new DialogueParserYamlImpl().parse(input))).toList();
    final List<EncounterConfig> encounters = DefaultDefinitionConfig.ENCOUNTER_FILES.stream()
            .map(file -> read("encounters/" + file, input -> new EncounterParserYamlImpl().parse(input))).toList();
    final List<NpcDefinition> npcs = read("npcs.yml", input ->
            new NpcDefinitionMapper().map(new NpcParserImpl().parse(input)));
    /** Normalized ids of the bundled {@code rewards.yml}, validated like on the server. */
    final java.util.Set<String> rewardItemIds = read(DefaultDefinitionConfig.REWARD_FILE, input ->
            new InMemoryRewardItemDefinitionSource(() -> new RewardsParserYamlImpl().parse(input),
                    new RewardDefinitionValidator(TestRewardItemTypeCatalog.vanilla()), new RewardItemMapper())
                    .getAll().keySet());
    final AreaCatalog areas = bundledAreas();
    final Map<QuestId, Quest> quests = new LinkedHashMap<>();
    final Map<DialogueId, Dialogue> dialogues = new LinkedHashMap<>();

    public BundledContent() {
        QuestMapper mapper = new QuestMapper(new ObjectiveFactory(areas));
        questConfigs.forEach(config -> {
            Quest quest = mapper.map(config);
            if (quests.putIfAbsent(quest.id(), quest) != null) {
                throw new IllegalArgumentException("Duplicate quest " + quest.id());
            }
        });
        DialogueMapper dialogueMapper = new DialogueMapper(questCatalog());
        dialogueConfigs.forEach(config -> {
            Dialogue dialogue = dialogueMapper.apply(config);
            if (dialogues.putIfAbsent(dialogue.id(), dialogue) != null) {
                throw new IllegalArgumentException("Duplicate dialogue " + dialogue.id());
            }
        });
    }

    /** Exposes shipped quests through an in-memory query for cross-feature definition tests. */
    public QuestCatalogQuery questCatalog() {
        return InMemoryQuestDefinitions.catalogOf(quests.values());
    }

    /** Exposes shipped campaigns without an infrastructure mock or a fixed list of IDs. */
    public CampaignRepository campaignRepository() {
        var standalone = new HashSet<>(quests.keySet());
        campaigns.forEach(campaign -> standalone.removeAll(campaign.quests()));
        return new InMemoryCampaignRepository(campaigns, standalone);
    }

    InMemoryDialogueDefinitions npcDialogues() {
        var result = new InMemoryDialogueDefinitions();
        npcs.forEach(npc -> result.put(npc.id(), npc.dialogueIds().stream()
                .map(id -> dialogues.get(DialogueId.of(id))).toArray(Dialogue[]::new)));
        return result;
    }

    static AreaCatalog bundledAreas() {
        return read(DefaultDefinitionConfig.AREA_FILE, input ->
                new AreaCatalog(() -> new AreaParser().parse(input), new AreaValidator()));
    }

    static <T> T read(String path, Function<InputStream, T> parse) {
        try (InputStream input = DefaultDefinitionConfig.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI().resolve(path).toURL().openStream()) {
            return parse.apply(input);
        } catch (Exception exception) {
            throw new AssertionError("Could not read bundled resource " + path, exception);
        }
    }
}
