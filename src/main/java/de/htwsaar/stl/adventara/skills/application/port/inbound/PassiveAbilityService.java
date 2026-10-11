package de.htwsaar.stl.adventara.skills.application.port.inbound;

import de.htwsaar.stl.adventara.skills.application.passive.PassiveEffectResult;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

/** Selects passive desired state independently of Bukkit and delegates actual effect application. */
public interface PassiveAbilityService {

    /**
     * Selects the value at the highest reached threshold for each configured ability.
     * Definitions are a startup snapshot; non-platform gameplay abilities may be selected,
     * then explicitly skipped as unsupported by the effect adapter.
     *
     * @param skill non-null skill whose abilities are selected
     * @param level current level; below-baseline levels yield no selected values
     * @return immutable map in ability enum order, omitting absent or unmatched definitions
     */
    Map<AbilityType, AbilityValue> selectEffects(SkillType skill, int level);

    /**
     * Submits one absolute assignment for each selected ability without retry or incremental
     * stacking. May be invoked from any thread: the effect port owns player-context dispatch.
     * Missing selections leave current platform state unchanged. Adapter errors are represented
     * per ability, so one failure does not prevent submission of other selected effects.
     *
     * @param playerId non-null recipient UUID
     * @param skill non-null skill whose current definitions should be applied
     * @param level current level used for threshold selection
     * @return immutable enum-ordered map of per-ability stages reporting actual outcomes;
     *         empty when nothing applies, with no guarantee about callback execution context
     */
    Map<AbilityType, CompletionStage<PassiveEffectResult>> applyEffects(
            UUID playerId,
            SkillType skill,
            int level
    );
}
