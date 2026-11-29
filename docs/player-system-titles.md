# Player System titles: acquisition review

Inventory of all 17 bundled titles in the installed Player System 0.0.11 dependency.
This is a reference for a future joint design discussion, not a new unlock plan.

Title rewards are excluded from Riftfall's System shop catalogue by effect type
`player_system:title`, regardless of the offer ID. This excludes them from Daily
and Always-on/Basics stock and native purchase validation. Datapack offers using
the same title effect are also excluded. Other shop rewards remain available.
Existing owned titles are preserved. No new earning requirements are introduced.

## Complete inventory

| Title | Registry ID | Previous bundled shop availability | Display color |
| --- | --- | --- | --- |
| Ascendant | `player_system:ascendant` | Not sold in the bundled shop | `#FF9F5A` |
| Elite | `player_system:elite` | Shop: 450 coins, grade A (removed) | `#D68CFF` |
| Famed | `player_system:fame_famed` | Not sold in the bundled shop | `#FFD25A` |
| Known | `player_system:fame_known` | Not sold in the bundled shop | `#C8D6E5` |
| Legend of the Spire | `player_system:fame_legend` | Not sold in the bundled shop | `#FF8AD8` |
| Noted | `player_system:fame_noted` | Not sold in the bundled shop | `#6CF08C` |
| First Clearer | `player_system:first_clear` | Not sold in the bundled shop | `#F2C14E` |
| Novice | `player_system:novice` | Shop: 40 coins, grade G (removed) | `#B8C4D6` |
| Pathfinder | `player_system:pathfinder` | Shop: 120 coins, grade D (removed) | `#5AC8FF` |
| Plunderer | `player_system:plunderer` | Not sold in the bundled shop | `#B455FF` |
| Seeker | `player_system:seeker` | Shop: 90 coins, grade E (removed) | `#6CF08C` |
| Sovereign | `player_system:sovereign` | Shop: 700 coins, grade S (removed) | `#FF6A5A` |
| Synthesist | `player_system:synthesist` | Not sold in the bundled shop | `#7FD1FF` |
| Tower Champion | `player_system:tower_season_top1` | Not sold in the bundled shop | `#F2C14E` |
| Tower Climber | `player_system:tower_season_top10` | Not sold in the bundled shop | `#B08A5A` |
| Tower Vanguard | `player_system:tower_season_top3` | Not sold in the bundled shop | `#C9D2E0` |
| Vanguard | `player_system:vanguard` | Shop: 180 coins, grade C (removed) | `#FFD25A` |

The bundled title JSON definitions specify display color only; they define no
stat bonuses. Title-related bonuses from other systems are outside this inventory.
Spell Atlas titles, including Nemesis Hunter, are a separate set and are not
included among these 17 Player System definitions.

## Existing non-shop references

These are observations about the installed mod, not proposed requirements:

- First Clearer: `DungeonRewardService` grants it through first-clear rewards.
- Known, Noted, Famed, Legend of the Spire: `PatronService` grants them at fame levels.
- Tower Champion, Tower Vanguard, Tower Climber: `SeasonRewards` references them
  for Tower season placement rewards.
- Ascendant and Synthesist: `SkillTrials` defines title constants for these skills-related
  titles. Exact granting conditions still need auditing before designing changes.
- Plunderer: a bundled title definition exists; its acquisition route has not been
  established in this audit.
- Novice, Seeker, Pathfinder, Vanguard, Elite, Sovereign: their bundled shop route
  is removed. Replacement earning conditions are intentionally undecided.

## Follow-up discussion

Together, decide appropriate achievements for the six former shop titles and
review the existing routes for the remaining eleven. Avoid assigning a new route
until its current grants and any related rewards have been checked for duplicates.

## Sources

Dependency JAR: `player_system-1774060.jar` (mod version 0.0.11).
Bundled resources: `data/player_system/playersystem/titles/*.json`,
`data/player_system/playersystem/shop/title_*.json`, and
`assets/player_system/lang/en_us.json`. Runtime references listed above were
inspected in the installed dependency.
