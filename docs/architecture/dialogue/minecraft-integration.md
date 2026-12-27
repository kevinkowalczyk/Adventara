# Minecraft Session and Presentation

> Part of the [NPC Dialogue System documentation](index.md).

## NPC click boundary

`NpcListener` reads the NPC ID from the clicked entity's persistent data container. For a configured NPC and a main-hand interaction, it first asks `DialogueConversationUseCase` to start a conversation, passing the keys held at the click (`Player.getCurrentInput()`). The result is `STARTED`, `BLOCKED` (nothing opened) or `NO_DIALOGUE`, in which case it opens the existing NPC quest menu. For `STARTED` and `NO_DIALOGUE` it reports the talk to `QuestProgressRecorder` within the click, before the player can accept a quest in the interaction. An active session blocks another NPC interaction from starting a second conversation.

## Per-player session

`DialogueConversationService` (application layer, no Bukkit types) holds one in-memory `DialogueSession` per player UUID. The immutable session stores the selected dialogue, current node key, filtered visible node, selected answer index, session UUID, node revision, and previous input flags. No conversation position is written to player persistence.

Starting a session selects the dialogue, filters its first node, applies the movement restriction, captures the current input state, and renders the node. The movement lock reports `LOCKED`, `PLAYER_UNAVAILABLE` (start is handled without a session) or `REFUSED` (the player is told the dialogue cannot start now). Capturing held keys avoids treating a key already pressed during the NPC click as a new navigation or confirmation event.

W and S move the selected index through the visible choices with wraparound. A new jump press confirms the selected choice; sneak leaves. `DialogueSession.transition` detects rising edges (leave before confirm before movement; up and down together cancel). Choosing rejects an unknown session UUID, an outdated node revision, or an out-of-range index. A `next` choice advances to another node and increments the revision. A terminal action removes the session and releases the player before opening a menu or invoking the quest lifecycle. A node with no visible choices can be closed with jump.

## Presentation boundary

`DialoguePresenter` exposes `show(player, DialogueView)`, `close` and `cannotStart`. `ChatDialoguePresenter` renders the NPC name, text, and numbered choices in chat, marks the current choice, and repeats it in the action bar. The conversation service decides what is visible and what an answer does; the presenter decides how to display it. This permits a different renderer without changing selection or quest actions.

The presenter sends blank chat padding to move older messages out of view. Minecraft chat history cannot be cleared, and its `close` method does not remove previous dialogue messages.

## Input protection and movement

`DialogueInputListener` translates `PlayerInputEvent` into a `DialogueInput` and forwards it to the use case. Session logic reacts only to new presses. The listener cancels position changes and jump events while the player's movement is locked, while preserving requested yaw and pitch so the player can look around. It also cancels interaction, attacks, block damage, and block breaking during an active dialogue. Its `AsyncChatEvent` handler removes active dialogue players from that message's viewer set to reduce interruptions to the chat UI.

`BukkitDialogueMovementLock` (the adapter of `DialogueMovementLock`) applies temporary slowness, clears velocity, and caps hunger while the dialogue runs. It stores the previous slowness effect and food level, then restores them on release. It refuses to lock a player already inside a vehicle. The current implementation does not mount a player on an armor stand.

`DialogueQuitListener` ends sessions on quit, death, teleport, and world change. The movement lock also releases any remaining frozen players on component destruction. These cleanup paths matter because dialogue state and movement restrictions are transient and must not survive an interrupted session.

## Current constraints

Conversation sessions, the movement lock and the jump tracking use concurrent collections because players can be served by different region threads. The asynchronous chat event reads session state through `DialogueSessionQuery` while normal input and lifecycle events update it, so it only observes whether a session exists.

The presenter, movement lock and menu ports cover everything platform-specific in a conversation. The listeners and adapters still depend on Bukkit and Paper APIs, so changing the input or movement model requires work in `dialogue.bukkit`.
