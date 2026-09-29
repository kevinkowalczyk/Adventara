# Quest GUI System

## Responsibility

Manages the quest inventory shown to players.

The GUI system is responsible for creating, caching and updating quest menus.
It reacts to player interactions, requests quest data from the backend and renders
the current quest state inside the inventory.

## Responsibilities

- Create and cache quest menus
- Open and close quest inventories
- Handle inventory click events
- Request quest data
- Render quest updates
- Publish quest interaction events

## Components

```text
QuestGuiController
│
├── Handles GUI workflow
├── Receives QuestResponse
├── Opens quest menus
├── Handles menu refresh
└── Publishes GUI events

QuestGuiManager
│
├── Stores active QuestGuiMenu instances
└── Creates menus on demand

QuestGuiMenu
│
├── Renders quests
├── Stores slot mappings
└── Represents the inventory view

QuestGuiClickListener
│
└── Forwards inventory clicks to the controller

QuestGuiCloseListener
│
└── Removes menus when inventories are closed

QuestGuiService
│
├── Receives QuestRequest
├── Loads quest data
└── Publishes QuestResponse
```

## Dependencies

```text
QuestGuiController
│
├── EventBus
└── QuestGuiManager

QuestGuiManager
│
└── (none)

QuestGuiService
│
├── EventBus
├── QuestService
├── QuestProgressService
└── QuestStatusCache
```

## Events

### Receives

- `QuestRequest`
- `QuestResponse`
- `RefreshQuestMenuEvent`

### Publishes

- `QuestRequest`
- `QuestResponse`
- `QuestInteractionEvent`
- `RefreshQuestMenuEvent`

## GUI Lifecycle

```text
Player executes command
        │
        ▼
QuestGuiController
        │
        ▼
QuestGuiManager
        │
        ▼
Get or create QuestGuiMenu
        │
        ▼
Open inventory
        │
        ▼
Publish QuestRequest
```

## Menu Refresh

```text
QuestRequest
        │
        ▼
QuestGuiService
        │
        ├── Load quests
        ├── Read cached statuses
        └── Publish QuestResponse
                 │
                 ▼
        QuestGuiController
                 │
                 ▼
        Render QuestGuiMenu
```

## Player Interaction

```text
InventoryClickEvent
        │
        ▼
QuestGuiClickListener
        │
        ▼
QuestGuiController
        │
        ├── Determine clicked quest
        ├── Publish QuestInteractionEvent
        └── Publish RefreshQuestMenuEvent
```

## Closing the Menu

```text
InventoryCloseEvent
        │
        ▼
QuestGuiCloseListener
        │
        ▼
QuestGuiController
        │
        ▼
QuestGuiManager
        │
        ▼
Remove cached QuestGuiMenu
```

## Design

Only a single `QuestGuiController` is registered on the `EventBus`.

Each player's inventory is stored inside the `QuestGuiManager` and looked up by
their `UUID`.

This avoids registering one listener per opened inventory, reduces event
dispatching overhead and keeps the GUI classes free from event handling logic.