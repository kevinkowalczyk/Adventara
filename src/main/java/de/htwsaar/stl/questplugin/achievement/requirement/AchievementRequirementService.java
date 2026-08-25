package de.htwsaar.stl.questplugin.achievement.requirement;

import de.htwsaar.stl.questplugin.achievement.model.AchievementRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
//entscheidet welcher Checker zuständig ist und überprüft dann requirement
public class AchievementRequirementService {

    private final List<AchievementRequirementChecker> checkers;

    public boolean checkRequirement( UUID player, AchievementRequirement requirement) {

        for(AchievementRequirementChecker checker : checkers) {

            if(checker.getSupportedType() == requirement.getType()) {
                return checker.isRequirementMet(player, requirement);
            }
        }
        return false;
    }
}
