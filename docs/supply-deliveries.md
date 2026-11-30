# Physical NPC supply deliveries

Completed production workplaces can supply unclaimed material orders through the same `QuestProviders` used by player ledgers. Construction and worker requests expose supply offers; claims remain authoritative on their existing saved orders. Player-held requests are excluded. Ordinary fallback producers can use their own stockrooms and communal reserves; couriers can use authorized production stock and communal bins. Private merchant/player inventories remain outside courier permissions.

A worker reserves a complete, stocked material order that fits a separate nine-slot delivery pack. The pack does not borrow the worker's equipped tool or a suspended production recipe's inputs. The worker visits its source, atomically takes the listed goods, walks to the destination stockroom, then submits through the existing provider. Only an actual nearby, unobstructed NPC hand-in is accepted. The issuer can be elsewhere. Full destination storage leaves goods carried; no inventory is credited remotely. A worker's completed designated premises are required before taking a new trip.

Orders too large for one pack, equipment requests, and counter/land objectives remain available to players. Missing goods do not cause an NPC reservation. This implementation handles delivery of already stored goods; it does not invent missing materials or add wood processing, a new crafting profession, or a shared warehouse.

An interrupted trip and its actual pack persist on the NPC. After 2,400 game ticks without completion, or if the request becomes invalid, the worker releases its claim and physically returns the goods. A full/destroyed source storage cannot delete the carried goods. Worker death releases the request and drops the actual delivery pack. Source references participate in intact building relocation. Combat/trading can pause delivery, and normal production resumes when the trip ends.

Successful NPC construction deliveries retain the existing cumulative contribution accounting and Association-funded payment. Worker supply deliveries use material-valued contribution pay from the finite Association reserve; player supply pay uses the player contribution valuation and the issuer's finite purse. Completing an order twice cannot transfer inventory or pay twice.

## Courier coverage

The warehouse batch registers real per-request coverage with `DeliveryRouting`. Available couriers with a completed warehouse, reachable stock and capacity take priority. Workers remain fallback when that coverage is unavailable. Both roles now reserve exact source quantities before physical pickup. See [warehouse-design.md](warehouse-design.md) for ownership, stock balancing, material credit and transport pay.

## Native validation

Use an isolated fresh flat development world and temporarily compile `tools/DeliveryVerification.java` in its matching package. Launch with `-Driftfall.deliveryQA=true`; add `-Driftfall.deliveryRecoveryQA=true` for a blocked-route recovery scenario. The fixture establishes intact mason/forester workplaces and owned finite storage, and validates supported worker placement, navigation and exclusive/remote-hand-in rejection before enabling AI. It tracks total materials and coins every tick, tests construction and worker requests, player-held claims, insufficient stock and a full destination that later gains room. Remove the temporary source and clean before packaging.

The live blocked-route recovery check passed: after the recipient was enclosed by a solid wall, the order timed out and released, all carried glass returned to the source, and no payment was made. Both fresh-world runs conserved material and coin totals throughout.
