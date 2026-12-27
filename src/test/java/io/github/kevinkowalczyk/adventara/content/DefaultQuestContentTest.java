package io.github.kevinkowalczyk.adventara.content;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.StartType;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.mapper.EncounterMapper;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement.RequiresRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement.StartRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name.CategoryRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.AreaReferenceRule;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.validator.NpcValidator;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser.NpcParserImpl;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.validator.AchievementConfigValidator;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.mapper.CampaignMapper;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.validator.CampaignValidator;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.repository.YamlCampaignRepositoryImpl;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.DialogueValidator;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueConditionsRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueEncountersRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueIdentityRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueNodesRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidator;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterFieldsRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterSpawnRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterWavesRule;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidator;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name.SimpleFieldsRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name.UniqueNameRule;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.DeliveryNpcRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.EncounterObjectiveRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveSourceRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.rewards.RewardsRule;
import io.github.kevinkowalczyk.adventara.testsupport.FakeAchievementSources;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.TestGameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.testsupport.TestRewardItemTypeCatalog;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/** Structural invariants of the shipped catalogue, independent of story IDs and wording. */
class DefaultQuestContentTest {
    private final BundledContent content = new BundledContent();

    @Nested
    class Definitions {

        @Test
        void passesProductionValidation() {
            // Arrange
            var quests = new QuestValidator(List.of(new SimpleFieldsRule(), new UniqueNameRule(),
                    new ObjectivesRule(), new AreaReferenceRule(),
                    new ObjectiveSourceRule(TestGameplaySourceCatalog.vanilla(),
                            TestRewardItemTypeCatalog.vanilla()),
                    new ObjectivesUniqueTargetRule(), new DeliveryNpcRule(),
                    new EncounterObjectiveRule(() -> content.encounters.stream()
                            .map(encounter -> EncounterId.of(encounter.getId()))
                            .collect(Collectors.toUnmodifiableSet())),
                    new CategoryRule(), new StartRule(), new RequiresRule(),
                    new RewardsRule()));
            var encounters = new EncounterValidator(List.of(new EncounterFieldsRule(),
                    new EncounterSpawnRule(), new EncounterWavesRule(TestGameplaySourceCatalog.vanilla())));
            var dialogues = new DialogueValidator(List.of(new DialogueIdentityRule(), new DialogueNodesRule(),
                    new DialogueConditionsRule(), new DialogueEncountersRule()));
            var catalogue = InMemoryQuestDefinitions.catalogOf(content.quests.values());
            var campaigns = new YamlCampaignRepositoryImpl(files -> content.campaignConfigs,
                    new CampaignValidator(), new CampaignMapper(), catalogue, List.of());
            var achievements = new AchievementConfigValidator(catalogue, campaigns, new FakeAchievementSources().providers(),
                    TestGameplaySourceCatalog.vanilla());

            // Act
            var questErrors = quests.validateAll(content.questConfigs, content.npcs, content.rewardItemIds,
                    content.areas.ids()).lines();
            var encounterErrors = encounters.validateAll(content.encounters, content.areas.ids()).lines();
            var dialogueErrors = dialogues.validateAll(content.dialogueConfigs,
                    content.quests.keySet().stream().map(QuestId::value).collect(Collectors.toSet()),
                    content.encounters.stream().map(EncounterConfig::getId).collect(Collectors.toSet())).lines();
            var achievementProblems = new ConfigProblems();
            achievements.validate(BundledContent.read("achievements.yml",
                    input -> new YamlAchievementParserImpl().parse(input)), achievementProblems);

            var npcProblems = new ConfigProblems();
            new NpcValidator().validate(BundledContent.read("npcs.yml",
                    input -> new NpcParserImpl().parse(input)), npcProblems);

            // Assert
            assertThat(questErrors).isEmpty();
            assertThat(encounterErrors).isEmpty();
            assertThat(dialogueErrors).isEmpty();
            assertThat(npcProblems.lines()).isEmpty();
            assertThat(achievementProblems.lines()).isEmpty();
        }
    }

    @Nested
    class References {

        @Test
        void linkedReferencesExistAndFinalQuestsBelongToTheirCampaign() {
            // Arrange
            Set<CampaignId> campaignIds = content.campaigns.stream().map(Campaign::id).collect(Collectors.toSet());
            Set<String> owned = new HashSet<>();

            // Assert
            assertThat(campaignIds).hasSize(content.campaigns.size());
            for (Campaign campaign : content.campaigns) {
                assertThat(campaign.name()).isNotBlank();
                assertThat(campaign.description()).isNotBlank();
                assertThat(campaign.quests()).isNotEmpty().isSubsetOf(content.quests.keySet())
                        .contains(campaign.completion().finalQuest());
                campaign.quests().forEach(id -> assertThat(owned.add(id.value())).as("single campaign owner of %s", id).isTrue());
                campaign.requirements().forEach(req -> assertThat(campaignIds).contains(req.campaign()));
                assertThat(campaign.nextCampaigns()).isSubsetOf(campaignIds);
            }
            assertThat(content.npcs).allSatisfy(npc -> assertThat(npc.dialogueIds().stream().map(DialogueId::of).toList())
                    .isSubsetOf(content.dialogues.keySet()));
            Set<String> npcIds = content.npcs.stream().map(npc -> npc.id().value()).collect(Collectors.toSet());
            content.questConfigs.forEach(quest -> {
                if (quest.getStart() != null && quest.getStart().getType() == StartType.NPC) {
                    assertThat(npcIds).contains(quest.getStart().getNpc());
                }
                quest.getObjectives().values().stream().filter(obj -> obj.getType() == ObjectiveType.DELIVERY)
                        .forEach(obj -> assertThat(npcIds).contains(obj.getNpc()));
            });
        }

