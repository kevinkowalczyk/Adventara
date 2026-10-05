/**
 * Achievement condition evaluation and dependency traversal.
 *
 * <p>Evaluators decide which definitions satisfy their prerequisites and requirements. They
 * request measurements lazily and delegate accepted transitions to the caller. Player cache
 * coordination, persistence, event publication and source-provider implementations belong outside
 * this package.
 */
package de.htwsaar.stl.adventara.achievement.infrastructure.evaluation;
