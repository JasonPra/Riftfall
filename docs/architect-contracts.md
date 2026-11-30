# Architects, material ledgers and village works

## Recruitment

Existing villages no longer receive a builder's hut or new architect automatically. Craft an Architect's Drafting Table from paper, ink and planks, and place it in the village where an unemployed adult citizen can reach it. The table is a registered vanilla profession POI with one job ticket. A jobless citizen can acquire the architect profession through vanilla's job-site system; nitwits and children cannot take that profession.

Speak to the architect to begin village works. Existing custom Association architects remain supported. Newly generated builder's huts contain the proper drafting table and a humanoid resident with the architect profession.

## The construction chain

If the village lacks a workshop, its first project is the builder's hut. Completing that building advances the same chain to a missing Association hall. The hut and hall are both built one paid-for block at a time. There is no runtime `placeInWorld` shortcut and no free starting stock or tools.

The project has category-specific ledger orders: carpentry, masonry/earthworks, metalwork, furnishings and tools. Foundation materials are separate from later construction. Each ledger records exact finished building materials, not a succession of one-stack fetch quests. Oversized categories are split only to keep a whole receipt carryable in an ordinary player inventory.

Claim an order at the architect. Its scroll updates against the holder's inventory, including whether a suitable replacement tool is available. A complete hand-in consumes only that order's listed materials. Tool orders request one mining or digging tool with at least 33 remaining durability; another order appears when stocked tool durability drops to 32 or less. Tools are not requested as an up-front project-wide durability budget. Existing unfinished durability orders migrate to one-tool requests with one active request at a time, retaining the first claim. Incomplete orders take nothing. Supplies can arrive in any order; delivered foundation supplies and tools start construction automatically. The architect pauses when the next required material is absent and resumes after another suitable order arrives.

Claims persist across saves. A player or NPC reservation excludes every other actor from that task. Lost ledgers can be replaced by their owner; copies cannot redeem a completed order. A holder can release an unfinished order through its ledger. NPC supplier APIs use actual inventories and the same exclusive claims/atomic transactions; autonomous production and delivery AI remain future consumers of the framework.

## Completion, rewards and reputation

The final stage is to return to the architect. Player contributors have separate saved claims; accepting a chain without contributing does not mint a reward. Coins and reputation are awarded on conversation/collection, once only.

Rewards grow more than linearly with the value and quantity of supplied materials, with a bounded reputation bonus. Architects Guild reputation improves with effort. Work benefiting an Association hall gives a larger gain with the parent Adventurers Association. Hunting and Appraisal & Supply are independent branches with their own standings and recommendation rewards.

Payouts use the NPC's finite purse. If it is short, the player can leave the claim outstanding or take available coins plus a recipient-bound recommendation for another branch. The recommendation is a single-use reputation award, not a second coin payout.

## Renovations and damage

Architects compare their managed civic buildings to the current templates. Changed or missing blocks can create renovation projects, and material shortages create ledger orders. Native village civic pieces and saved architect-built buildings retain their locations and rotations. Updates do not arbitrarily identify unrelated player buildings as blueprints.

Door opening, chest occupancy, lighting and neighbour-derived connection properties do not create endless false renovations. Sign text updates are checked. Compatible block entities keep their inventories; a filled container that would be removed or changed pauses work until emptied. Expansion will not overwrite a non-natural obstruction outside the old footprint.

Village explosions record the actual original building, road and ground blocks before destruction. Repair work restores those blocks using supplied materials; it does not restore copied container contents. A player is responsible when the explosion has their ownership, they ignited the creeper, or the creeper was pursuing them. Merely being nearby does not create guilt. Attributed public-property damage creates a warrant and reputation loss; unattributed damage can still generate repair work.

Melee and crossbow guards patrol loaded native village streets. Melee guards reject creeper targets. Crossbow guards engage from range and retreat when creepers are close. Existing villages with multiple loaded guards can assign a ranged guard. Both guard roles participate in theft response and surrender.

## Workstation ownership and relocation

Unused architects follow the normal workstation lifecycle: they claim a reachable replacement drafting table or return to being jobless when their table is removed. A completed trade or an accepted/supplied construction project locks the profession. Project and quest records are never cleared by workstation loss.

Construction can reuse a resident's claimed workstation when the blueprint calls for the same workstation block. This is shared by profession types, including drafting tables, composters and barrels; it does not add new farm-building blueprints. The architect fetches the actual block, stores its contents and functional state in persistent project cargo, then installs it at the blueprint location. Blueprint orientation is retained; functional properties such as a full composter or a lectern holding a book are preserved. The destination POI ticket is reserved before its owner is rebound. The owner keeps the profession during transit and receives the new job-site claim. That block is excluded from material orders. Existing outstanding orders are discounted without replacing their claim identifiers. A drafting table placed after the project was planned can also be claimed and added to the relocation plan; it does not need to be handed in again. Supplied, accepted projects resume automatically when that table completes their requirements.

Construction work receives every required AI tick, independent of the resident’s entity ID. Drafting tables are treated as obstacles during navigation, so the architect walks around the tabletop rather than trying to pass through its legs. During construction, residents use a door-opening goal alongside their work goal because the normal villager brain is paused. They can open and close wooden doors on both outbound and return trips.

If the carrier dies, each carried workstation drops once as an item, including container contents. The associated owner loses an unlocked job, while a trained or committed owner retains their profession. A replacement order covers the lost construction material. Transfer records outlive the project until an unloaded owner can acknowledge the new or lost job site.

Releasing a contract removes matching ledger items from the player's inventory only after the provider accepts the release. Other contracts and failed releases are unaffected. A completed, previously released or otherwise stale ledger can also be discarded with its Release button without changing quest state.

## Temporary scaffold access

Architects erect a temporary frame outside the blueprint, adding stepped access and working decks in lifts as construction reaches higher layers. Placement uses reachable standing positions and vertical reach; high blocks cannot be placed from ground level across the whole building. Scaffolding is the sole free construction block: it has no item form or loot drops, needs no bamboo or material ledger, and is removed after construction rather than converted into stock. Permanent structure materials still come from project supplies.

The frame records only its own placed blocks and preserves the original natural ground state beneath them. It will not overwrite buildings, containers or water to make room. Completion includes dismantling the frame; changed blocks belonging to someone else are left alone. Partial scaffold progress persists with the project.

## Perimeter work and two-person crews

A solo architect builds each horizontal layer in clockwise rings from the outside inward before moving higher. A two-person crew divides the blueprint into opposite halves and works across each half in the original row order. Both finish the current layer before starting the next. Up to two architects can join the village's shared project; each needs their own profession/workstation. Additional architects do not consume materials or compete for that build.

Every blueprint block has saved completion state shared by the crew. Existing cursor-based projects migrate their completed prefix, and changing crew size does not reset construction or material orders. Both workers use the same escrow; each successful placement consumes one material and one tool use. The completion wage budget is shared in proportion to actual work rather than paid twice. A surviving assistant takes over a lost lead; an unloaded worker retains their crew seat, while the loaded worker can continue alone.
