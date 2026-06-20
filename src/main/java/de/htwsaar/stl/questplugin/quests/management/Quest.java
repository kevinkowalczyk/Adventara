package de.htwsaar.stl.questplugin.quests.management;

import lombok.Getter;
import lombok.Setter;
import de.htwsaar.stl.questplugin.quests.management.enums.QuestType;

import java.util.List;
import java.util.Map;

@Getter @Setter
public class Quest {

    private String name;
    private String description;
    private QuestType questType;

    private List<Objective> objectives = List.of();
    private List<Reward> rewards = List.of();
    private List<String> requiredQuests = List.of();
    private Map<String, Integer> requiredAbilities = Map.of();

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(256);

        sb.append("  name: \"").append(name).append("\"\n");
        sb.append("  description: \"").append(description).append("\"\n");
        sb.append("  Type: \"").append(questType).append("\"\n");

        sb.append("  objectives:\n");
        for (Objective objective : objectives) {
            sb.append("      title: ").append(objective.getTitle()).append("\n");
            sb.append("      target: ").append(objective.getTarget()).append("\n");
            sb.append("      amount: ").append(objective.getAmount()).append("\n");
        }


        sb.append("  rewards:\n");
        for (Reward reward : rewards) {
            sb.append("      name: ").append(reward.getName()).append("\n");
            sb.append("      amount: ").append(reward.getAmount()).append("\n");
        }


        sb.append("  requiredQuests:\n");
        for (String requiredQuest : requiredQuests) {
            sb.append("      name: ").append(requiredQuest).append("\n");
        }


        sb.append("  requiredAbilities:\n");
        for (String requiredAbility : requiredAbilities.keySet()) {
            sb.append("      name: ").append(requiredAbility).append("\n");
            sb.append("      level: ").append(requiredAbilities.get(requiredAbility)).append("\n");
        }


        return sb.toString();
    }
}
