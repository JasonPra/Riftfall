# Village economy and law

## Coin trades and real stock

Residents and wandering merchants trade through a coin ledger using the Player System wallet. Existing profession offers, item components, experience and trade-use limits remain in effect. Base emerald values convert at ten coins per emerald. Current stock changes prices within bounded limits; residents have a finite coin purse and cannot buy goods they cannot afford.

Residents own a hidden physical stock chest beneath a suitable home or indoor workplace floor. Initial stock is granted once. Trades remove actual output items and store actual incoming materials. Working residents can deposit spare gathered materials and craft supported outputs from stocked ingredients. Imported or unsupported goods remain finite until replenished. Wandering merchants retain their travelling stock limits rather than receiving permanent village chests.

The craftable Merchant Stock Chest has 54 slots. Sneak-use it with an empty hand near an eligible resident to bind it, including replacing a destroyed chest. Destroying a chest does not regenerate its contents. Hoppers cannot access its inventory. Deposits and rearrangements are allowed; withdrawals and destructive theft create a local warrant and alert guards.

## Association income and wages

NPC purses remain finite. A village Association reserve starts with a single finite 2,500-coin allocation; it is not reset on reload. Two percent of merchant sale income is transferred from the merchant's proceeds into that reserve, without adding an extra charge to the player's quoted price.

Workers receive two coins for a worked day, paid from available reserve funds. Calendar jumps do not generate a backlog of free wages. Completed construction pays the architect a separate effort-scaled work fee, up to 60 coins. These are transfers from the same reserve, not newly minted daily money. An empty reserve cannot pay wages or fees.

Architect contract rewards use the architect's current purse. A shortfall can remain outstanding or be compensated with available cash and a branch recommendation. See [architect contracts](architect-contracts.md).

## Surrender and sentences

Press the current equipment/utility toggle (F by default) near pursuing guards to offer surrender, even while unarmed. Putting weapons away pauses pursuit for the guard dialogue. Accepting surrender requires an available jail cell; refusing or attacking resumes pursuit. Warrants persist through death and are tracked separately between towns.

Arrest confiscates inventory, armour, combat equipment, Curios and cursor/crafting items into a personal evidence record in the jail vault. Custody applies Mining Fatigue and Weakness and confines the prisoner to their cell. A first sentence lasts half a Minecraft day; repeat convictions increase it, with a cap. Release restores belongings; any overflow remains available from the evidence vault. Pre-existing fatigue and weakness are restored with elapsed sentence time deducted.

Only prisoners can use jail bunks. In a singleplayer world with one connected player, resting accelerates real server ticks within a CPU budget until release or waking. Quest and job clocks therefore advance naturally. This feature is disabled on dedicated servers and when another player joins; it does not merely skip the sun to morning.

## Limits

New civic buildings generate in new chunks. Existing villages can recruit an architect through a reachable drafting table, then fund missing institutions through ledger orders. Existing buildings are not rebuilt in place. The planned Association ingredient buyer, adventurer registration, badges, corpse appraisal and harvesting systems remain future work.

## Doorway right of way

Human residents, Association staff and church priests coordinate when their routes meet at a wooden doorway. One NPC is randomly granted right of way for that encounter; the choice stays fixed rather than being rerolled every tick. The other pauses its route and retreats beside the approach where space permits, keeping the opening clear. It resumes toward its original destination at its original movement speed once the first NPC has crossed, recalculating the path from its waiting position.

The door stays open during the exchange. Removed doors, a missing priority NPC and a short timeout release the wait so stale reservations cannot permanently lock a doorway. Normal resident brain movement pauses only while yielding; ordinary work and navigation resume afterward.
