package de.htwsaar.stl.questplugin.minecraft.mapper.reward;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.quest.enums.RewardType;
import de.htwsaar.stl.questplugin.quest.model.Reward;
import de.htwsaar.stl.questplugin.rewards.RewardMapper;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

@Component
public class XpRewardMapper implements RewardMapper<AbilityType> {

    private final Map<RewardType, AbilityType> rewards = new EnumMap<>(RewardType.class);

    public XpRewardMapper() {
        rewards.put(RewardType.SKILL_XP_MINING, AbilityType.MINING);
        rewards.put(RewardType.SKILL_XP_COMBAT, AbilityType.COMBAT);
        rewards.put(RewardType.SKILL_XP_FARMING, AbilityType.FARMING);
        rewards.put(RewardType.SKILL_XP_WOODCUTTING, AbilityType.WOODCUTTING);
    }

    @Override
    public AbilityType map(Reward reward) {
        AbilityType ability = rewards.get(reward.getName());

        if (ability == null) {
            throw new IllegalArgumentException("No item mapping defined for " +  reward.getName());
        }

        return ability;
    }
}