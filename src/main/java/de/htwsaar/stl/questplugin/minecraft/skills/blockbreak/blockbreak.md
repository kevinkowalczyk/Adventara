

```
        ┌─────────────────┐
        │ BlockBreakEvent │
        └────────┬────────┘
                 │
                 ▼
        BlockBreakListener
                 │
    ┌────────────┴────────────┐
    ▼                         ▼
HandlerRegistry           EventPublisher
    │
    ▼
WoodcuttingBlockHandler
    │
    ▼
TreeFellingService
      │
┌─────┴─────┐
▼           ▼
Tracker     EventPublisher
```