# Reward delivery through ports and adapters

## Architecture convention and existing order (#84)

Before this refactoring, `QuestLifecycleServiceImpl.completeQuest` checked the
playable scope and READY status, wrote COMPLETED, synchronously posted
`QuestCompletedEvent`, and finally unlocked dependent quests. `RewardsListener`
invoked `RewardsGranter` during that synchronous event. Subscribers are not
ordered relative to one another, but event dispatch finishes before the lifecycle
method proceeds to unlocking.

The old granter resolved the player once, traversed rewards in configured order,
deposited MONEY through Vault when available, and otherwise mapped MONEY to gold
nuggets. Item leftovers were dropped at the player's position. Skill XP used
`SkillProgressionService` and `XpSource.QUEST_REWARD`. Offline players were silently
ignored; Vault response failures were ignored; a thrown exception could stop the
remaining rewards. Quest completion was not rolled back.

The refactoring preserves the completion/event/unlock sequence, reward order,
quantities, XP sources, item metadata and overflow behavior. It adds explicit
outcomes and continues with later entries after a reported failure. It introduces
neither automatic retries nor durable delivery orders.

## Boundaries

`quest.rewards.application.port` owns neutral inventory and economy contracts. UUIDs,
`RewardType`, quantities and typed results cross these contracts; Player,
ItemStack and Vault objects stay in `quest.rewards.bukkit.adapter`.

`quest.rewards.application.service` coordinates immutable reward requests, preserving
list order and duplicate entries. Existing `SkillProgressionService` remains the
XP dependency. This is a quest-owned reward subfeature with a separate application package, because quest source
recognition must continue to be independent of skill rewards.

The application does not create items or schedule work. The caller must invoke
it in the receiving player's owning execution context. The synchronous completion
listener invokes it inline; GUI/NPC interaction entry points already execute in
that player's context. Adapters check player availability and region ownership
before mutations. Incorrect context produces an explicit failure; it does not
schedule deferred delivery, silently drop work on retirement, or change the
completion order. New completion callers must dispatch the entire completion
operation to the player's scheduler before invoking the lifecycle service.

`QuestCompletedEvent` carries only the quest key. `RewardsListener` resolves the
rewards through `QuestCatalogQuery`; if the definition is no longer loaded, it logs
a warning and grants nothing.

## Result and failure semantics

Each request receives an ordered result retaining its original index, type and
quantity. Primary outcomes distinguish success, unavailable players, unavailable
economy and failed operations. A MONEY request with missing economy additionally
records its inventory fallback outcome. Gold nuggets remain the historical
fallback, while the report explicitly states that no currency booking occurred.

A report is COMPLETED only when every primary grant succeeds (including the
empty list). It is PARTIALLY_GRANTED when at least one primary or fallback grant
succeeds but not all primary grants do. Otherwise it is FAILED. The listener logs
non-successful entries with player, quest, entry, quantity, primary and fallback
outcomes.

Inventory failures and Vault/XP exceptions may occur after a side effect. FAILED
does not guarantee rollback or prove that nothing was delivered. Earlier grants
are preserved and no entry or batch is automatically repeated. A failed Vault
booking is never converted into an item fallback: fallback is only for a missing
economy provider. Quest status remains COMPLETED regardless of reward outcomes.
A persisted, idempotent offline delivery queue is a separate future feature.

## Verification

Application tests use simple inventory/economy/skill implementations without
Bukkit mocks. They cover mixed rewards, duplicate entries, partial results,
unavailable players, fallback, provider failures and unchanged XP sources.
Architecture checks protect neutral application packages from Bukkit, Paper,
Vault and concrete infrastructure dependencies. Real inventory overflow, special
item metadata and provider-specific Folia safety require server verification.
Vault integrations must themselves support calls from the player's owning region;
this adapter cannot make an incompatible economy plugin thread-safe.
