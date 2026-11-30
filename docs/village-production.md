# Village production: implementation batches

## Current delivery status

Player-activated region loading is implemented and verified, including distant crop/entity ticking, multiple players, border updates and ticket release. `ConstructionJobQueue` provides saved scheduling policy and crew reservations through `VillageConstructionData.jobBoard`; architect AI and contract adapters use it to pause/resume shared sites and preserve contribution payments. Forestry is now integrated with designated huts, physical stock, finite tools/cargo, replanting and movable five-chunk-radius survey markers; see [forestry.md](forestry.md). Dedicated underground miners are integrated with required lodges, real tools/cargo and physical stockroom deliveries; see [mining.md](mining.md). Mason/quarry production and real miner/fisherman bucket collection are integrated; see [masonry.md](masonry.md). The workshop-integrated cobblestone crusher and gravel sieve are integrated. NPC physical supply delivery is integrated; see [supply-deliveries.md](supply-deliveries.md). Warehouses and courier-first distribution are integrated; see [warehouse-design.md](warehouse-design.md). Meteor salvage follows this batch.

The guard/recruitment and shared sprint batch is documented in [village-guards.md](village-guards.md). Resource production remains separate from that combat batch.

## Order and dependencies

1. Player-activated region loading: saved chunk borders, dynamic growth, ticking worksite annexes and last-player cleanup. A nation can use the same region API later.
2. Construction scheduling: persistent jobs with independent progress, material escrow, scaffolding and contracts. Architects can pause and resume jobs, and each site admits at most two workers. An architect without a workshop must build their own workshop first; production dependencies outrank ordinary civic expansion.
3. Worker premises: each production profession needs a completed, assigned designated structure and its storage. A workstation recruits the profession and requests that structure; it never authorizes production on its own. Architects alone can bootstrap construction without a completed workplace.
4. Shared gathering and forestry: real tools, finite carried inventory, physical transport, stock targets, wages and recoverable path failures. A forestry hut and woodcutter come first.
5. Miners and optional quarry production: underground ore mining supplies incidental cobblestone. A dedicated quarry yard uses an actual vanilla water/lava cobblestone generator, built from supplied materials and staffed by a tool-using worker. Do not request an automatic quarry when miners already meet stone demand.
6. Mason production, demand and delivery: consume real stone through recipes, prioritize outstanding material shortages and fulfill only compatible unclaimed contracts. NPC and player reservations remain exclusive.

## Forestry surveyors

A forester places and owns a physical surveyor marker at a chunk centre. Its forestry radius is five chunks. Searches are incremental and operate only on loaded chunks. Registered worksite annexes can tick with an occupied village so production does not depend on standing beside each worker.

If a construction footprint requires the marker's location, the architect submits a relocation request. The woodcutter retrieves and moves the actual marker; the architect does not move it. The worker looks for a suitable new chunk centre outside construction footprints. If none is available, a land-preparation quest identifies a parcel to clear and prepare with suitable grass/soil. The shared quest provider/claim/receipt system owns acceptance and completion; forestry owns the parcel validation and marker placement.

Only validated natural trees inside the permitted woodland may be felled. Reserve a real sapling before cutting, consume actual tool durability, replant and move real drops to owned storage. Player construction and village structures must remain protected. Worksite movement must not duplicate the marker, carried goods or tree output.

## Production prerequisites

The designated structure is a real prerequisite, not a cosmetic association with a POI. Damage that removes required storage or the functional work area pauses production and creates repair demand. Constructing a workstation inside an unrelated house must not bypass this requirement. Carpenter/material processing and additional worker types can consume the same gathering, storage and job APIs later.

## Verification

Exercise actual server AI and physical inventories as well as pure policy tests: chunk activation, multiple players, disconnects, border changes, crop and entity ticking; job priority/preemption and crew caps; no production before workplace completion; tool wear, real drops, replanting, inventory limits and transport; surveyor relocation/failed-site requests; fluid-generator output and exclusive contract hand-ins. Temporary native verification classes must be removed from release jars.

## Meteor recovery dependency

Record village meteor impact footprints and the original terrain before changes. A staffed, eligible village miner gets a salvage job for actual impact-created ores and blocks; the architect's crater repair job waits for that salvage phase. Repairs restore original ground and managed structures, never recreate mined meteor resources or container contents. Recovery must not treat unrelated player-placed ores as meteor deposits. The meteor adapter depends on implemented miners, impact provenance and the multi-site job scheduler.

## Mason workshop and optional quarry crew

A single designated workplace combines a mason's processing workshop with an attached, actual water/lava cobblestone-generator quarry yard. A dedicated miner remains a separate profession: miners extract underground materials and meteor salvage; masons consume stored inputs through recipes to produce requested stone derivatives, bricks and similar building components.

