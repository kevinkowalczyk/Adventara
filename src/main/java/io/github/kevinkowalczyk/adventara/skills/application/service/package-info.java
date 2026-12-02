/**
 * Coordinates skill progression, queries, ability activation and passive effects.
 *
 * <p>Services implement the inbound ports, apply domain rules and access player state or platform
 * effects through outgoing ports. They publish domain events and return immutable query values or
 * explicit effect outcomes. Minecraft rendering and player scheduling belong to adapters.
 */
package io.github.kevinkowalczyk.adventara.skills.application.service;
