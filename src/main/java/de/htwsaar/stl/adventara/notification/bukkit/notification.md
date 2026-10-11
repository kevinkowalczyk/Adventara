# Player notifications

The notification system translates quest, campaign and skill events into titles,
chat messages and optional sounds. It does not change gameplay state.

- `NotificationListener` receives domain events and resolves display names.
- The application `NotificationFactory` creates immutable message data.
- `NotificationPresenter` creates Bukkit titles, chat output and optional sounds.
- The application `NotificationCoordinator` owns ordering, outcomes and sequence tokens.
- The Bukkit adapter `NotificationManager` dispatches through `PlatformTaskScheduler`
  and delegates leave/shutdown cleanup to the coordinator.
- `NotificationQueue` provides bounded priority ordering with FIFO ties.
- `BukkitNotificationSender` accesses the recipient inside the player context.

See [notification delivery architecture](../../../../../../../../../docs/architecture/notifications.md)
for priority rules, timings, overload behavior, threading and verification.
