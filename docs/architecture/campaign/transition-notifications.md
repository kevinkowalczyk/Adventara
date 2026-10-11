# Campaign Transition Notifications

Campaign and quest feedback uses the existing notification queue. It does not
change quest acceptance, reward delivery, status transitions or their events.

## Responsibilities

`CampaignTransitionNotificationListener` translates lifecycle events into
immutable transition facts. It depends on the application inbound port, not on
a concrete EventBus. Its subscription lifecycle uses the existing event interfaces.

`CampaignTransitionNotificationCoordinator` owns batching, current-guidance
selection and login-scoped hint deduplication. It has no Bukkit dependencies.
`CampaignNotificationScheduler` describes delayed recipient-context evaluation; its Bukkit
adapter owns both the background delay and player dispatch.
`GuidanceNotificationOutput` submits prepared notification data to the existing
`NotificationManager`; that adapter retains responsibility for queue dispatch.
This submission boundary does not replace `NotificationSender`, which performs
actual delivery.

## Ordering and execution context

The activation event occurs before automatic quest unlocking. Quest completion
can trigger campaign completion and follow-up availability through nested event
delivery, followed by further quest unlocking. Reading guidance in the first
subscriber would therefore expose an intermediate state.

The coordinator collects transition facts during a short asynchronous batching
window, then dispatches evaluation to the player scheduler. Campaign activation,
selection and journal completion use that same owning player context, so evaluation
runs after the current interaction and its synchronous event chain have returned.
The player-scheduler implementation uses a queued callback. Ownership dispatch
alone is not used as the batching delay: the coordinator explicitly schedules the
window, which can also be advanced deterministically in tests.

Receipt only reads player-data readiness and captures its login generation.
The complete campaign-guidance query runs at deferred evaluation time. Nothing
polls for progress, and this coordinator does not send campaign hints on login.
A separate ready-quest welcome summary listens to the successful, generation-aware
`PlayerLoadedEvent`; it is sent only when quest rewards await collection.

## Combining feedback

Repeated facts and superseded transitions for the same subject are coalesced.
Independent quest or campaign subjects remain distinct notifications. The final
quest notice is combined with its configured campaign completion rather than
competing with another completion title. Domain events and reward processing
continue unchanged.

The foreground feedback receives one current next-step hint. Previously submitted
identical hints are suppressed within the same login; base transition feedback
is not globally suppressed. Successful handoff means submission to the existing bounded
queue, not guaranteed delivery. Queue admission limits, offline rejection and delivery
failures keep their existing behavior; notices are never automatically replayed. Completing a campaign points to deliberate selection
in the campaign menu and does not automatically track a follow-up campaign.
Only a real successful deliberate tracking change emits
`CampaignTrackingChangedEvent`. Re-selecting the tracked campaign emits nothing.

## Session safety and lifecycle

Pending batches retain both an object identity and the player-data generation.
Deferred work validates these before preparing output. Logout discards pending
work; a callback belonging to an earlier login must not consume or discard a
newer login's batch. The existing notification queue additionally protects its
own delivery sequence from callbacks for discarded sessions.

The existing `PlayerLeftEvent` is an immediate UUID-only lifecycle signal; it is
not a replayable historical logout with its own generation. No additional
persisted deduplication state is introduced. Shutdown stops pending coordination
as well as the existing queue's lifecycle.

## Verification

Tests use deterministic scheduling and recording output without Bukkit mocks.
They cover coalescing, final completion, independent notices, loading and offline
states, generation changes, and deferred callbacks after logout/rejoin.
Bundled-content tests additionally read the actual production resources and run
the NPC-offer queries and campaign menu view preparation. Same-named test YAML
fixtures must not shadow these resources.

See [menu verification](menu-verification.md) and the
[bundled quest guide](../../guides/bundled-quests.md) for the server walkthrough.
Inventory appearance and actual title/chat delivery still require a server check.
