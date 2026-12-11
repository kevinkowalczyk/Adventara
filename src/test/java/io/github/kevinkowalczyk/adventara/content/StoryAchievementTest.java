package io.github.kevinkowalczyk.adventara.content;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.domain.service.AchievementEvaluator;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.mapper.AchievementConfigMapper;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.registry.AchievementRegistry;
import io.github.kevinkowalczyk.adventara.testsupport.FakeAchievementSources;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class StoryAchievementTest {
    private final BundledContent content = new BundledContent();
    private final Map<String, Achievement> definitions = new AchievementConfigMapper().map(
            BundledContent.read("achievements.yml", input -> new YamlAchievementParserImpl().parse(input)));

    @Nested
    class Groups {

        @Test
        void coversExactlyTheStoryCampaignsAndOptionalJobs() {
            // Arrange
            Set<CampaignId> campaignIds = content.campaigns.stream().map(campaign -> campaign.getId())
                    .collect(Collectors.toSet());
            Set<QuestId> sideIds = new HashSet<>(content.quests.keySet());
            content.campaigns.forEach(campaign -> sideIds.removeAll(campaign.getQuests()));

            // Assert
            assertThat(groups().values()).anySatisfy(group -> assertThat(targets(group))
                    .containsExactlyInAnyOrderElementsOf(campaignIds.stream()
                            .map(id -> new AchievementTarget.CampaignId(id.value())).toList()));
            assertThat(groups().values()).anySatisfy(group -> assertThat(targets(group))
                    .containsExactlyInAnyOrderElementsOf(sideIds.stream()
                            .map(id -> new AchievementTarget.QuestId(id.value())).toList()));
        }
    }

    @Nested
    class ForeignCompletions {

        @Test
        void neverReplaceOneMissingOwnStoryGoal() {
            var registry = new AchievementRegistry(definitions);
            var evaluator = new AchievementEvaluator(registry);
            for (var entry : groups().entrySet()) {
                Achievement group = entry.getValue();
                for (String missing : group.prerequisites()) {
                    // Arrange
                    var sources = new FakeAchievementSources();
                    // A large total simulates unrelated completions; specific sources still govern membership.
                    sources.set(group.requirement().progressKey(), 100);
                    group.prerequisites().stream().filter(id -> !id.equals(missing))
                            .forEach(id -> sources.set(definitions.get(id).requirement().progressKey(), 1));
                    var providers = sources.providers();
                    var unlocked = new HashSet<String>();
                    var player = UUID.randomUUID();
                    ToIntFunction<AchievementProgressKey>
                            progress = key -> providers.stream().filter(provider -> provider.getSupportedType() == key.type())
                                    .findFirst().orElseThrow().getProgress(player, key);

                    // Act
                    evaluator.evaluate(definitions.keySet(), unlocked, progress, unlocked::add);

                    // Assert
                    assertThat(unlocked).as("group %s with missing %s", entry.getKey(), missing)
                            .doesNotContain(entry.getKey());

                    // Arrange
                    sources.set(definitions.get(missing).requirement().progressKey(), 1);

                    // Act
                    evaluator.evaluate(definitions.keySet(), unlocked, progress, unlocked::add);

                    // Assert
                    assertThat(unlocked).contains(entry.getKey());
                }
            }
        }
    }

    private Set<AchievementTarget> targets(Achievement group) {
        return group.prerequisites().stream().map(definitions::get)
                .map(definition -> definition.requirement().progressKey().target()).collect(Collectors.toSet());
    }

    private Map<String, Achievement> groups() {
        return definitions.entrySet().stream().filter(entry ->
                entry.getValue().requirement().progressKey().target() == AchievementTarget.All.INSTANCE
                        && !entry.getValue().prerequisites().isEmpty()
                        && targets(entry.getValue()).stream().allMatch(target ->
                                target instanceof AchievementTarget.QuestId || target instanceof AchievementTarget.CampaignId))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }
}
