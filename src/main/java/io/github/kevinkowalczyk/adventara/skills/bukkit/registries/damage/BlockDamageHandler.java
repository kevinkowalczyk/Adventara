package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.damage;

import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Applies platform block-damage abilities without coupling their selection to quest targets. */
public interface BlockDamageHandler {

    /**
     * Checks skill and active-ability eligibility without awarding XP.
     *
     * @param player the actor whose ability state is checked
     * @param reward the resolved skill classification
     * @return whether the handler supports the current action
     */
    boolean supports(Player player, SkillExperienceReward reward);

    /**
     * Applies the supported action in its existing region context.
     *
     * @param player the actor available in the incoming event
     * @param block the live block being damaged
     * @param reward skill classification; any synthetic break uses the common publisher
     */
    void handle(Player player, Block block, SkillExperienceReward reward);

}
