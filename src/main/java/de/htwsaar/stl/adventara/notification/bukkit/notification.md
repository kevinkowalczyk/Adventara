# Quest Notification System

## Responsibility

Manages player notifications caused by quest related events.

The notification system is responsible for creating, queuing and displaying
notifications to players. It reacts to events from the core layer and converts
quest state changes into Minecraft specific feedback such as titles and sounds.

The system is part of the Bukkit adapter layer and has no responsibility for quest
logic or state management.

## Responsibilities

- Receive quest related events from the core layer
- Create player notifications
- Queue multiple notifications per player
- Display notifications sequentially
- Play sounds related to notifications
- Remove queued notifications when players leave
- Prevent notification spam by limiting queue size

## Components

```text
QuestNotificationListener
│
├── Registers itself on the EventBus
├── Receives quest related events
├── Creates Notifications
└── Passes notifications to the NotificationManager

NotificationManager
│
├── Stores notification queues per player
├── Adds new notifications
├── Controls notification timing
├── Displays queued notifications
└── Removes player queues

NotificationQueue
│
├── Stores pending notifications
├── Tracks processing state
└── Provides FIFO notification handling

Notification
│
├── Defines how a notification is displayed
├── Sends itself to a player
└── Defines its display delay

TitleNotification
│
├── Implements Notification
├── Displays a Minecraft title
└── Plays an optional sound

QuestNotifications
│
├── Creates predefined quest notifications
├── Defines notification text
└── Chooses notification implementations
```

## Dependencies

```text
QuestNotificationListener
│
├── EventBus
└── NotificationManager

NotificationManager
│
├── JavaPlugin
└── Bukkit Scheduler

NotificationQueue
│
└── (none)

Notification
│
└── Bukkit Player API

TitleNotification
│
├── Bukkit Player API
└── Bukkit Sound API

QuestNotifications
│
└── Notification implementations
```

## Events

### Receives

- `QuestReadyEvent`
- `QuestCompletedEvent`
- `QuestUnlockedEvent`
- `QuestActivatedEvent`
- `PlayerLeftEvent`

### Publishes

None

The notification system only reacts to existing events and does not create new
core events.

## Notification Lifecycle

```text
Quest Event from Core Layer
        │
        ▼
QuestNotificationListener
        │
        ▼
Create Notification
        │
        ▼
NotificationManager
        │
        ▼
Add notification to player queue
        │
        ▼
Display notification
        │
        ▼
Remove notification from queue
```

## Notification Queue Handling

```text
New Notification
        │
        ▼
NotificationManager
        │
        ▼
Get player queue
        │
        ├── Queue exists
        │       │
        │       ▼
        │   Add notification
        │
        └── Queue does not exist
                │
                ▼
            Create queue
                │
                ▼
            Start processing
```

## Display Flow

```text
NotificationQueue
        │
        ▼
Get next Notification
        │
        ▼
NotificationManager
        │
        ├── Get Bukkit Player
        ├── notification.send(player)
        └── Schedule next notification
                │
                ▼
         Wait notification.delay()
                │
                ▼
          Display next notification
```

## Player Leave Handling

```text
PlayerLeftEvent
        │
        ▼
QuestNotificationListener
        │
        ▼
NotificationManager
        │
        ▼
Remove player notification queue
```

## Queue Limitation

Each player has a limited notification queue to prevent excessive notifications.

If too many notifications are generated at once, additional notifications are
discarded instead of creating a long notification chain.

This prevents situations where players receive outdated notifications minutes
after the related event occurred.

## Design

Only the `QuestNotificationListener` is registered on the EventBus.

The notification system is completely separated from the quest core logic.
The core layer only publishes quest events and does not know how these events
are displayed to players.

The Minecraft layer is responsible for converting these events into player
feedback using Minecraft specific features such as titles and sounds.

Notifications are represented by the `Notification` interface.
The `NotificationManager` operates only on this abstraction and is therefore
independent of concrete notification types.

Concrete implementations such as `TitleNotification` define how a notification
is presented to the player. Additional notification types (for example chat
messages or action bar notifications) can be introduced without modifying the
notification manager.

Each player's notifications are stored independently using their `UUID`.
This allows multiple players to receive and process notifications independently.