package de.htwsaar.stl.questplugin.content;

import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.domain.parser.YamlCampaignParserImpl;
import de.htwsaar.stl.questplugin.config.DefaultDefinitionConfig;
import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import de.htwsaar.stl.questplugin.npc.parser.NpcParser;
import de.htwsaar.stl.questplugin.npc.parser.NpcParserImpl;
import de.htwsaar.stl.questplugin.quest.definition.parser.YamlQuestParserImpl;
import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidator;
import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidatorImpl;
import de.htwsaar.stl.questplugin.quest.definition.validator.cyclic.CyclicDependencyValidatorImpl;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.name.SimpleFieldsRule;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.name.UniqueNameRule;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.objective.ObjectivesRule;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.objective.ObjectivesUniqueKeyRule;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.requirement.RequirementTypeRule;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.requirement.RequirementValidationRule;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.requirement.UniqueNpcRequirementRule;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.rewards.RewardsRule;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.definition.config.QuestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fixture for the bundled content: two four-quest campaign chapters connected
 * in sequence plus three standalone quests, allowing validation of both story
 * ownership and globally available side content.
 */
class DefaultQuestContentTest {

    private static final int EXPECTED_STANDALONE_QUESTS = 3;
    private static final String VILLAGE_EXPLORATION_QUEST_ID = "villages_beyond_ashwood";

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
                    assertThat(objective.getTarget()).isEqualTo(QuestTargetType.VILLAGE);
                    assertThat(objective.getAmount()).isEqualTo(2);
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
