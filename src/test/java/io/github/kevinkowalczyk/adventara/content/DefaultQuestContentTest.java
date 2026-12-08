package io.github.kevinkowalczyk.adventara.content;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.validator.AchievementConfigValidator;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.repository.YamlCampaignRepositoryImpl;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.DialogueValidatorImpl;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueConditionsRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueEncountersRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueIdentityRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueNodesRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidatorImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterFieldsRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterSpawnRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterWavesRule;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementType;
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
import io.github.kevinkowalczyk.adventara.testsupport.FakeAchievementSources;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.TestQuestSourceCatalog;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/** Structural invariants of the shipped catalogue, independent of story IDs and wording. */
class DefaultQuestContentTest {
    private final BundledContent content = new BundledContent();

    @Test
    void allDefinitions_ShouldPassProductionValidation() {
        var quests = new QuestValidatorImpl(List.of(new SimpleFieldsRule(), new UniqueNameRule(),
                new ObjectivesRule(), new ObjectiveAreaRule(),
                new ObjectiveSourceRule(TestQuestSourceCatalog.vanilla()),
                new ObjectivesUniqueTargetRule(), new ObjectivesUniqueKeyRule(),
                new RequirementTypeRule(), new RequirementValidationRule(),
                new UniqueNpcRequirementRule(), new RewardsRule()));
        assertThat(quests.validateAll(content.questConfigs, content.npcs, content.rewardItemIds)).isEmpty();
        assertThat(new CyclicDependencyValidatorImpl().validateNoCyclicDependencies(content.questConfigs)).isTrue();
        var encounters = new EncounterValidatorImpl(List.of(new EncounterFieldsRule(),
                new EncounterSpawnRule(), new EncounterWavesRule(TestQuestSourceCatalog.vanilla())));
        assertThat(encounters.validateAll(content.encounters)).isEmpty();
        var dialogues = new DialogueValidatorImpl(List.of(new DialogueIdentityRule(), new DialogueNodesRule(),
                new DialogueConditionsRule(), new DialogueEncountersRule()));
        assertThat(dialogues.validateAll(content.dialogueConfigs,
                content.quests.keySet().stream().map(QuestId::value).collect(Collectors.toSet()),
                content.encounters.stream().map(EncounterConfig::getId).collect(Collectors.toSet()))).isEmpty();
        var catalogue = InMemoryQuestDefinitions.catalogOf(content.quests.values());
        var campaigns = new YamlCampaignRepositoryImpl(files -> content.campaigns, catalogue, List.of());
        new AchievementConfigValidator(catalogue, campaigns, new FakeAchievementSources().providers(),
                TestQuestSourceCatalog.vanilla()).validate(BundledContent.read("achievements.yml",
                input -> new YamlAchievementParserImpl().parse(input)));
    }

    @Test
    void linkedReferences_ShouldExistAndFinalQuestsShouldBelongToTheirCampaign() {
        Set<CampaignId> campaignIds = content.campaigns.stream().map(Campaign::getId).collect(Collectors.toSet());
        Set<String> owned = new HashSet<>();
        assertThat(campaignIds).hasSize(content.campaigns.size());
        for (Campaign campaign : content.campaigns) {
            assertThat(campaign.getName()).isNotBlank();
            assertThat(campaign.getDescription()).isNotBlank();
            assertThat(campaign.getQuests()).isNotEmpty().isSubsetOf(content.quests.keySet())
                    .contains(campaign.getCompletion().getFinalQuest());
            campaign.getQuests().forEach(id -> assertThat(owned.add(id.value())).as("single campaign owner of %s", id).isTrue());
            campaign.getRequirements().forEach(req -> assertThat(campaignIds).contains(req.getCampaign()));
            assertThat(campaign.getNextCampaigns()).isSubsetOf(campaignIds);
        }
        assertThat(content.npcs).allSatisfy(npc -> assertThat(npc.dialogueIds().stream().map(DialogueId::of).toList())
                .isSubsetOf(content.dialogues.keySet()));
        Set<String> npcIds = content.npcs.stream().map(npc -> npc.id().value()).collect(Collectors.toSet());
        content.questConfigs.forEach(quest -> {
            quest.getRequirements().stream().filter(req -> req.getType() == RequirementType.TALK_TO_NPC)
                    .forEach(req -> assertThat(npcIds).contains(req.getNpc()));
            quest.getObjectives().stream().filter(obj -> obj.getType() == ObjectiveType.DELIVERY)
                    .forEach(obj -> assertThat(npcIds).contains(obj.getNpc()));
        });
    }

