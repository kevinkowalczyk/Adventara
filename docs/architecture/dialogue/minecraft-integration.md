# Minecraft Session and Presentation

> Part of the [NPC Dialogue System documentation](index.md).

## NPC click boundary

`NpcListener` reads the NPC ID from the clicked entity's persistent data container. For a configured NPC and a main-hand interaction, it first asks `DialogueSessionService` to start a conversation. If no dialogue is available, it opens the existing NPC quest menu. An active session blocks another NPC interaction from starting a second conversation.

## Per-player session

`DialogueSessionService` holds one in-memory `Session` per player UUID. A session stores the selected dialogue, current node key, filtered visible node, selected answer index, session UUID, node revision, and previous input flags. No conversation position is written to player persistence.

Starting a session selects the dialogue, filters its first node, applies the movement restriction, captures the current input state, and renders the node. Capturing held keys avoids treating a key already pressed during the NPC click as a new navigation or confirmation event.

W and S move the selected index through the visible choices with wraparound. A new jump press confirms the selected choice; sneak leaves. `choose` rejects an unknown session UUID, an outdated node revision, or an out-of-range index. A `next` choice advances to another node and increments the revision. A terminal action removes the session and releases the player before opening a menu or invoking the quest lifecycle. A node with no visible choices can be closed with jump.

## Presentation boundary

`PlayerDialogue` exposes `showNode` and `close`. `BukkitPlayerDialogueImpl` renders the NPC name, text, and numbered choices in chat, marks the current choice, and repeats it in the action bar. The session service decides what is visible and what an answer does; the renderer decides how to display it. This permits a different renderer without changing selection or quest actions.

The renderer sends blank chat padding to move older messages out of view. Minecraft chat history cannot be cleared through this renderer, and its current `close` method does not remove previous dialogue messages.

## Input protection and movement

`DialogueInputListener` translates `PlayerInputEvent` into forward, backward, jump, and sneak flags. Session logic reacts only to new presses. The listener cancels position changes and jump events while a player is frozen, while preserving requested yaw and pitch so the player can look around. It also cancels interaction, attacks, block damage, and block breaking during an active dialogue. Its `AsyncChatEvent` handler removes active dialogue players from that message's viewer set to reduce interruptions to the chat UI.

`DialogueFreezeManager` applies temporary slowness, clears velocity, and caps hunger while the dialogue runs. It stores the previous slowness effect and food level, then restores them on release. It refuses to freeze a player already inside a vehicle. The current implementation does not mount a player on an armor stand.

`DialogueQuitListener` ends sessions on quit, death, teleport, and world change. The freeze manager also releases any remaining frozen players on component destruction. These cleanup paths matter because dialogue state and movement restrictions are transient and must not survive an interrupted session.

## Current constraints

Session and freeze state are ordinary in-memory maps. The asynchronous chat event reads session state while normal input and lifecycle events update it; this access is not synchronized today. Future changes to chat suppression should use a thread-safe snapshot or schedule the relevant state read onto the server thread.

The `PlayerDialogue` abstraction covers presentation only. `DialogueSessionService`, listeners, and the freeze manager still depend on Bukkit and Paper APIs, so changing the input or movement model requires work in this layer.
