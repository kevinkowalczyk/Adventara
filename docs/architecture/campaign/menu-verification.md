# Campaign and Journal Menu Verification

The automated tests verify guidance selection, presentation data and journal scope
without a Minecraft server. Inventory layout and Folia ownership still require a
manual server check. This checklist covers issues #93 and #94; it does not add or
change the example story.

## Current bundled definitions

Use a fresh test player, or account for already saved quest and campaign states.
The current Ashwood examples require unlocking the timber quest in Farmer Elin's
NPC menu, followed by explicit acceptance. Her encounter dialogue only becomes
available after completing that quest, so it cannot hide the initial menu offer.
The second campaign requires completion of Ashwood and starts with a normal
NPC-menu unlock at Miner Bram. Combat objectives in both campaigns have no area.

1. Open `/campaigns`. Available campaigns explain their start action. Start
   `ashwood_alarm`; inspect **Next steps**. It should lead to Farmer Elin's quest
   menu. Unlock and explicitly accept the timber quest, complete it, then accept
   the newly unlocked defense quest through the journal.
2. Open the guidance detail view. Use its previous/next buttons when several pages
   exist, then return to the campaign list. These clicks must not accept a quest,
   start an encounter or produce an acceptance notification.
3. Verify `broken_banner` is locked before Ashwood is completed. Finish Ashwood,
   then start Broken Banner and inspect its Miner Bram unlock hint. With temporary
   parallel-running test campaigns, select each in turn and verify its hints. An untracked campaign card
   should explain tracking, without borrowing another campaign's next steps.
4. Open `/quests` before accepting an Ashwood quest. The campaign-related scopes
   show the same tracked-campaign guidance. Switch to **Standalone**: no campaign
   guidance should remain, while standalone cards still work.
5. Cycle the status and scope filters, and change quest pages. Guidance must remain
   separate from the filtered cards and from their clickable slots. The guidance
   detail view must return to the journal with its existing filters intact.
6. Accept a quest with a left click. Its card explains fulfilling its objectives.
   Once it is `READY`, the card explains completing it and claiming rewards with a
   left click in the journal. Click once and verify the existing completion and
   reward behavior. No return to an NPC should be required by the guidance.
7. Reopen both menus repeatedly. Opening, filtering and paging must leave quest
   acceptance, campaign selection, rewards and notifications unchanged.

## NPC and long-text cases

The bundled story exercises normal NPC-menu offers but not dialogue-only quest acceptance. For these checks,
use temporary test definitions based on the existing
[dialogue](../../dialogues/overview.md), [NPC](../../npcs/overview.md) and
[quest](../../quests/definition.md) configuration. Restore your normal definitions
afterwards.

- Put a locked dialogue-only quest in a tracked campaign and provide an actually
  reachable `ACCEPT_QUEST` choice. Check that **Next steps** names the exact
  configured NPC and quest, while the full quest card stays hidden until accepted.
  Reject or leave the dialogue: the hint must not have accepted anything.
- For a normal NPC-menu offer, ensure the NPC has no selected dialogue hiding the
  menu fallback. The unlock hint must explain that unlocking is followed by a
  separate explicit acceptance. Confirm both actions still occur separately.
- Supply multiple parallel offers and very long quest/NPC names, including a long
  word without spaces. Read every text page in both menus: the entire text and all
  alternatives must remain reachable. NPC capitalization must remain unchanged.
- Complete or accept a step, reopen the menu and check that the refreshed guidance
  no longer recommends the old action. Guidance is recalculated on request; it is
  not a continuously updating HUD or a reservation of an offer.

The existing unlocked dialogue-quest acceptance limitation is documented in
[guidance selection](./guidance.md). These menus do not alter that lifecycle rule.

## Loading, reconnect and Folia

- Open a menu while player data is loading and check its distinct loading message.
  After loading, reopen it to obtain the new snapshot.
- With a deliberately failed player-data load, check the readable error message
  instead of a fabricated next action. Restore the test environment afterwards.
- Disconnect while a scheduled open or click is pending, then reconnect and reopen.
  A delayed click on an old holder must not affect the new menu. Filters and detail
  navigation must operate only on the currently managed holder.
- On Folia, open both menus, navigate their detail pages and move between regions.
  Check the server log for ownership violations. Controller entry points must
  dispatch inventory creation, opening and click-driven changes through the owning
  player's scheduler; close cleanup removes only the exact closing holder.

These are manual checks to be performed by the server operator. Automated tests
alone do not establish that live Paper/Folia rendering has been verified.
