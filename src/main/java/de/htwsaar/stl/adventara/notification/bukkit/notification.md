# Player notifications

The notification system translates quest, campaign and skill events into titles,
chat messages and optional sounds. It does not change gameplay state.

- `NotificationListener` receives domain events and resolves display names.
- `NotificationFactory` creates the corresponding presentation.
- `NotificationManager` coordinates one independent delivery sequence per player
  through `PlatformTaskScheduler` and clears it on leave or shutdown.
- `NotificationQueue` provides bounded priority ordering with FIFO ties.
- `BukkitNotificationSender` accesses the recipient inside the player context.

See [notification delivery architecture](../../../../../../../../../docs/architecture/notifications.md)
for priority rules, timings, overload behavior, threading and verification.
