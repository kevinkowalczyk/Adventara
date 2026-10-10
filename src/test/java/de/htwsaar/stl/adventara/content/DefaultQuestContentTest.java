package de.htwsaar.stl.adventara.content;

import de.htwsaar.stl.adventara.bootstrap.config.DefaultDefinitionConfig;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.infrastructure.parser.YamlCampaignParserImpl;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.infrastructure.parser.NpcParser;
import de.htwsaar.stl.adventara.npc.infrastructure.parser.NpcParserImpl;
import de.htwsaar.stl.adventara.testsupport.TestQuestSourceCatalog;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveSourceRule;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ObjectiveType;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.RequirementType;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.QuestValidator;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.QuestValidatorImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.cyclic.CyclicDependencyValidatorImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.name.SimpleFieldsRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.name.UniqueNameRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueKeyRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.requirement.RequirementTypeRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.requirement.RequirementValidationRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.requirement.UniqueNpcRequirementRule;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.rewards.RewardsRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fixture for the bundled content: two campaign chapters connected
 * in sequence plus three standalone quests, allowing validation of both story
 * ownership and globally available side content.
 */
class DefaultQuestContentTest {

    private static final int EXPECTED_STANDALONE_QUESTS = 4;
    private static final String VILLAGE_EXPLORATION_QUEST_ID = "routes_for_the_watch";
    private static final String TIMBER_QUEST_ID = "timber_for_the_barricades";
    private static final String DELIVERY_QUEST_ID = "supplies_for_the_watch";
    private static final String FARMER_SIDE_QUEST_ID = "the_old_farmers_request";
    private static final String MINER_SIDE_QUEST_ID = "the_miners_spare_tools";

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
    void bundledQuests_ShouldConnectNpcTimberDeliveryAndVillageExploration() {
        List<QuestConfig> quests = loadQuests();
        QuestConfig timber = questById(quests, TIMBER_QUEST_ID);
        QuestConfig delivery = questById(quests, DELIVERY_QUEST_ID);
        QuestConfig exploration = questById(quests, VILLAGE_EXPLORATION_QUEST_ID);

        assertThat(timber.getRequirements())
                .anySatisfy(requirement -> {
                    assertThat(requirement.getType()).isEqualTo(RequirementType.TALK_TO_NPC);
                    assertThat(requirement.getNpc()).isEqualTo("farmer");
                });
        assertThat(timber.getObjectives())
                .anySatisfy(objective -> assertThat(objective.getTag()).isEqualTo("minecraft:logs"));
        assertThat(delivery.getRequirements())
                .anySatisfy(requirement -> {
                    assertThat(requirement.getType()).isEqualTo(RequirementType.QUEST);
                    assertThat(requirement.getQuest()).isEqualTo(TIMBER_QUEST_ID);
                });
        assertThat(delivery.getObjectives())
                .singleElement()
                .satisfies(objective -> {
                    assertThat(objective.getType()).isEqualTo(ObjectiveType.DELIVERY);
                    assertThat(objective.getNpc()).isEqualTo("miner");
                    assertThat(objective.getItem()).isEqualTo("oak_log");
                    assertThat(objective.getAmount()).isEqualTo(8);
                });
        assertThat(exploration.getRequirements())
                .anySatisfy(requirement -> {
                    assertThat(requirement.getType()).isEqualTo(RequirementType.QUEST);
                    assertThat(requirement.getQuest()).isEqualTo(DELIVERY_QUEST_ID);
                });
    }

    @Test
    void bundledQuests_ShouldOfferStandaloneQuestAtFarmerAndMiner() {
        List<QuestConfig> quests = loadQuests();
        Set<String> campaignQuestIds = new HashSet<>();
        loadCampaigns().forEach(campaign -> campaignQuestIds.addAll(campaign.getQuests()));

        assertThat(List.of(FARMER_SIDE_QUEST_ID, MINER_SIDE_QUEST_ID))
                .noneMatch(campaignQuestIds::contains);
        assertThat(questById(quests, FARMER_SIDE_QUEST_ID).getRequirements())
                .anySatisfy(requirement -> {
                    assertThat(requirement.getType()).isEqualTo(RequirementType.TALK_TO_NPC);
                    assertThat(requirement.getNpc()).isEqualTo("farmer");
                });
        assertThat(questById(quests, MINER_SIDE_QUEST_ID).getRequirements())
                .anySatisfy(requirement -> {
                    assertThat(requirement.getType()).isEqualTo(RequirementType.TALK_TO_NPC);
                    assertThat(requirement.getNpc()).isEqualTo("miner");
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
                .as("the default catalogue should retain three standalone side quests")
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

    private InputStream resource(String path) {
        return Objects.requireNonNull(
                getClass().getClassLoader().getResourceAsStream(path),
                "Missing bundled resource: " + path
        );
    }
}