    @Test
    void allDialogues_ShouldBelongToAnNpc() {
        assertThat(content.npcs.stream().flatMap(npc -> npc.dialogueIds().stream()).map(DialogueId::of).toList())
                .doesNotHaveDuplicates()
                .containsExactlyInAnyOrderElementsOf(content.dialogues.keySet());
    }

    @Test
    void freshPlayer_ShouldReachEveryQuestThroughProductionRules() {
        var simulation = new StoryReachability(content);
        assertThat(simulation.completeReachable()).containsExactlyInAnyOrderElementsOf(content.quests.keySet());
        assertThat(simulation.completedCampaigns()).hasSize(content.campaigns.size());
    }

    @Test
    void campaignPaths_ShouldRespectPrerequisiteOrderAndBeCycleFree() {
        Map<CampaignId, Set<CampaignId>> edges = new java.util.HashMap<>();
        content.campaigns.forEach(campaign -> edges.put(campaign.getId(), new HashSet<>(campaign.getNextCampaigns())));
        for (Campaign campaign : content.campaigns) {
            campaign.getRequirements().forEach(req -> edges.get(req.getCampaign()).add(campaign.getId()));
            assertThat(campaign.getQuests().getLast()).isEqualTo(campaign.getCompletion().getFinalQuest());
            for (QuestId id : campaign.getQuests()) {
                content.quests.get(id).requirements().forEach(req -> {
                    if (req instanceof io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement previous
                            && campaign.getQuests().contains(previous.quest())) {
                        assertThat(campaign.getQuests().indexOf(previous.quest())).isLessThan(campaign.getQuests().indexOf(id));
                    }
                });
            }
        }
        Set<CampaignId> visited = new HashSet<>();
        edges.keySet().forEach(id -> visit(id, edges, new HashSet<>(), visited));
    }

    private static void visit(CampaignId id, Map<CampaignId, Set<CampaignId>> edges, Set<CampaignId> path, Set<CampaignId> visited) {
        if (visited.contains(id)) { return; }
        assertThat(path.add(id)).as("campaign dependency cycle at %s", id).isTrue();
        edges.get(id).forEach(next -> visit(next, edges, path, visited));
        path.remove(id);
        visited.add(id);
    }

    @Test
    void encounterWaves_ShouldMatchACompleteCombatQuestAndSpawnInsideItsAreas() {
        for (EncounterConfig encounter : content.encounters) {
            Map<String, Integer> enemies = new java.util.HashMap<>();
            encounter.getWaves().forEach(wave -> wave.getEnemies().forEach(enemy ->
                    enemies.merge(enemy.getTarget(), enemy.getAmount(), Integer::sum)));
            assertThat(content.questConfigs).filteredOn(quest -> !quest.getObjectives().isEmpty()
                    && quest.getObjectives().stream().allMatch(objective -> objective.getType() == ObjectiveType.ENTITY_KILL)
                    && quest.getObjectives().stream().collect(Collectors.toMap(objective -> objective.getTarget(),
                            objective -> objective.getAmount(), Integer::sum)).equals(enemies))
                    .singleElement().satisfies(quest -> quest.getObjectives().forEach(objective -> {
                        var area = objective.getArea();
                        assertThat(area).as("area of %s in %s", objective.getKey(), quest.getId()).isNotNull();
                        assertThat(area.getDisplayName()).isNotBlank();
                        assertThat(area.getWorld()).isEqualTo(encounter.getSpawn().getWorld());
                        double distance = Math.hypot(area.getCenter().getX() - encounter.getSpawn().getCenter().getX(),
                                area.getCenter().getZ() - encounter.getSpawn().getCenter().getZ());
                        assertThat(distance + encounter.getSpawn().getRadius()).isLessThanOrEqualTo(area.getRadius());
                    }));
        }
    }
}
