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
`QuestMapper` creates them from the `rewards` block: `items` become `ItemReward`s, `money`
and `skill-xp` become `BuiltInReward`s. Item ids are case-insensitive (`RewardItem.normalizeId`).

| Layer | Types | Role |
|---|---|---|
| `quest.rewards.domain` | `RewardItem`, `RewardItemEnchantment` | Item definition without quantity: item key, optional name, enchantments |
| `quest.rewards.application.port.outbound` | `RewardItemDefinitionSource`, `RewardItemTypeCatalog` | Validated definitions; platform check for items/enchantments during validation |
| `quest.rewards.application.port.inbound` | `RewardItemCatalogQuery` | Read access for quest validation (`QuestRegistryImpl`) and the quest journal |
| `quest.rewards.infrastructure.definition` | config, `RewardsParserYamlImpl`, `RewardDefinitionValidator`, `RewardItemMapper`, `RewardsLoaderYamlImpl`, `InMemoryRewardItemDefinitionSource` | Load `rewards.yml` (path via `RewardsFile`), report every problem with its YAML path, fail the start on errors |
| `quest.rewards.bukkit.adapter` | `BukkitRewardItemTypeCatalog`, `BukkitRewardItemFactory` | Registry lookups; build stacks split by maximum stack size |

The definitions load before quests: `QuestRegistryImpl` validates every quest
reward against `RewardItemCatalogQuery.ids()`. Names of built-in rewards are
reserved in `rewards.yml`. The file is
[optional](../definition-loading.md#optional-sources); `AppConfig` installs the bundled one
only while `default-content.enabled` is true.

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
it in the receiving player's owning execution context. `SavingRewardDeliveryDispatcher`
does so through `PlatformTaskScheduler.executeForPlayer`. Adapters check player availability and region ownership
before mutations. Incorrect context produces an explicit failure. New completion callers
must dispatch the entire completion operation to the player's scheduler before invoking
the lifecycle service.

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
| `DELIVERING` | waits for the save or is being handed out | settled by the delivery; `OPEN` when the session ends before the hand-out; `UNCERTAIN` after a load |
| `UNCERTAIN` | the attempt may have had an effect | never repeated; an administrator decides |

A delivered claim is removed, so the table `reward_claims` only holds outstanding rewards
and quests completed before the table existed need no migration.

### Delivery

```text
QuestCompletedEvent or PlayerLoadedEvent
  RewardClaimService           open claims → DELIVERING
  RewardDeliveryDispatcher     save the player (database worker)
     save failed or player gone → claims → OPEN
     saved                      → player context: hand out one claim after the other, record each outcome
  RewardDeliveryFinishedEvent  once per quest; RewardFeedbackListener tells the player
```

The save comes first, so the database knows about a delivery before it can have an effect. If the
server crashes afterwards, the claim is loaded as `UNCERTAIN` and not repeated. `RewardGrantUseCase`
hands out each reward:

| Outcome | Claim |
|---|---|
| `SUCCESS`, also of the gold-nugget fallback | removed |
| `REJECTED`, `PLAYER_UNAVAILABLE`, `ECONOMY_UNAVAILABLE` without a fallback attempt | `OPEN` again |
| `UNCERTAIN`, an exception | `UNCERTAIN` |

Delivery does not hold up the completion, so dependent quests may unlock before the rewards arrive.
`RewardsListener` does not use `PlayerLoadParticipant.unlock`, which runs under the login guard and
must stay short.

When a session ends, `RewardClaimSessionEndParticipantAdapter` reopens the claims that still wait for
their hand-out before the final save. Otherwise a quick logout would turn them into uncertain ones.
`RewardClaimReleaseService` is separate from `RewardClaimService`, because the player-data lifecycle
calls the first and the second calls the lifecycle.

`QuestLogPersistenceService` stores claims in the same transaction as the statuses. They
reference the quest by key without a foreign key, so deleting a quest definition keeps them.

**Limits:** the outcome of a delivery is stored with the next regular save, so a crash before that leaves
the claim `UNCERTAIN` even if the reward arrived. Inventory (`player.dat`) and Vault are saved by the
server and the economy plugin on their own, so an exactly-once guarantee is not possible: after a crash an
item can be missing although its claim was already removed.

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
