/**
 * Implements the outgoing passive-effect port using Bukkit player attributes.
 *
 * <p>The adapter dispatches each requested effect to the player's entity scheduler, checks player
 * availability and region ownership, and reports the actual application outcome asynchronously.
 */
package de.htwsaar.stl.adventara.skills.bukkit.adapter.passive;
