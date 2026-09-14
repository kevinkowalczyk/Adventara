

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
BlockBreakHandlerRegistry EventPublisher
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