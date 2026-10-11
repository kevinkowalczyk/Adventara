package de.htwsaar.stl.adventara.content;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.bootstrap.config.DefaultDefinitionConfig;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.infrastructure.parser.YamlCampaignParserImpl;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.parser.DialogueParserYamlImpl;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.DialogueValidatorImpl;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.rules.DialogueConditionsRule;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.rules.DialogueEncountersRule;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.rules.DialogueIdentityRule;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.rules.DialogueNodesRule;
import de.htwsaar.stl.adventara.encounters.infrastructure.config.EncounterConfig;
import de.htwsaar.stl.adventara.encounters.infrastructure.parser.EncounterParserYamlImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.validator.EncounterValidatorImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.validator.rules.EncounterFieldsRule;
import de.htwsaar.stl.adventara.encounters.infrastructure.validator.rules.EncounterSpawnRule;
import de.htwsaar.stl.adventara.encounters.infrastructure.validator.rules.EncounterWavesRule;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.infrastructure.parser.NpcParser;
import de.htwsaar.stl.adventara.npc.infrastructure.parser.NpcParserImpl;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ObjectiveType;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.QuestValidator;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.QuestValidatorImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.cyclic.CyclicDependencyValidatorImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.name.SimpleFieldsRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.name.UniqueNameRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveSourceRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueKeyRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.requirement.RequirementTypeRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.requirement.RequirementValidationRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.requirement.UniqueNpcRequirementRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.rewards.RewardsRule;
import de.htwsaar.stl.adventara.testsupport.TestQuestSourceCatalog;
import java.io.InputStream;
import java.net.URI;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Validates two short optional campaigns and independent standalone jobs with only two NPCs.
 */
class DefaultQuestContentTest {

    private static final int EXPECTED_STANDALONE_QUESTS = 9;
    private static final String VILLAGE_EXPLORATION_QUEST_ID = "routes_for_the_watch";
    private static final String DELIVERY_QUEST_ID = "supplies_for_the_watch";
    private static final String FARMER_SIDE_QUEST_ID = "the_old_farmers_request";
    private static final String MINER_SIDE_QUEST_ID = "the_miners_spare_tools";

    private final DialogueParserYamlImpl dialogueParser = new DialogueParserYamlImpl();
    private final EncounterParserYamlImpl encounterParser = new EncounterParserYamlImpl();
    private final DialogueValidatorImpl dialogueValidator = new DialogueValidatorImpl(List.of(
            new DialogueIdentityRule(), new DialogueNodesRule(),
            new DialogueConditionsRule(), new DialogueEncountersRule()));
    private final EncounterValidatorImpl encounterValidator = new EncounterValidatorImpl(List.of(
            new EncounterFieldsRule(), new EncounterSpawnRule(),
            new EncounterWavesRule(TestQuestSourceCatalog.vanilla())));
    private YamlQuestParserImpl questParser;
    private YamlCampaignParserImpl campaignParser;
    private QuestValidator questValidator;
    private NpcParser npcParser;

    @BeforeEach
    void setUp() {
        npcParser = new NpcParserImpl();
        questParser = new YamlQuestParserImpl();
        campaignParser = new YamlCampaignParserImpl();
        questValidator = new QuestValidatorImpl(List.of(
                new SimpleFieldsRule(),
                new UniqueNameRule(),
                new ObjectivesRule(),
                new ObjectiveSourceRule(TestQuestSourceCatalog.vanilla()),
                new ObjectivesUniqueTargetRule(),
                new ObjectivesUniqueKeyRule(),
                new RequirementTypeRule(),
                new RequirementValidationRule(),
                new UniqueNpcRequirementRule(),
                new RewardsRule()
        ));
    }

    @Test
    void bundledQuests_ShouldBeValidAcyclicAndUseImplementedQuestTypes() {
        // Arrange
        List<QuestConfig> quests = loadQuests();
        List<NpcDefinition> npcs = loadNpcs();

        // Act
        var validationErrors = questValidator.validateAll(quests, npcs);
        boolean cycleFree = new CyclicDependencyValidatorImpl()
                .validateNoCyclicDependencies(quests);

        // Assert
        assertThat(validationErrors)
                .as("bundled quests should satisfy every production validation rule")
                .isEmpty();
        assertThat(cycleFree)
                .as("bundled quest requirements should not contain a dependency cycle")
                .isTrue();
        assertThat(quests)
                .as("default content should exercise the implemented exploration quest type")
                .extracting(QuestConfig::getQuestType)
                .contains(QuestType.EXPLORATION);
    }

