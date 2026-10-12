# Campaign and journal menu verification

Unit tests cover guidance data, path ordering, card models, sidebar budgeting and bearings
without a Minecraft server. Live inventory rendering, PDC persistence and Folia ownership
require manual checks on a test server.

Use a fresh player or a known persisted state. Temporary definitions are needed for long paths,
more than seven guidance alternatives, objective areas and dialogue-only offers; the bundled
campaigns are small and their combat objectives have no configured areas.

- Open hub, journal and `/campaigns`; verify section/status tabs, pagination and all item-movement
  protections (shift, drag, number keys, offhand and double-click collection).
- Start and track stories; opening/filtering/paging must not mutate gameplay. Locked cards name
  missing requirements. Locked path nodes show `???` and reveal no future quest details.
- Verify path order, independent path navigation and all guidance alternatives. Visible nodes
  open quest details. Back preserves the originating journal filters and page.
- Hub banner and journal **Next steps** open the same tracked story. Viewing an untracked story
  never borrows the tracked story's steps; start/track remains an explicit action.
- Claim once, accept journal offers, toggle pins and navigate to NPCs/areas. Navigation must not
  remotely accept NPC/dialogue offers. The NPC menu unlocks and accepts in one click.
- With Timber locked and Ashwood tracked, use an unconditional Farmer Elin dialogue
  with a visible `OPEN_QUESTS` choice. Verify the contact card appears, starts navigation
  to her configured location, and leaves the quest locked until accepted at her menu.
- Check loading, failed, no-tracked-story and no-step cards using controlled player-data states.
- Toggle sidebar through both menus and `/adventara sidebar on|off`; relog must retain it. Verify
  automatic story quests without manual pins and independent pins when story output is disabled.
- Fill the sidebar beyond 15 lines. Check objective summaries and hidden-pin hint; pins must
  return when space becomes available. Quest/campaign events and login refresh current data.
- Verify all eight bearing arrows, same-target toggle, replacement, ≤4-block horizontal arrival,
  120-second timeout, other-world label, world-change/logout termination and shutdown cleanup.
- During an active dialogue the wayfinder pauses output; active ability output also takes
  precedence. Position updates remain on the player's entity scheduler.
- Disconnect with clicks/ticks pending and reconnect; old holders/tasks must not act on the new
  session. Repeat on Folia across region boundaries and inspect logs for ownership violations.

These checks are outstanding until performed by the server operator; passing automated tests
alone does not establish live Paper/Folia verification.
