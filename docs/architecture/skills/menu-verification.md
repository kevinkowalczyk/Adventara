# Skill menu verification

Unit tests cover reward-source order/fallbacks, merged milestones, immutable read results,
fixed-point XP presentation, ability values and level-road page/slot boundaries without Bukkit.
Actual inventory rendering and entity scheduling need a test server.

- Open `/skills` and the hub Skills tile. Verify Combat, Mining, Woodcutting, Farming order,
  total level, English XP numbers, percentage bars, next changes and top three sources.
- Open each detail; verify the initial road page contains the current level, especially at
  levels 15/16, 30/31 and 100. Page changes must leave ability cards and the toolbar visible.
- Hover current/threshold nodes. Verify all changes at shared thresholds, XP at the star and
  glint for reached milestones; ordinary panes and frame must have no tooltip.
- Verify current values and next thresholds, including cooldown reductions and no-next-upgrade
  copy. Farming with no configured abilities must still show its level road.
- Unlock Tree Feller/Super Breaker; Shift + Left-click to activate. Check active state, countdown,
  success/error action bar and unchanged command activation. Repeated activation must respect
  cooldown; menu feedback must remain visible above ability/wayfinder messages.
- Gain XP with detail open. Verify its one-second refresh preserves road/ability pages.
- Configure more than seven abilities temporarily and verify all are reachable via slot 51.
- Check header section tabs, skill sub-tabs, All skills (46), hub back (45), close (53), and all
  item-movement protections. Close/reopen, disconnect/rejoin and disable the plugin with detail
  open; inspect logs for stale updates or ownership errors. Repeat across Folia regions.

These checks remain open until run by the server operator.
