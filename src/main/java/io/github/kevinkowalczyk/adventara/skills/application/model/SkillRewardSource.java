package io.github.kevinkowalczyk.adventara.skills.application.model;

/** One unscaled vanilla experience source, including named tag fallbacks. */
/**
 * @param experienceUnits fixed-point experience the source grants at the player's level,
 *                        see {@link io.github.kevinkowalczyk.adventara.skills.domain.experience.Experience}
 */
public record SkillRewardSource(String displayName, long experienceUnits) { }
