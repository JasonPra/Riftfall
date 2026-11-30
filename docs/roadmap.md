# Requested feature roadmap

## Adventurers Association services — planned gameplay batch

- Use custom player-shaped, adventurer-themed NPCs for Association and rift-camp personnel, replacing the villager placeholders. Receptionist, quartermaster, appraiser and guard roles should share the same persistent NPC foundation.
- Register as an official adventurer at a village association.
- Issue an adventurer badge/card that reflects the player's current Player System grade.
- Unlock better jobs as the registered adventurer's grade increases.
- Add NPC-issued contracts and hunting jobs beyond the existing quest board.
- Buy useful monster ingredients and rift materials for coins using a curated eligibility list.
- Exclude obvious junk such as rotten flesh. Monster bones are eligible ingredients, with custom weapon and armor recipes planned later.
- Use the reception, records/workshop areas, and the back-room receiving/appraisal counter in the village building.

These services are planned; the structure batch retains the existing board/shop interaction without claiming the new services are implemented.

## Persistent corpses, carrying, appraisal and harvesting — requested to-do

- Player and creature deaths produce a ragdoll of the actual model, including deaths caused by other entities as well as players.
- While ragdolling, moving or being carried, a corpse is a physics entity.
- Once it stops ragdolling and settles, freeze that exact pose and preserve it as a persistent block entity until the player moves it.
- Holding the interaction button seamlessly converts the settled block entity back into a physics entity for carrying; setting it down restores physics until it settles again.
- Let the player carry and place a monster corpse on the association's special back-room appraisal counter.
- A nearby attendant assesses the monster's grade and the corpse's quality and offers coins to buy it.
- Later add a player skill for butchering/harvesting monster corpses into useful crafting parts.
- Give appropriate crafter NPCs that skill too, allowing them to turn purchased corpses into materials for weapons, armor and other crafting.
- Preserve corpse identity, pose, grade and quality across settling, carrying and saving. Block/entity conversion, selling and harvesting must keep one authoritative corpse and avoid duplicate rewards.

## Class progression — brainstorm before implementation

- Build additional class paths from existing starting classes.
- Rare and hidden classes require the appropriate starting class, prerequisites and special rare quests.
- Brainstorm the first class with the user before implementing it.

## Completed foundation batches

- Structure generation: supported rift camps and three additive street-connected civic plots (Association, jail and builder’s hut).
- Custom Association NPCs: persistent roles/home locations, migration of tagged placeholders, profession-specific male/female role models, shaded layered garments, independent skin/eye/hair palettes and full Epic Fight biped combat support.
- Village-wide humanoid residents and wandering merchants, with preserved professions, trading and village behavior; helmet-safe hair and contrasting palettes.
- Dedicated lime-plaster walls and public commons, reception, appraisal and receiving rooms in new halls.
- Custom wall-mounted noticeboard: retained Player System Contracts/shop interface and proximity checks, with a matching craftable board and supporting walls in new structures.

Coin-based resident trading, physical stock, local warrants, surrender/jails and material-driven architects are implemented. Shared provider-based quest services, faction/branch reputation, finite wages and recommendation rewards are implemented. Registration, badges, the actual hunting contract catalogue, Association ingredient purchasing and corpse systems below remain planned.

- Regional appearance probabilities allow every palette everywhere; season-aware layered outfits preserve professions and saved identity.
- Village economy and law: real-stock coin trades, persistent local warrants, surrender, escrow, jail sentences and solo accelerated bunk rest.
- Drafting-table architect recruitment, category ledger orders, incremental workshop-to-Association quest chains, managed renovations and explosion repair jobs.

## Delivery order and small implementation batches

Estimates are focused implementation slices, not guarantees; integration failures may require another slice. Complete, verify and push each coherent batch on `prototyping`. Do not mark a feature complete until its integration checks pass.

