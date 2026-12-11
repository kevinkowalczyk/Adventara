/**
 * Outgoing contracts for skill state, ability cooldowns, active effects and passive-effect
 * application.
 *
 * <p>Application services use these ports to read or mutate player state and request platform
 * effects. Infrastructure and Bukkit adapters provide the implementations. Reward queries and
 * other caller-facing use cases belong to the inbound ports.
 */
package io.github.kevinkowalczyk.adventara.skills.application.port.outbound;
