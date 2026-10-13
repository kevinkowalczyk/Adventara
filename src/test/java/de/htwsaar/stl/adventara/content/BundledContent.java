package de.htwsaar.stl.adventara.content;

import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.parser.RewardsParserYamlImpl;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.registry.InMemoryRewardItemDefinitionSource;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import de.htwsaar.stl.adventara.testsupport.TestRewardItemTypeCatalog;
import de.htwsaar.stl.adventara.bootstrap.config.DefaultDefinitionConfig;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.infrastructure.parser.YamlCampaignParserImpl;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.mapper.DialogueMapper;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.parser.DialogueParserYamlImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.infrastructure.definition.mapper.NpcDefinitionMapper;
import de.htwsaar.stl.adventara.npc.infrastructure.definition.parser.NpcParserImpl;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.ObjectiveFactory;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.QuestMapper;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.RequirementFactory;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import de.htwsaar.stl.adventara.testsupport.InMemoryCampaignRepository;
import de.htwsaar.stl.adventara.testsupport.InMemoryDialogueDefinitions;
import de.htwsaar.stl.adventara.testsupport.InMemoryQuestDefinitions;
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
    final List<Campaign> campaigns = DefaultDefinitionConfig.CAMPAIGN_FILES.stream()
            .map(file -> read("campaigns/" + file, input -> new YamlCampaignParserImpl().parse(input))).toList();
    final List<DialogueConfig> dialogueConfigs = DefaultDefinitionConfig.DIALOGUE_FILES.stream()
            .map(file -> read("dialogues/" + file, input -> new DialogueParserYamlImpl().parse(input))).toList();
    final List<EncounterConfig> encounters = DefaultDefinitionConfig.ENCOUNTER_FILES.stream()
            .map(file -> read("encounters/" + file, input -> new EncounterParserYamlImpl().parse(input))).toList();
    final List<NpcDefinition> npcs = read("npcs.yml", input ->
            new NpcDefinitionMapper().map("npcs.yml", new NpcParserImpl().parse(input)));
    /** Normalized ids of the bundled {@code rewards.yml}, validated like on the server. */
    final java.util.Set<String> rewardItemIds = read(DefaultDefinitionConfig.REWARD_FILE, input ->
            new InMemoryRewardItemDefinitionSource(() -> new RewardsParserYamlImpl().parse(input),
                    new RewardDefinitionValidator(TestRewardItemTypeCatalog.vanilla()), new RewardItemMapper())
                    .getAll().keySet());
    final Map<String, Quest> quests = new LinkedHashMap<>();
    final Map<String, Dialogue> dialogues = new LinkedHashMap<>();

    public BundledContent() {
        QuestMapper mapper = new QuestMapper(new ObjectiveFactory(), new RequirementFactory());
        questConfigs.forEach(config -> {
            Quest quest = mapper.map(config);
            if (quests.putIfAbsent(quest.id(), quest) != null) {
                throw new IllegalArgumentException("Duplicate quest " + quest.id());
            }
        });
        dialogueConfigs.forEach(config -> {
            Dialogue dialogue = new DialogueMapper().apply(config);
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
        campaigns.forEach(campaign -> standalone.removeAll(campaign.getQuests()));
        return new InMemoryCampaignRepository(campaigns, standalone);
    }

    InMemoryDialogueDefinitions npcDialogues() {
        var result = new InMemoryDialogueDefinitions();
        npcs.forEach(npc -> result.put(npc.id(), npc.dialogues().stream()
                .map(dialogues::get).toArray(Dialogue[]::new)));
        return result;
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
