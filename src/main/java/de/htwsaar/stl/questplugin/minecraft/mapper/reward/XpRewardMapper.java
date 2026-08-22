package de.htwsaar.stl.questplugin.minecraft.mapper.reward;

import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.quest.enums.RewardType;
import de.htwsaar.stl.questplugin.quest.model.Reward;
import de.htwsaar.stl.questplugin.rewards.RewardMapper;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Component
public class XpRewardMapper implements RewardMapper<SkillType> {

    private final Map<RewardType, SkillType> rewards = new EnumMap<>(RewardType.class);

    public XpRewardMapper() {
        rewards.put(RewardType.SKILL_XP_MINING, SkillType.MINING);
        rewards.put(RewardType.SKILL_XP_COMBAT, SkillType.COMBAT);
        rewards.put(RewardType.SKILL_XP_FARMING, SkillType.FARMING);
        rewards.put(RewardType.SKILL_XP_WOODCUTTING, SkillType.WOODCUTTING);
    }

    @Override
    public Optional<SkillType> map(Reward reward) {
        SkillType ability = rewards.get(reward.getName());

        if (ability == null) {
            return Optional.empty();
        }

        return Optional.of(ability);
    }
}