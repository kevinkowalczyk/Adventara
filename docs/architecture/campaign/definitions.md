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

## Parser and loader

`YamlCampaignParserImpl` uses SnakeYAML and maps kebab-case properties such as `final-quest` to Java bean properties such as `finalQuest`. It has no Bukkit dependency, so parser behavior can be tested without a Minecraft server.

SnakeYAML builds the identifiers itself: `id`, every `next-campaigns` entry and `requirements[].campaign` become `CampaignId`, and `quests` entries and `final-quest` become `QuestId`, through their single-string constructors. A blank campaign id therefore fails while parsing (`CampaignParseException`), so the loader logs and skips that file like any other malformed definition.

`YamlCampaignLoaderImpl`:

- reads configured files from the plugin data folder's `campaigns` directory;
- accepts `.yml` and `.yaml` files;
- sorts resource names for deterministic loading;
- logs and skips malformed campaign definitions;
- propagates file I/O failures.

Skipping one malformed definition allows unrelated campaigns to remain usable. The trade-off is that a server can start with an incomplete campaign catalogue, so parse errors must remain prominent in logs.

## Repository indexes

`YamlCampaignRepositoryImpl` loads definitions once and builds immutable indexes:

```text
CampaignId ──────────► Campaign
CampaignId ──────────► ordered quest ids      (questIdsByCampaignId)
QuestId ─────────────► owning CampaignId      (campaignIdByQuestId)
playable quest ids ──► minus assigned ids ──► standalone quest ids
```

The reverse quest index enforces that a quest belongs to at most one campaign. Duplicate campaign IDs, a missing campaign id and blank quest ids fail repository construction.

Standalone quests are derived rather than explicitly configured: every playable quest not present in the quest-to-campaign index is standalone.

**Why use indexes:** campaign and GUI queries become direct lookups, and the ownership invariant is checked once during startup.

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