    @Test
    void bundledQuests_ShouldIncludeVillageExplorationStory() {
        // Act
        QuestConfig villageQuest = loadQuests().stream()
                .filter(quest -> VILLAGE_EXPLORATION_QUEST_ID.equals(quest.getId()))
                .findFirst()
                .orElseThrow();

        // Assert
        assertThat(villageQuest.getQuestType())
                .as("the Ashwood settlement quest should be categorized as exploration")
                .isEqualTo(QuestType.EXPLORATION);
        assertThat(villageQuest.getObjectives())
                .as("the quest should advance only when the player discovers villages")
                .singleElement()
                .satisfies(objective -> {
                    assertThat(objective.getTarget()).isEqualTo("VILLAGE");
                    assertThat(objective.getAmount()).isEqualTo(2);
                });
    }

    @Test
    void bundledQuests_ShouldBeJournalAccessibleWithoutQuestOrNpcPrerequisites() {
        // Arrange
        List<QuestConfig> quests = loadQuests();

        // Act / Assert
        assertThat(quests).allSatisfy(quest -> {
            assertThat(quest.getMethod()).isEqualTo(Availability.DEFAULT);
            assertThat(quest.getRequirements()).isEmpty();
        });
    }

    @Test
    void bundledQuests_ShouldUseOnlyTwoNpcsAndKeepStandaloneDeliveriesAccessible() {
        // Arrange
        List<QuestConfig> quests = loadQuests();
        Set<String> campaignQuestIds = new HashSet<>();
        loadCampaigns().forEach(campaign -> campaignQuestIds.addAll(campaign.getQuests()));

        // Act / Assert
        assertThat(loadNpcs()).extracting(NpcDefinition::getId).containsExactly("farmer", "miner");
        assertThat(loadNpcs().stream().filter(npc -> npc.getId().equals("miner")).findFirst().orElseThrow()
                .getDialogues()).isEmpty();
        assertThat(List.of(FARMER_SIDE_QUEST_ID, MINER_SIDE_QUEST_ID, DELIVERY_QUEST_ID,
                VILLAGE_EXPLORATION_QUEST_ID, "miners_materials"))
                .noneMatch(campaignQuestIds::contains);
        assertThat(questById(quests, DELIVERY_QUEST_ID).getObjectives()).singleElement()
                .satisfies(objective -> {
                    assertThat(objective.getType()).isEqualTo(ObjectiveType.DELIVERY);
                    assertThat(objective.getNpc()).isEqualTo("miner");
                    assertThat(objective.getItem()).isEqualTo("oak_log");
                    assertThat(objective.getAmount()).isEqualTo(8);
                });
    }

    @Test
    void bundledDialoguesAndEncounter_ShouldBeValidAndMatchTheSouthfieldDefense() {
        // Arrange
        List<QuestConfig> quests = loadQuests();
        List<DialogueConfig> dialogues = DefaultDefinitionConfig.DIALOGUE_FILES.stream()
                .map(file -> {
                    try (InputStream input = resource("dialogues/" + file)) {
                        return dialogueParser.parse(input);
                    } catch (Exception exception) {
                        throw new AssertionError("Could not parse bundled dialogue " + file, exception);
                    }
                }).toList();
        EncounterConfig encounter;
        try (InputStream input = resource("encounters/farmer_rescue.yml")) {
            encounter = encounterParser.parse(input);
        } catch (Exception exception) {
            throw new AssertionError("Could not parse bundled encounter", exception);
        }
        Set<String> questIds = quests.stream().map(QuestConfig::getId)
                .collect(java.util.stream.Collectors.toSet());
        Set<String> dialogueIds = dialogues.stream().map(DialogueConfig::getId)
                .collect(java.util.stream.Collectors.toSet());
        var defense = questById(quests, "defend_ashwood");

        // Act
        var dialogueErrors = dialogueValidator.validateAll(dialogues, questIds, Set.of(encounter.getId()));
        var encounterErrors = encounterValidator.validateAll(List.of(encounter));

        // Assert
        assertThat(dialogueErrors).isEmpty();
        assertThat(encounterErrors).isEmpty();
        assertThat(loadNpcs()).allSatisfy(npc -> assertThat(npc.getDialogues()).isSubsetOf(dialogueIds));
        assertThat(encounter.getWaves()).hasSize(2);
        assertThat(encounter.getWaves().get(1).getDelaySeconds()).isEqualTo(5);
        defense.getObjectives().forEach(objective -> {
            int enemyCount = encounter.getWaves().stream().flatMap(wave -> wave.getEnemies().stream())
                    .filter(enemy -> enemy.getTarget().equals(objective.getTarget()))
                    .mapToInt(enemy -> enemy.getAmount()).sum();
            assertThat(enemyCount).isEqualTo(objective.getAmount());
            assertThat(encounter.getSpawn().getWorld()).isEqualTo(objective.getArea().getWorld());
            assertThat(encounter.getSpawn().getCenter().getX()).isEqualTo(objective.getArea().getCenter().getX());
            assertThat(encounter.getSpawn().getCenter().getZ()).isEqualTo(objective.getArea().getCenter().getZ());
            assertThat(encounter.getSpawn().getRadius()).isLessThanOrEqualTo(objective.getArea().getRadius());
        });
    }