| Batch | Estimate | Depends on | Deliverable / completion check |
| --- | --- | --- | --- |
| 1. Structure generation | 15–20 min | Completed | Fortified rift camps and additive village civic plots; dry terrain support, connected streets, commons board, separate work rooms and camp-only sleeping shelters. |
| 1a. Custom Association NPC entity | 15–20 min | 1 | Register persistent player-shaped Association staff with saved role and home location; replace Association/camp villager placeholders without duplicate spawns. |
| 1b. NPC appearance and behavior | 15–20 min | 1a | Theme-appropriate humanoid renderer, clothing and role variants; verify equipment, idle/walk behavior and interactions. |
| 1c. Wall-mounted Association noticeboard | 15–20 min | 1 | Replace the native two-block terminal in camps and halls with a custom wall-mounted board, themed frame and notices. Preserve current board/shop behavior and server validation; verify placement, wall attachment, hitbox and interaction. |
| 2. Association registration data | 10–15 min | 1b, 1c | Persist registration server-side; test save/reload and existing-player migration. |
| 3. Adventurer badge | 10–20 min | 2 | Issue a badge/card showing current System grade; prevent duplicate registration rewards and stale grade displays. |
| 4. Shared quest foundations | Completed | — | Reusable stages, player/NPC claims, objective progress, atomic hand-ins, ledgers and reward receipts; construction provider integrated. |
| 4a. Association contract catalogue | 15–20 min | 2, 4 | Add authored non-construction NPC contracts, acceptance and world progress through the shared provider interface. |
| 5. Hunting contracts | 15–20 min | 3, 4 | Initial grade-gated hunting jobs; verify kill attribution, payout and one-time completion. |
| 6. Material buyer | 15–20 min | 2 | Curated ingredient/rift-item prices and transactions; exclude rotten flesh, allow useful monster bones; verify inventory and coin accounting. |
| 7. Corpse compatibility assessment | 10–20 min | 1 | Identify available physics support and model/rig requirements for vanilla, Epic Fight and GeckoLib; define persisted pose and ownership format before implementation. |
| 8. Authoritative corpse data | 15–20 min | 7 | Corpse identity, source type, grade, quality, pose and inventory persistence; ensure only one live representation can own its contents. |
| 9. Death and gear transfer | 15–20 min | 8 | Create corpses for player- and entity-caused deaths; transfer supported worn gear/inventory without also dropping duplicate items. Preserve normal unsupported-mob behavior until supported. |
| 10. Corpse loot menu | 15–20 min | 9 | Right-click gear/inventory-bearing corpses to loot and remove equipment; synchronize model gear, enforce distance and prevent simultaneous-player duplication. Player-corpse access rules remain a separate design decision. |
| 11. Physics prototype | 15–20 min | 7, 8 | One supported biped ragdoll with collision and stable settling; this is a prototype, not universal model support. |
| 12. Settled block entity | 15–20 min | 11 | Freeze the exact resting pose into a persistent block entity; verify reload and safe placement without replacing existing terrain. |
| 13. Carry and release | 15–20 min | 10, 12 | Hold interact to restore the physics entity and carry it; release, settle and freeze again, preserving remaining loot and pose identity. |
| 14. Multiplayer lifecycle checks | 15–20 min | 13 | Test simultaneous interaction, disconnects, chunk unloads and entity/block transitions for lost or duplicated corpses/items. |
| 15. Additional corpse rigs | 15–20 min per rig family | 14 | Add and verify further vanilla, Epic Fight and GeckoLib model families individually; arbitrary rigs may need multiple slices. |
| 16. Appraisal counter | 15–20 min | 6, 14 | Recognize delivered monster corpses and display attendant offers based on grade and quality. Account for removed valuable gear. |
| 17. Corpse purchase | 10–20 min | 16 | Accept an offer exactly once, transfer corpse ownership and award coins atomically. |
| 18. Harvesting definitions | 10–20 min | 8, 17 | Define useful parts and yields, plus future weapon/armor recipe inputs. |
| 19. Player harvesting skill | 15–20 min | 18 | Add progression and corpse processing with single-use yields. |
| 20. Crafter processing | 15–20 min | 18, 19 | Let appropriate NPC crafters process purchased corpses through the same rules. |

Physics work takes several batches and may exceed these estimates. Preserve the distinction between an active physics entity and a settled block entity throughout. A short right-click opens loot; holding interaction starts carrying so the two actions do not conflict. Equipment-bearing monsters expose their remaining inventory and worn gear, and taking an item removes it from the corpse's visible equipment too.

Class-system implementation stays queued for a separate brainstorm with the user after these priorities; do not invent the first class now.
