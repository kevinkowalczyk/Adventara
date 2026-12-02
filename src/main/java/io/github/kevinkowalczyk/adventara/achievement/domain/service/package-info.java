/**
 * Pure achievement rules: condition evaluation and dependency traversal.
 *
 * <p>Evaluators decide which definitions satisfy their prerequisites and requirements. They
 * request measurements lazily and delegate accepted transitions to the caller. Player state
 * coordination, persistence, event publication and source providers belong outside this package.
 */
package io.github.kevinkowalczyk.adventara.achievement.domain.service;
