/**
 * Immutable achievement conditions, typed targets and source measurement identities.
 *
 * <p>Concrete requirements represent one domain condition with a positive threshold, or the
 * completion of one specific quest or campaign. They evaluate an immutable AchievementContext
 * of already measured values and never access services or live player state. Progress keys
 * identify measurements independently of thresholds; the sealed target hierarchy belongs here.
 * Raw YAML objects, catalogue reference validation and source providers belong to infrastructure.
 */
package de.htwsaar.stl.adventara.achievement.domain.model.requirement;