    @Test
    void bundledCampaigns_ShouldReferenceExistingQuestsAndCampaigns() {
        // Arrange
        List<QuestConfig> quests = loadQuests();
        List<Campaign> campaigns = loadCampaigns();
        Set<String> questKeys = quests.stream().map(QuestConfig::getId).collect(java.util.stream.Collectors.toSet());
        Set<String> campaignIds = campaigns.stream().map(Campaign::getId).collect(java.util.stream.Collectors.toSet());

        // Act
        Set<String> assignedQuestNames = new HashSet<>();
        campaigns.forEach(campaign -> assignedQuestNames.addAll(campaign.getQuests()));

        // Assert
        assertThat(campaigns).allSatisfy(campaign -> {
            assertThat(campaign.getQuests()).hasSize(2);
            assertThat(campaign.getRequirements()).isEmpty();
        });
        assertThat(campaigns)
                .as("every campaign quest should exist in the bundled quest catalogue")
                .allSatisfy(campaign -> assertThat(campaign.getQuests()).isSubsetOf(questKeys));
        assertThat(campaigns)
                .as("every final quest should belong to the campaign it completes")
                .allSatisfy(campaign -> assertThat(campaign.getQuests())
                        .contains(campaign.getCompletion().getFinalQuest()));
        assertThat(campaigns)
                .as("campaign requirements should reference bundled campaigns")
                .allSatisfy(campaign -> campaign.getRequirements().forEach(requirement ->
                        assertThat(campaignIds).contains(requirement.getCampaign())));
        assertThat(campaigns)
                .as("configured follow-up ids should reference bundled campaigns")
                .allSatisfy(campaign -> campaign.getNextCampaigns().forEach(nextCampaign ->
                        assertThat(campaignIds).contains(nextCampaign)));
        assertThat(questKeys.size() - assignedQuestNames.size())
                .as("the default catalogue should retain nine independent standalone quests")
                .isEqualTo(EXPECTED_STANDALONE_QUESTS);
    }

    private List<QuestConfig> loadQuests() {
        return DefaultDefinitionConfig.QUEST_FILES.stream().map(this::parseQuest).toList();
    }

    private QuestConfig questById(List<QuestConfig> quests, String id) {
        return quests.stream().filter(quest -> id.equals(quest.getId())).findFirst().orElseThrow();
    }

    private List<Campaign> loadCampaigns() {
        return DefaultDefinitionConfig.CAMPAIGN_FILES.stream().map(this::parseCampaign).toList();
    }

    private QuestConfig parseQuest(String resourceName) {
        try (InputStream input = resource("quests/" + resourceName)) {
            return questParser.parse(input);
        } catch (Exception exception) {
            throw new AssertionError("Could not parse bundled quest " + resourceName, exception);
        }
    }

    private List<NpcDefinition> loadNpcs() {
        try (InputStream input = resource("npcs.yml")) {
            return npcParser.parse(input);
        } catch (Exception exception) {
            throw new AssertionError("Could not parse bundled NPCs npcs.yml", exception);
        }
    }

    private Campaign parseCampaign(String resourceName) {
        try (InputStream input = resource("campaigns/" + resourceName)) {
            return campaignParser.parse(input);
        } catch (Exception exception) {
            throw new AssertionError("Could not parse bundled campaign " + resourceName, exception);
        }
    }

    /** Reads the shipped resources without allowing test fixtures to shadow their names. */
    private InputStream resource(String path) {
        try {
            URI resourceRoot = DefaultDefinitionConfig.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI();
            return resourceRoot.resolve(path).toURL().openStream();
        } catch (Exception exception) {
            throw new AssertionError("Missing bundled resource: " + path, exception);
        }
    }
}
