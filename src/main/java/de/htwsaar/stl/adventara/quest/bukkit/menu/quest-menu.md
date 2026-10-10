# Quest GUI System

The quest journal displays quests, objectives, rewards and their current status. Its
inventory rendering is separate from quest lifecycle decisions and event transport.

## Components and dependencies

- `QuestGuiController` coordinates opening, clicks and refreshes. It uses
  `DomainEventPublisher` for `QuestInteractionEvent`, the GUI manager and service,
  the quest tracker and `PlatformTaskScheduler`.
- `QuestGuiManager` stores the current inventory holder by player UUID. Each opening
  creates a fresh holder; closing removes only the matching instance.
- `QuestGuiService` selects quests through `PlayerQuestScopeService`, reads cached
  statuses and uses `QuestViewAssembler` to prepare the rendering data.
- `QuestGuiMenu` renders that data and maintains filter, pagination and slot mappings.
- `QuestGuiClickListener` and `QuestGuiCloseListener` forward Bukkit inventory events
  to the controller.

## Opening and refreshing

The controller schedules opening in the player's execution context. It checks that the
player is available, creates the menu, renders it through the GUI service and opens the
inventory. Filter and page clicks rerender the current menu through the same service;
there is no request/response event exchange for loading GUI data.

## Player interaction

Left-clicking a quest publishes `QuestInteractionEvent` through the domain event port
and then refreshes the menu. `QuestLifecycleServiceImpl` declares the corresponding `@Subscribe`
and decides whether to activate or complete that quest. The controller has no Guava
registration and does not own subscription handles.

Right-clicking a quest toggles tracking. Left and right clicks on filter buttons cycle
filters in the corresponding direction. Pagination buttons change the current page.
Scheduled clicks first verify that their inventory holder is still the current menu,
so callbacks for an already closed or replaced inventory cannot update its successor.

## Execution and ownership

Creation, rendering and opening run through the player's scheduler. Closing already
arrives in the player context and removes only the exact holder. Event publication
itself performs no scheduler switch; the shared transport adapter owns Guava dispatch.
Menus never register individual event subscriptions.