        @Test
        void allDialoguesBelongToAnNpc() {
            // Act
            var dialogueIdsOfNpcs = content.npcs.stream().flatMap(npc -> npc.dialogueIds().stream()).map(DialogueId::of).toList();

            // Assert
            assertThat(dialogueIdsOfNpcs)
                    .doesNotHaveDuplicates()
                    .containsExactlyInAnyOrderElementsOf(content.dialogues.keySet());
        }
    }

    @Nested
    class Reachability {

        @Test
        void freshPlayerReachesEveryQuestThroughProductionRules() {
            // Arrange
            var simulation = new StoryReachability(content);

            // Act
            var completeReachable = simulation.completeReachable();
            var completedCampaigns = simulation.completedCampaigns();

            // Assert
            assertThat(completeReachable).containsExactlyInAnyOrderElementsOf(content.quests.keySet());
            assertThat(completedCampaigns).hasSize(content.campaigns.size());
        }
    }

    @Nested
    class CampaignPaths {

        @Test
        void respectsPrerequisiteOrderAndStaysCycleFree() {
            // Arrange
            Map<CampaignId, Set<CampaignId>> edges = new java.util.HashMap<>();
            content.campaigns.forEach(campaign -> edges.put(campaign.id(), new HashSet<>(campaign.nextCampaigns())));
            content.campaigns.forEach(campaign -> campaign.requirements()
                    .forEach(req -> edges.get(req.campaign()).add(campaign.id())));

            // Assert
            for (Campaign campaign : content.campaigns) {
                assertThat(campaign.quests().getLast()).isEqualTo(campaign.completion().finalQuest());
                for (QuestId id : campaign.quests()) {
                    content.quests.get(id).requirements().forEach(req -> {
                        if (req instanceof io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement previous
                                && campaign.quests().contains(previous.quest())) {
                            assertThat(campaign.quests().indexOf(previous.quest())).isLessThan(campaign.quests().indexOf(id));
                        }
                    });
                }
            }

            // Act
            Set<CampaignId> visited = new HashSet<>();
            edges.keySet().forEach(id -> visit(id, edges, new HashSet<>(), visited));
        }
    }

    @Nested
    class EncounterWaves {

        @Test
        void matchesACompleteCombatQuestAndSpawnsInsideItsAreas() {
            for (EncounterConfig encounter : content.encounters) {
                // Arrange
                Map<String, Integer> enemies = new java.util.HashMap<>();
                encounter.getWaves().forEach(wave -> wave.getEnemies().forEach(enemy ->
                        enemies.merge(enemy.getTarget(), enemy.getAmount(), Integer::sum)));

                // Assert
                var spawn = new EncounterMapper(content.areas).apply(encounter).spawn();
                assertThat(content.questConfigs).filteredOn(quest -> !quest.getObjectives().isEmpty()
                        && quest.getObjectives().values().stream()
                                .allMatch(objective -> objective.getType() == ObjectiveType.ENTITY_KILL)
                        && quest.getObjectives().values().stream().collect(Collectors.toMap(
                                objective -> objective.getTarget(), objective -> objective.getAmount(), Integer::sum))
                                .equals(enemies))
                        .singleElement().satisfies(quest -> quest.getObjectives().forEach((key, objective) -> {
                            assertThat(objective.getArea()).as("area of %s in %s", key, quest.getId()).isNotNull();
                            var area = content.areas.get(objective.getArea());
                            assertThat(area.name()).hasValueSatisfying(name -> assertThat(name).isNotBlank());
                            assertThat(area.world()).isEqualTo(spawn.world());
                            double distance = Math.hypot(area.centerX() - spawn.center().x(),
                                    area.centerZ() - spawn.center().z());
                            assertThat(distance + spawn.radius()).isLessThanOrEqualTo(area.radius());
                        }));
            }
        }
    }

    private static void visit(CampaignId id, Map<CampaignId, Set<CampaignId>> edges, Set<CampaignId> path, Set<CampaignId> visited) {
        if (visited.contains(id)) { return; }
        assertThat(path.add(id)).as("campaign dependency cycle at %s", id).isTrue();
        edges.get(id).forEach(next -> visit(next, edges, path, visited));
        path.remove(id);
        visited.add(id);
    }
}
