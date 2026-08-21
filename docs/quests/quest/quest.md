# Quest System

## Responsibility

Manages quest definitions.

The quest system is responsible for loading quests from disk, validating them,
storing them in the database and providing access to all registered quests.

## Responsibilities

- Load quest definitions from the quests directory
- Parse quest definition files
- Validate all quest definitions
- Store valid quests in the database
- Provide quest definitions to other services

## Dependencies

```text
QuestService
│
└── QuestDao
        │
    QuestRegistry
        │
        ├── QuestLoader
        │       │
        │       └── QuestParser
        │
        └── QuestValidator
                │
                └── QuestValidationRule
```

## Startup Flow

```text
QuestService
        │
        ▼
     QuestDao
        ├── Store quests
        ▼
QuestRegistry
        │
        ├── Load quest files
        ├── Parse quests
        ├── Validate quests
        └── Return valid quests
```

## Validation

Each quest is validated using a collection of validation rules.

```text
QuestValidator
        │
        ▼
QuestValidationRule
        │
        └── Validate a single aspect of the quest
```

## Example

### Loading quests

```text
QuestLoader
        │
        ├── Read InputStream
        ▼
QuestParser
        │
        └── Parse quest definition
```