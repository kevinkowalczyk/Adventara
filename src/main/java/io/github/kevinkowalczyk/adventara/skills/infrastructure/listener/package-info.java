/**
 * Binds domain events to skill use cases and the lifetime of transient ability state.
 *
 * <p>Listeners request passive effects after level-ups and schedule ability-state cleanup after
 * players leave. A new join cancels pending cleanup. Business rules and state access belong to the
 * application services; these listeners handle subscriptions, scheduling and outcome reporting.
 */
package io.github.kevinkowalczyk.adventara.skills.infrastructure.listener;
