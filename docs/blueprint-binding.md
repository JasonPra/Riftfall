# Standalone blueprint binding

Sable NeoForge 2.0.6 supplies sub-level storage, rendering, collision and block-entity movement. Its bundled companion API is extracted for compilation; the runtime uses Sable's bundled dependencies. Create is neither required nor installed by this integration.

`BlueprintBinding.bind` selects the existing non-air blocks inside surveyed blueprint bounds and moves them into one Sable sub-level. The base-centre block is the persistent pivot, including for even-sized or negative-coordinate parcels. The binding prevents disconnected blueprint decorations from splitting into separate bodies. The adapter accepts loaded main-world parcels up to 65,536 cells and rejects immovable blocks.

`pose` supports lifted translations and continuous yaw about that base anchor. `ritual` moves to an explicit destination anchor and quarter-turn orientation after landing preflight. `land` uses Sable's block movement API to return the actual block entities to the ordinary world; it does not reproduce inventories from a saved schematic. Inventory edits made during binding remain present. Source and destination parcels must have finished loading both blocks and entities so a move cannot miss citizens still being registered. A landing requires loaded empty clearance, solid dry support under the complete rotated footprint, and no unrelated occupants or sub-levels. A rejected landing leaves the original binding intact.

Onboard mobs are retained in the sub-level's local coordinates. Their previous AI flags and relevant villager memories are saved. Ordinary AI and Riftfall worker tick logic pause while bound. Landing restores prior AI and rotates job, home and meeting positions around the anchor. Physics holding and cohesion apply only to bindings bearing Riftfall's persisted metadata. A force-load ticket keeps the bound plot and its occupants available during the transaction and is released on landing.

The backend is reusable. Architect destination selection, paid foundation preparation, short-range flight choreography, ritual costs/effects, supply-reference rebinding and village plot retirement belong to the construction integration batch. This adapter alone does not make villagers start relocation jobs.

Native verification includes modifying a chest while bound, a private stock chest, an onboard citizen, disconnected blocks, a real server save/restart, quarter-turn reassembly, rotated workstation memory, prior AI restoration, rejected blocked/unsupported landings and repeat-disassembly rejection. Temporary verification subscribers are excluded from release jars.

Client verification also loaded a rotated, suspended platform with an Epic Fight citizen aboard and opened its chest through the ordinary GUI. The GUI displayed the preserved iron and the emeralds inserted while bound.
