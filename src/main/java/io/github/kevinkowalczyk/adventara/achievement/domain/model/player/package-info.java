/**
 * Achievement state and recorded unlocks owned by an individual player.
 *
 * <p>This package contains player unlock identities and timestamps, coordinated mutable session
 * state, and immutable snapshots of persistent unlocks and action counters. Mutable state must
 * be accessed through the achievement cache's player coordination boundary. Loading, saving
 * and database queries belong to infrastructure rather than these models.
 */
package io.github.kevinkowalczyk.adventara.achievement.domain.model.player;
