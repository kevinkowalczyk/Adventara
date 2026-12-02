/**
 * Immutable achievement conditions, typed targets and source measurement identities.
 *
 * <p>Concrete requirements are grouped as nested records by their measurement source: quests,
 * campaigns, skills, structures, blocks and entities. Each represents one condition with a
 * positive threshold, or the completion of one specific quest or campaign. They evaluate an
 * immutable AchievementContext of measured values and never access services or live player state. Progress keys
 * identify measurements independently of thresholds; the sealed target hierarchy belongs here.
 * Raw YAML objects, catalogue reference validation and source providers belong to infrastructure.
 */
package io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement;
