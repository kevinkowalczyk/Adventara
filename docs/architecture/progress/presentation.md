# Progress Presentation

> Part of the [Progress System](README.md). See also: [backend.md](backend.md), [events.md](events.md).

## 1. Responsibility

The presentation layer is where Progress state becomes visible to the player.

Ownership in this layer is split:

* some components are Progress-owned because they render objective progress,
* other components merely interact with Progress while owning status, UI elements, skills, or rewards.

This document covers the sidebar, quest GUI, and notification integration, and explicitly marks the ownership boundary in each case.

---

## 2. Gameplay Input Flow (Shared Boundary)

The shared gameplay listeners translate Minecraft actions into core events consumed by both Progress and Skills.

```
Player breaks block / kills entity
        │
        ▼
Shared Minecraft listeners
        │
        ├── BlockBreakListener
        │
        └── PlayerKillListener
                │
                ▼
        Publish core gameplay events
                │
                ├───────────────┐
                ▼               ▼
         Progress System    Skill System
```

These listeners are shared boundaries. They do not belong to Progress merely because they publish progress-relevant events.

From the Progress perspective, their responsibility is limited to publishing:

* `BlockBrokenEvent`,
* `EntityKillEvent`.

They may also feed skill XP handlers and other gameplay subsystems. That behavior is outside the Progress ownership boundary.

---

## 3. Sidebar

The sidebar displays pinned quests. Pinning decisions are status-driven, not Progress-owned.

Progress owns only the per-objective lines inside a pinned quest.

### 3.1 Ownership Split

| Aspect | Owner |
|---|---|
| Which quests appear in the sidebar | Status/lifecycle boundary |
| Pinning and unpinning behavior | Status-driven components |
| Objective progress lines for a pinned quest | Progress System |

### 3.2 `PlayerQuestTracker`

The component responsible for rendering objective lines is `PlayerQuestTracker`, limited to its progress-related responsibility.

At render time it reads:

```
progressCache.get(player, questName)
```

and renders:

* icon state,
* objective title,
* current/max counter.

This is the only presentation component confirmed to read progress directly from the cache at render time.

```
Sidebar rendering
        │
        ▼
PlayerQuestTracker (objective lines only)
        │
        ▼
Read QuestProgressCache
        │
        ▼
Render objective line
```

### 3.3 Shared Sidebar Components

Components: `QuestSidebarListener`, `QuestTrackerService`.

**Progress relevance:** render per-objective progress lines inside pinned quests.

**Non-Progress responsibilities:**

* sidebar routing,
* pinning/unpinning decisions,
* status-driven visibility rules.

Pinning is driven by quest status and lifecycle events, not by Progress state alone.

The sidebar routing and pinning logic belongs to status/tracker components, not Progress.

---

## 4. Quest GUI

The quest GUI displays multiple kinds of information:

* quest status,
* filters,
* pagination,
* skill requirements,
* rewards,
* objective progress lore.

Only the objective-progress aspect is owned by Progress.

### 4.1 Progress-Owned GUI Aspect

Objective progress lore is rendered through:

```
QuestItemFactory
        │
        ▼
QuestView.progress()
        │
        ▼
Render per-objective current/required line
```

The rendering uses color coding based on completion percentage:

* green for fully completed objectives,
* yellow for partially completed objectives at or above the midpoint threshold,
* red for lower progress.

This is a presentation rule owned by Progress because it represents objective progress state.

### 4.2 Non-Progress GUI Aspects

The following are **not** Progress-owned:

* menu chrome,
* status colors,
* filters,
* pagination,
* skill requirement display,
* reward display.

These belong to the broader Quest GUI and related subsystems.

```
Quest GUI
        │
        ├── Status / chrome ───── external
        ├── Skills / requirements ─ external
        ├── Rewards ──────────── external
        │
        └── Objective progress lore ─ Progress-owned
```

The GUI may pull full progress state through the service facade (`QuestProgressService.getQuestProgress`, see [backend.md § getQuestProgress](backend.md#34-getquestprogressplayer)), but the architectural boundary remains: only objective-progress data and rendering belong to Progress.

### 4.3 Shared Quest GUI Components

Components: `OpenQuestsMenuCommand`, `QuestGuiController`, `QuestGuiService.renderMenu()`, `QuestGuiMenu.render()`, non-progress fields of `QuestView`.

**Progress relevance:** objective progress data and lore rendering.

**Non-Progress responsibilities:** GUI chrome, status display, filters, pagination, skill requirements, reward presentation.

---

## 5. Notifications

Milestone notifications are part of the Progress presentation layer because they communicate objective milestone transitions.

However, the notification infrastructure itself is shared.

### 5.1 Progress-Owned Notification Path

The Progress-owned path includes:

* `NotificationListener.onMilestoneReached()`,
* `NotificationFactory.milestoneReached()`,
* chat notification rendering for progress bars and milestone text.

This path builds notifications from the event payload alone (`ObjectiveProgressMilestoneEvent`, see [events.md](events.md)).

It does **not** read the progress cache during notification construction.

```
ObjectiveProgressMilestoneEvent
        │
        ▼
NotificationListener.onMilestoneReached
        │
        ▼
NotificationFactory.milestoneReached
        │
        ▼
ChatNotification.send / progressBar
```

Example representation:

```
[████░░░░░░] 3/10
milestone text
```

### 5.2 Shared Notification Infrastructure

Components: `NotificationManager`, generic notification infrastructure.

**Progress relevance:** milestone notification path.

**Non-Progress responsibilities:** level-ups, status changes, rewards, other gameplay notifications, general notification dispatch.

Only the milestone path is Progress-owned.

---

## 6. Presentation Model Summary

```
Progress state
        │
        ├── Sidebar objective lines
        │
        ├── GUI objective lore
        │
        └── Milestone notifications
```