package io.github.kevinkowalczyk.adventara.skills.domain.progression.experience;

/**
 * Defines the experience progression curve used by the skill system.
 *
 * <p>An experience curve determines how much experience is required
 * to advance from the given skill level to the next level.</p>
 */
public interface ExperienceCurve {

    /**
     * Returns the amount of experience required to advance from the given level.
     *
     * @param level the current skill level
     * @return the experience required to reach the next level, in stored units
     */
    long xpRequiredForLevel(int level);

}
