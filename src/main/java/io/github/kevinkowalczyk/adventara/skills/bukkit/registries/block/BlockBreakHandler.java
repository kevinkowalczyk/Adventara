package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block;

import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Applies platform block abilities using skill-only classification data. */
public interface BlockBreakHandler {

    /**
     * Checks whether this handler supports the reward's skill, without assigning XP.
     *
     * @param reward the resolved skill and base XP for the original block
     * @return whether the handler applies to this skill
     */
    boolean supports(SkillExperienceReward reward);

    /**
     * Applies a supported ability in the existing owning region context.
     *
     * @param player the actor available in the incoming event
     * @param block the original live block to affect
     * @param reward skill classification; XP assignment belongs to gameplay coordination
     */
    void handle(Player player, Block block, SkillExperienceReward reward);

}