The mason hires unemployed citizens temporarily as **quarry workers**, not additional masons, when stone demand exceeds timely miner supply. These are overflow jobs: excess stone automatically releases temporary crew, and a permanent profession vacancy takes priority over quarry staffing. Without an employed village miner, retain one quarry worker as the minimum raw-stone supply; additional crew still yield to surplus/permanent jobs. Hires need real tools, physical storage and finite wages, and the yard must be completed before operating. Use high/low stock thresholds to avoid repeatedly hiring and dismissing workers around a single count.

## Deferred design session

The agreed single-storey warehouse with a decorative loft and courier-first distribution is implemented ahead of meteor salvage. Current storage remains physical, workplace-owned stockrooms. Foresters are limited to tree felling and sapling planting; broader forest habitat/undergrowth management is outside their role.

## Blueprint binding and relocation

The revised relocation design keeps the building intact. Sable is a standalone dependency; Create is not required. A building's blueprint bounds define a single bound sub-level, including disconnected decorations. Its central base block is the stable anchor for movement and rotation.

Nearby relocation can lift, translate and rotate the bound building. Long-distance relocation can use a ritual that transfers the same sub-level to a destination anchor. Final placement uses Minecraft's quarter-turn grid rotations. Survey the rotated footprint first; the architect must construct any missing foundation using actual supplied materials before assembly/movement. Refuse an obstructed or unsupported landing without changing blocks or consuming inventories.

Containers remain real, accessible block entities while bound. Onboard NPCs remain in the sub-level, with their previous AI state saved and AI paused throughout transport. Reassembly restores their prior AI and transforms their home/workstation positions around the same base anchor. Persist the binding, occupants and anchor across server restarts. Binding-specific physics/splitting rules must leave unrelated Sable structures alone.

Integration into construction keeps the existing scheduled job and two-architect crew system. Reserve the destination, prepare the foundation, bind the existing building, move it, reassemble, restore the vacated ground, update storage/project references and release old native plot reservations. Moving a workshop must not trigger a duplicate workshop or discard outstanding orders. Architect relocation uses the same queue and crew cap as construction. When civic expansion has no free parcel, the architect may relocate a registered native house only after proving that its vacated footprint makes room for the needed building. The destination is reserved separately from the future civic parcel. Other intact building moves use the same relocation API. Foundation and old-ground repairs consume physical supplies; the movement itself currently has no mana or reagent price. Supplied demolition is still pending.

Separate demolition work can still use supplied architect demolition TNT, constrained to the assigned footprint and with recovered items transferred to physical supply storage only when the complete salvage fits. Without charges, erect the normal free scaffolding and dismantle top down. Preserve the descent route and remove temporary scaffold without drops. This demolition work is separate from intact relocation.

## Contribution settlement and depot deliveries

Orders retain their project identity when an architect is reassigned. Multiple players and NPCs can contribute through separate, exclusively claimed tickets. Value actual delivered materials and tool durability; book cumulative contribution deltas so split forms, repeated pauses and final completion cannot multiply payment. Player contractors receive 90% of the equivalent employee valuation, with cumulative whole-coin rounding. Player payments debit the architect's finite purse. NPC contribution pay and wages debit the Association treasury; unpaid employee amounts remain owed rather than minting coins.

On reassignment, issue a persistent contribution-payment record for already delivered resources and notify the player to return to the named architect. Offline notifications persist. Outstanding forms remain valid and can be submitted at the designated supply chest while the issuer is away, with proximity, unobstructed access, complete quantities and space for the whole transfer. Full storage must disable hand-in and leave the source inventory and ticket unchanged. Delivered goods remain in physical supply stock for subsequent work. Open contract menus stay pinned to the selected project.

## Courier routing for the warehouse batch

Couriers will be the preferred physical carriers for village supply orders and stock redistribution. Workers retain delivery only as a fallback when no courier is available or the courier crew cannot cover a request. Use the same exclusively reserved delivery jobs for both roles, so a shortage cannot trigger duplicate pickups. Couriers need actual source/destination access, finite cargo and destination capacity. Their profession and warehouse design belong to the deferred warehouse design session; delivery groundwork must allow this handoff without creating a second contract system.

## Chunk surface blueprints

Implemented after meteor salvage: each village chunk persists its own surface/ground blueprint, including paths and eight layers beneath natural ground. See `docs/village-public-works.md` for placement fines, workstation/ownership exemptions and verification. Authorized villager/architect terrain and building work updates the blueprint immediately. Unapproved changes, Enderman removals and explosions create physical repair jobs. Registered buildings keep their structure blueprints, and meteor repair remains gated on actual debris salvage. Do not snapshot damaged ground as a new valid target while a pending repair already records the original surface.

## Permanent removal

Permanent demolition uses the same construction scheduler, two-worker crews and scaffolding as building and relocation. Manual salvage uses actual tools and carried inventory; optional supplied Reclamation TNT uses a bounded, capacity-checked recovery transaction. See `docs/permanent-demolition.md` for the operator planning command, protected premises, retirement and native validation.
