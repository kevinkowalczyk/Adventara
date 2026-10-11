package de.htwsaar.stl.adventara.content;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.bootstrap.config.DefaultDefinitionConfig;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.domain.model.CampaignType;
import de.htwsaar.stl.adventara.campaign.infrastructure.parser.YamlCampaignParserImpl;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.ConditionContext;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.mapper.DialogueMapper;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.parser.DialogueParserYamlImpl;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.validator.DialogueValidatorImpl;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.validator.rules.DialogueConditionsRule;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.validator.rules.DialogueEncountersRule;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.validator.rules.DialogueIdentityRule;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.validator.rules.DialogueNodesRule;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.validator.EncounterValidatorImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.validator.rules.EncounterFieldsRule;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.validator.rules.EncounterSpawnRule;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.validator.rules.EncounterWavesRule;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.infrastructure.definition.mapper.NpcDefinitionMapper;
import de.htwsaar.stl.adventara.npc.infrastructure.definition.parser.NpcParser;
import de.htwsaar.stl.adventara.npc.infrastructure.definition.parser.NpcParserImpl;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ObjectiveType;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.RequirementType;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.QuestValidator;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.QuestValidatorImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.cyclic.CyclicDependencyValidatorImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.name.SimpleFieldsRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.name.UniqueNameRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveAreaRule;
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
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Validates linked campaigns, NPC unlocks and standalone area examples with only two NPCs.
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
                new ObjectiveAreaRule(),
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
    void bundledQuests_ShouldRequireNpcUnlockForThreeOffers() {
        // Arrange
        List<QuestConfig> quests = loadQuests();
        Map<String, String> expectedContacts = Map.of(
                "timber_for_the_barricades", "farmer",
                "rebuild_the_arsenal", "miner",
                MINER_SIDE_QUEST_ID, "miner"
        );

        // Act
        List<QuestConfig> npcOffers = quests.stream()
                .filter(quest -> quest.getRequirements().stream()
                        .anyMatch(requirement -> requirement.getType() == RequirementType.TALK_TO_NPC))
                .toList();

        // Assert
        assertThat(npcOffers).extracting(QuestConfig::getId)
                .containsExactlyInAnyOrderElementsOf(expectedContacts.keySet());
        assertThat(npcOffers).allSatisfy(quest -> {
            assertThat(quest.getMethod()).isEqualTo(Availability.DEFAULT);
            assertThat(quest.getRequirements().stream()
                    .filter(requirement -> requirement.getType() == RequirementType.TALK_TO_NPC))
                    .singleElement().satisfies(requirement -> {
                assertThat(requirement.getType()).isEqualTo(RequirementType.TALK_TO_NPC);
                assertThat(requirement.getNpc()).isEqualTo(expectedContacts.get(quest.getId()));
            });
        });
    }

    @Test
    void bundledQuests_ShouldConnectPreparationAndCombatThroughCompletedQuests() {
        // Arrange
        List<QuestConfig> quests = loadQuests();
        Map<String, String> precedingQuests = Map.of(
                "defend_ashwood", "timber_for_the_barricades",
                "last_stand_at_dawn", "rebuild_the_arsenal",
                "miners_materials", "a_lumberjacks_day",
                "supplies_for_the_watch", "a_lumberjacks_day",
                "the_miners_spare_tools", "miners_materials",
                "routes_for_the_watch", "scouts_on_the_road",
                "creatures_at_the_treeline", "routes_for_the_watch",
                "storm_the_raider_camp", "creatures_at_the_treeline"
        );

        // Act / Assert
        assertThat(quests).allSatisfy(quest -> {
            assertThat(quest.getMethod()).isEqualTo(Availability.DEFAULT);
            List<String> prerequisites = quest.getRequirements().stream()
                    .filter(requirement -> requirement.getType() == RequirementType.QUEST)
                    .map(requirement -> requirement.getQuest())
                    .toList();
            if (precedingQuests.containsKey(quest.getId())) {
                assertThat(prerequisites).containsExactly(precedingQuests.get(quest.getId()));
            } else {
                assertThat(prerequisites).isEmpty();
            }
        });
        assertThat(List.of("a_lumberjacks_day", FARMER_SIDE_QUEST_ID, "scouts_on_the_road"))
                .allSatisfy(id -> assertThat(questById(quests, id).getRequirements()).isEmpty());
    }

    @Test
    void bundledQuests_ShouldLimitAreasToTwoStandalonePatrols() {
        // Arrange
        List<QuestConfig> quests = loadQuests();
        Set<String> campaignQuestIds = new HashSet<>();
        loadCampaigns().forEach(campaign -> campaignQuestIds.addAll(campaign.getQuests()));

        // Act
        List<QuestConfig> areaQuests = quests.stream()
                .filter(quest -> quest.getObjectives().stream()
                        .anyMatch(objective -> objective.getArea() != null))
                .toList();

        // Assert
        assertThat(areaQuests).extracting(QuestConfig::getId).containsExactlyInAnyOrder(
                "creatures_at_the_treeline", "storm_the_raider_camp");
        assertThat(areaQuests).allSatisfy(quest ->
                assertThat(campaignQuestIds).doesNotContain(quest.getId()));
        assertThat(quests.stream().filter(quest -> campaignQuestIds.contains(quest.getId())))
                .allSatisfy(quest -> assertThat(quest.getObjectives())
                        .allSatisfy(objective -> assertThat(objective.getArea()).isNull()));
    }

    @Test
    void bundledQuests_ShouldUseOnlyTwoNpcsAndKeepStandaloneDeliveriesAccessible() {
        // Arrange
        List<QuestConfig> quests = loadQuests();
        Set<String> campaignQuestIds = new HashSet<>();
        loadCampaigns().forEach(campaign -> campaignQuestIds.addAll(campaign.getQuests()));

        // Act / Assert
        assertThat(loadNpcs()).extracting(NpcDefinition::id).containsExactly("farmer", "miner");
        assertThat(loadNpcs().stream().filter(npc -> npc.id().equals("miner")).findFirst().orElseThrow()
                .dialogues()).isEmpty();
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
    void bundledDialoguesAndEncounter_ShouldMatchDefenseTargetsWithoutQuestAreas() {
        // Arrange
        List<QuestConfig> quests = loadQuests();
        List<DialogueConfig> dialogues = loadDialogues();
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
        assertThat(loadNpcs()).allSatisfy(npc -> assertThat(npc.dialogues()).isSubsetOf(dialogueIds));
        assertThat(encounter.getWaves()).hasSize(2);
        assertThat(encounter.getWaves().get(1).getDelaySeconds()).isEqualTo(5);
        defense.getObjectives().forEach(objective -> {
            int enemyCount = encounter.getWaves().stream().flatMap(wave -> wave.getEnemies().stream())
                    .filter(enemy -> enemy.getTarget().equals(objective.getTarget()))
                    .mapToInt(enemy -> enemy.getAmount()).sum();
            assertThat(enemyCount).isEqualTo(objective.getAmount());
            assertThat(objective.getArea()).isNull();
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
        assertThat(campaigns).allSatisfy(campaign ->
                assertThat(campaign.getQuests()).hasSize(2));
        Campaign ashwood = campaigns.stream()
                .filter(campaign -> campaign.getId().equals("ashwood_alarm"))
                .findFirst().orElseThrow();
        Campaign brokenBanner = campaigns.stream()
                .filter(campaign -> campaign.getId().equals("broken_banner"))
                .findFirst().orElseThrow();
        assertThat(ashwood.getRequirements()).isEmpty();
        assertThat(ashwood.getNextCampaigns()).containsExactly("broken_banner");
        assertThat(brokenBanner.getRequirements()).singleElement().satisfies(requirement -> {
            assertThat(requirement.getType()).isEqualTo(CampaignType.CAMPAIGN_COMPLETED);
            assertThat(requirement.getCampaign()).isEqualTo(ashwood.getId());
        });
        assertThat(brokenBanner.getNextCampaigns()).isEmpty();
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

    @Test
    void farmerDialogue_ShouldPreserveNpcMenuAccessUntilTimberQuestIsCompleted() {
        // Arrange
        DialogueConfig farmerConfig = loadDialogues().stream()
                .filter(dialogue -> dialogue.getId().equals("farmer_help"))
                .findFirst().orElseThrow();
        var farmerDialogue = new DialogueMapper().apply(farmerConfig);

        for (QuestStatus status : QuestStatus.values()) {
            // Act
            boolean available = farmerDialogue.isAvailable(new ConditionContext(
                    Map.of("timber_for_the_barricades", status), List.of(), Map.of()));

            // Assert
            assertThat(available).as("encounter dialogue availability at %s", status)
                    .isEqualTo(status == QuestStatus.COMPLETED);
        }
    }

    /** Parses the shipped dialogues so condition and reference checks use actual content. */
    private List<DialogueConfig> loadDialogues() {
        return DefaultDefinitionConfig.DIALOGUE_FILES.stream().map(file -> {
            try (InputStream input = resource("dialogues/" + file)) {
                return dialogueParser.parse(input);
            } catch (Exception exception) {
                throw new AssertionError("Could not parse bundled dialogue " + file, exception);
            }
        }).toList();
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
            return new NpcDefinitionMapper().map("npcs.yml", npcParser.parse(input));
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
