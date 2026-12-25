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
outcomes and continues with later entries after a reported failure. Durable
[reward claims](#reward-claims) were added later.

## Reward model and item definitions

A quest `Reward` is sealed: `BuiltInReward` carries a `RewardType` (`MONEY`,
`SKILL_XP_*`), `ItemReward` the normalized id of a `RewardItem` from `rewards.yml`.
`QuestMapper` decides by name: built-in names win, everything else is an item id.
Ids are case-insensitive (`RewardItem.normalizeId`), so older quest files with
`BREAD` keep working.

| Layer | Types | Role |
|---|---|---|
| `quest.rewards.domain` | `RewardItem`, `RewardItemEnchantment` | Item definition without quantity: item key, optional name, enchantments |
| `quest.rewards.application.port.outbound` | `RewardItemDefinitionSource`, `RewardItemTypeCatalog` | Validated definitions; platform check for items/enchantments during validation |
| `quest.rewards.application.port.inbound` | `RewardItemCatalogQuery` | Read access for quest validation (`QuestRegistryImpl`) and the quest journal |
| `quest.rewards.infrastructure.definition` | config, `RewardsParserYamlImpl`, `RewardDefinitionValidator`, `RewardItemMapper`, `RewardsLoaderYamlImpl`, `InMemoryRewardItemDefinitionSource` | Load `rewards.yml` (path via `RewardsFile`), report every problem with its YAML path, fail the start on errors |
| `quest.rewards.bukkit.adapter` | `BukkitRewardItemTypeCatalog`, `BukkitRewardItemFactory` | Registry lookups; build stacks split by maximum stack size |

The definitions load before quests: `QuestRegistryImpl` validates every quest
reward against `RewardItemCatalogQuery.ids()`. Names of built-in rewards are
reserved in `rewards.yml`. `AppConfig` installs the bundled file when missing; it
is not tied to `default-content.enabled`, like `npcs.yml`.

## Boundaries

`quest.rewards.application.port.outbound` owns neutral inventory and economy contracts. UUIDs,
`RewardItem` definitions, quantities and typed results cross these contracts; Player,
ItemStack and Vault objects stay in `quest.rewards.bukkit.adapter`. The service
resolves `ItemReward` ids through `RewardItemDefinitionSource`; a missing definition
fails only that entry. The gold-nugget money fallback is a fixed `RewardItem`.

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

`QuestCompletedEvent` carries only the quest key. The rewards are already in the quest
log as claims, so `RewardsListener` only asks `RewardClaimUseCase` to deliver them. A
ready quest whose definition is not loaded cannot be completed and stays ready.

## Reward claims

`QuestLog.complete` creates one `RewardClaim` per configured reward in the same call that
moves the quest to `COMPLETED`. A claim keeps the reward name and amount of that moment,
so later changes to the quest file do not affect it.

| State | Meaning | Next step |
|---|---|---|
| `OPEN` | nothing was delivered | delivered at completion or at the next login |
| `DELIVERING` | an attempt started, its outcome is not recorded | settled by the same call; `UNCERTAIN` after a load |
| `UNCERTAIN` | the attempt may have had an effect | never repeated; an administrator decides |

A delivered claim is removed, so the table `reward_claims` only holds outstanding rewards
and quests completed before the table existed need no migration.

`RewardClaimService` marks a claim `DELIVERING`, grants it through `RewardGrantUseCase` and
records the outcome:

| Outcome | Claim |
|---|---|
| `SUCCESS`, also of the gold-nugget fallback | removed |
| `REJECTED`, `PLAYER_UNAVAILABLE`, `ECONOMY_UNAVAILABLE` without a fallback attempt | `OPEN` again |
| `UNCERTAIN`, an exception | `UNCERTAIN` |

`RewardsListener` triggers delivery on `QuestCompletedEvent`, before dependent quests unlock,
and on `PlayerLoadedEvent`. It does not use `PlayerLoadParticipant.unlock`, which runs under
the login guard and must stay short.

`QuestLogPersistenceService` stores claims in the same transaction as the statuses. They
reference the quest by key without a foreign key, so deleting a quest definition keeps them.

**Limit:** player data is saved by autosave and at logout, not before each delivery. If the
server crashes between a delivery and the next save, the stored state is older than the
delivery, and the reward can be handed out again.

## Result and failure semantics

Each reward receives an ordered result retaining its original index, reward and
quantity. Primary outcomes distinguish success, unavailable players, unavailable
economy, rejected operations and uncertain ones. A MONEY request with missing economy additionally
records its inventory fallback outcome. Gold nuggets remain the historical
fallback, while the report explicitly states that no currency booking occurred.

A report is COMPLETED only when every primary grant succeeds (including the
empty list). It is PARTIALLY_GRANTED when at least one primary or fallback grant
succeeds but not all primary grants do. Otherwise it is FAILED. `RewardClaimService`
logs every reward that was not delivered as configured, with player, quest, claim and reason.

Inventory failures and Vault/XP exceptions may occur after a side effect, so they are
`UNCERTAIN`. Earlier grants are preserved. `REJECTED` states that nothing was delivered; only such claims are
[attempted again](#reward-claims). A failed Vault
booking is never converted into an item fallback: fallback is only for a missing
economy provider. Quest status remains COMPLETED regardless of reward outcomes.

## Verification

Application tests use simple inventory/economy/skill implementations without
Bukkit mocks. They cover mixed rewards, duplicate entries, partial results,
unavailable players, fallback, provider failures and unchanged XP sources.
Architecture checks protect neutral application packages from Bukkit, Paper,
Vault and concrete infrastructure dependencies. Real inventory overflow, special
item metadata and provider-specific Folia safety require server verification.
Vault integrations must themselves support calls from the player's owning region;
this adapter cannot make an incompatible economy plugin thread-safe.
