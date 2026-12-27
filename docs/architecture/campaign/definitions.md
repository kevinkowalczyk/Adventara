# Definitions and Repository Indexes

> Part of the [Campaign System documentation](index.md).

## YAML model

Each YAML file describes one `Campaign`:

```yaml
id: ashwood_alarm
name: "The Ashwood Alarm"
description: "Timber, stone and brave defenders must hold Ashwood together."

requirements:
  - type: CAMPAIGN_COMPLETED
    campaign: prologue_arrival

quests:
  - timber_for_the_barricades
  - c1_stones_for_the_wall
  - defend_ashwood

completion:
  final-quest: defend_ashwood

next-campaigns:
  - broken_banner
```

The model contains:

| Field                    | Purpose                                                   |
|--------------------------|-----------------------------------------------------------|
| `id`                     | Stable campaign identifier used by persistence and events |
| `name`                   | Player-facing display name                                |
| `description`            | Player-facing summary                                     |
| `requirements`           | Conditions for moving from `LOCKED` to `AVAILABLE`        |
| `quests`                 | Ordered quest ids belonging to the campaign               |
| `completion.final-quest` | Quest whose completion completes the campaign             |
| `next-campaigns`         | Declarative relationship to conceptual successors         |

The currently supported requirement type is `CAMPAIGN_COMPLETED`.

`next-campaigns` is currently metadata only. Runtime unlocking does not traverse this list; it evaluates the requirements of every locked campaign. Consequently, campaign prerequisites are the authoritative transition rule.

## Loading, validation and mapping

`YamlCampaignLoaderImpl` reads the files of the `campaigns` directory in file name order into raw
`CampaignConfig` beans. Parsing rules and the handling of broken files are the same for all features; see
[definition loading](../definition-loading.md).

`CampaignValidator` then checks the complete raw catalogue:

| Field                    | Checks                                                                                      |
|--------------------------|---------------------------------------------------------------------------------------------|
| `id`                     | Not blank, unique                                                                           |
| `quests`                 | Every quest exists, is listed once and belongs to one campaign only                         |
| `completion.final-quest` | One of the campaign's own quests; the whole `completion` block may be omitted               |
| `requirements`           | Known type, existing campaign, and no cycle, because its campaigns could never unlock        |
| `next-campaigns`         | Every campaign exists; cycles are allowed because the list is metadata                      |

All problems are [collected](../definition-loading.md#validation). If there is one, `YamlCampaignRepositoryImpl`
throws an `InvalidDefinitionException` with the complete list and the plugin does not start. The checks use all loaded quests, including deprecated ones.

`CampaignMapper` converts validated beans into the immutable records `Campaign`, `CampaignRequirement` and
`Completion`. Lists in `Campaign` are never null, a missing description becomes empty text, and the id stands
in for a missing name, so readers need no fallbacks.

## Repository indexes

`YamlCampaignRepositoryImpl` loads definitions once and builds immutable indexes:

```text
CampaignId ──────────► Campaign
QuestId ─────────────► owning CampaignId      (campaignIdByQuestId)
playable quest ids ──► minus assigned ids ──► standalone quest ids
```

Standalone quests are derived rather than explicitly configured: every playable quest not present in the quest-to-campaign index is standalone.

**Why use indexes:** campaign and GUI queries become direct lookups, and the validated ownership rule makes the reverse index unambiguous.

**Trade-off:** the repository is an immutable startup snapshot. Changes to YAML files require rebuilding the application context or restarting the plugin.

## Stable keys

Campaign and quest ids (`CampaignId`, `QuestId`) cross YAML, cache, events, and database boundaries. Display names are not identifiers. Renaming a display name is harmless; changing an ID changes identity and can leave previous player rows unrelated to the new definition.

The repository does not store per-player state. This boundary prevents accidental mutation of shared campaign definitions when one player's status changes.

## Bundled story contract

The Ember Banner contains five campaigns in prerequisite order: arrival, alarm,
broken banner, valley roads and the hollow below. The path preserves `quests`
order. Each final quest depends on the mandatory preceding quests; content tests
use the production quest and campaign requirement evaluators to prove fresh-player
reachability. Dialogue-flow tests check selected conversations at each stage,
including already-unlocked dialogue quests and encounter retries.

All previous quest IDs and objective keys remain stable. Updated content does not
reset stored campaign completion. See the [operator setup guide](../../guide/story-setup.md)
for migration, coordinates, balance assumptions and unsupported YAML fields.
