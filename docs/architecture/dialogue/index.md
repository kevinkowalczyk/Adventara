# NPC Dialogue System

The dialogue system turns YAML definitions into NPC conversations selected for each player. It separates shared story content from the player's quest status, skills, encounter outcomes and short-lived conversation state.

## Responsibilities

The dialogue package owns:

- loading and validating dialogue files;
- mapping valid configuration into dialogue, node, choice, and condition objects;
- resolving an NPC's dialogue IDs and selecting an eligible dialogue;
- filtering choices for the current player;
- managing conversation input, presentation, and cleanup.

It delegates quest transitions to the quest lifecycle, reads quest status, skills and encounter outcomes from their existing services, and uses the NPC subsystem for identity and the quest menu. Dialogue sessions do not persist a separate story state.

## Package map

```text
dialogue/
├── domain/
│   ├── model/            Dialogue, node, choice and condition records
│   ├── selection/        DialogueSelector: priority and choice filtering
│   └── session/          DialogueSession, DialogueInput, InputTransition
├── application/
│   ├── model/            DialogueView, LockResult, DialogueQuestOffer
│   ├── port/inbound/     Conversation, session, selection and quest-offer queries
│   ├── port/             DialogueDefinitionSource, DialogueConditionSource,
│   │                     DialoguePresenter, DialogueMovementLock, NpcQuestMenuPort
│   └── service/          Conversation, selection and quest-offer services
├── infrastructure/
│   ├── adapter/          PlayerProgressConditionSource (quest, skill, encounter queries)
│   └── definition/       config, parser, loader, validator, mapper, registry
│                         (+ InMemoryDialogueDefinitionSource)
└── bukkit/
    ├── adapter/          ChatDialoguePresenter, BukkitDialogueMovementLock,
    │                     NpcQuestMenuAdapter
    └── listener/         Input, protection, and exit events
```

## Main flow

```text
dialogues/*.yml ─► SnakeYAML configs ─► validation ─► domain dialogues
                                                       │
npcs.yml ─► NPC dialogue IDs ───────────────────────────┤
                                                       ▼
                                             definition source indexes
                                                       │
NPC click ─► select by conditions and priority ─► player session
                                                       │
                          quest status + skills + encounter outcomes ─► visible choices
                                                       │
                             input ─► next node / quest action / close
```

Definitions are loaded once at startup. Player-specific conditions are evaluated when a conversation starts and when a node is displayed; the current choice is checked again immediately before it is applied.

## Design boundaries

The YAML model is an input format, not the runtime model. Validation can therefore report malformed fields before the mapper creates typed conditions and actions. The domain records hold the validated conversation graph, while `DialogueConversationService` holds only the player's current `DialogueSession`.

`DialoguePresenter`, `DialogueMovementLock` and `NpcQuestMenuPort` isolate the conversation from the platform. The conversation service works on UUIDs and `DialogueView` values; `ChatDialoguePresenter` writes to chat and action bar. Bukkit input is captured by the listeners and passed as `DialogueInput`. `DialogueBoundaryRulesTest` and `FeatureBoundaryRulesTest` guard these boundaries.

## Documentation map

- [Definitions, validation, and definition source](definitions.md)
- [Selection, conditions, and quest integration](selection-and-conditions.md)
- [Minecraft session and presentation](minecraft-integration.md)

The German [dialogue authoring guide](../../dialogues/overview.md) is intended for server operators. These pages describe implementation boundaries and trade-offs.
