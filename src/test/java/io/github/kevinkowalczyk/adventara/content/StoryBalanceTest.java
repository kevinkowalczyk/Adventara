package io.github.kevinkowalczyk.adventara.content;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.skills.domain.experience.Experience;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.reward.VanillaBlockSkillRewards;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.definition.ExperienceCurveConfigLoader;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class StoryBalanceTest {
    private final BundledContent content = new BundledContent();

    @Nested
    class Budget {

        @Test
        void fitsThePlannedTwoToThreeHourBudget() {
            // Arrange
            Set<QuestId> mainQuests = content.campaigns.stream().flatMap(campaign -> campaign.getQuests().stream())
                    .collect(Collectors.toSet());
            var estimate = new StoryTimeEstimate(content);

            // Assert
            assertThat(estimate.minutes(mainQuests)).as("main-story D3 planning minutes").isBetween(120, 200);
            assertThat(estimate.minutes(content.quests.keySet())).as("story plus optional jobs D3 planning minutes")
                    .isBetween(120, 200);
        }
    }

    @Nested
    class MandatoryMining {

        @Test
        void reachesTheSkillGateWithoutOptionalJobsOrExtraGrinding() {
            // Arrange
            var rewards = new VanillaBlockSkillRewards().entries();
            // Minimal-XP real members of the two ore tags; no Bukkit registry is needed.
            Map<BlockTagKey, Set<BlockKey>> ores = Map.of(
                    BlockTagKey.minecraft("coal_ores"), Set.of(BlockKey.minecraft("coal_ore"), BlockKey.minecraft("deepslate_coal_ore")),
                    BlockTagKey.minecraft("iron_ores"), Set.of(BlockKey.minecraft("iron_ore"), BlockKey.minecraft("deepslate_iron_ore")));
            var curve = BundledContent.read("xpcurve.yml", input -> new ExperienceCurveConfigLoader().load(input));
            for (var gate : content.quests.values()) {
                for (var requirement : gate.requirements()) {
                    if (!(requirement instanceof SkillLevelRequirement level)) { continue; }
                    assertThat(level.skill()).isEqualTo(SkillType.MINING);

                    // Arrange
                    Set<QuestId> before = new HashSet<>();
                    content.campaigns.stream().filter(campaign -> campaign.getQuests().contains(gate.id()))
                            .forEach(campaign -> addParentCampaignQuests(campaign, before));
                    addPreviousQuests(gate.id(), before);
                    long xp = 0;
                    for (QuestId id : before) {
                        var quest = content.quests.get(id);
                        xp += quest.rewards().stream().filter(reward -> reward.name().equals("SKILL_XP_MINING"))
                                .mapToLong(reward -> reward.amount()).sum();
                        for (var objective : quest.objectives()) {
                            if (objective instanceof BlockObjective block) {
                                var reward = rewards.get(block.target());
                                if (reward != null && reward.skillType() == SkillType.MINING) { xp += (long) reward.xp() * block.amount(); }
                            } else if (objective instanceof BlockTagObjective tag && ores.containsKey(tag.tag())) {
                                int minimum = ores.get(tag.tag()).stream().map(rewards::get).mapToInt(reward -> reward.xp()).min().orElseThrow();
                                xp += (long) minimum * tag.amount();
                            }
                        }
                    }
                    var skill = new Skill(SkillType.MINING);

                    // Act
                    skill.addExperience(Experience.fromWholeXp(xp), curve);

                    // Assert
                    assertThat(skill.getAbilityLevel()).as("mandatory XP %s before %s", xp, gate.id())
                            .isGreaterThanOrEqualTo(level.level());
                }
            }
        }
    }

    private void addParentCampaignQuests(Campaign campaign, Set<QuestId> ids) {
        campaign.getRequirements().forEach(requirement -> {
            Campaign parent = content.campaigns.stream().filter(value -> value.getId().equals(requirement.getCampaign()))
                    .findFirst().orElseThrow();
            ids.addAll(parent.getQuests());
            addParentCampaignQuests(parent, ids);
        });
    }

    private void addPreviousQuests(QuestId id, Set<QuestId> ids) {
        content.quests.get(id).requirements().forEach(requirement -> {
            if (requirement instanceof CompletedQuestRequirement previous && ids.add(previous.quest())) {
                addPreviousQuests(previous.quest(), ids);
            }
        });
    }
}
