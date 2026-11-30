# Shared smithing workshop

## Agreed production policy

The weaponsmith profession supplies the blacksmith: smelt miners' ores into ingots and make weapons only against village requests. Armorers likewise have no speculative armor stock target. Toolsmiths maintain about five usable tools of each standard family (pickaxe, axe, shovel, hoe, shears), rather than five of every material tier. Prefer iron for new crafts, substitute stone when iron is unavailable, then wood when stone is unavailable. Shears still require iron because no stone/wood recipe exists. Higher-tier tools are request-only.

Actual stock, outgoing reservations, goods in production and reserved incoming deliveries participate in the target calculation. Outstanding requests never grant free materials. The pure `SmithingPolicy` owns this decision separately from recipes and inventories.

## Storage layout and next implementation batch

One workshop houses the three existing professions. Its larger dedicated, shared multi-bin storage room holds raw ore, fuel, ingots and production supplies. Each profession separately owns its personal finished-goods stock chest for player trade. Courier supply goes to production storage, not into the sale inventory. Storage-room support should be reusable when other workplaces are expanded later.

The next implementation batch connects this policy to the actual shared premises, recipes, furnace, physical material/cargo trips, finite payment and existing delivery/claim system. The policy groundwork alone does not authorize production without that workplace.

## Worker bootstrap

Miners can begin with wooden pickaxes, obtain cobblestone and progress to stone and iron tools. They still require the correct actual tool for each block; exposed ores beyond the current tier are skipped, and an obstruction can request the lowest sufficient upgrade. Higher tools satisfy lower-tier pickaxe requests; wrong lower tiers do not. Supply hand-ins move the actual item with its components once.

Foresters without an axe can use empty hands, with ten times the axe work delay. This preserves existing natural-tree protection, seed reservation, real loot, replanting and finite cargo. They periodically check for a supplied axe rather than returning to storage every swing. Optional HT's TreeChop integration is queued separately so its progressive chopping can replace the fallback when installed.

Native verification: temporarily compile `tools/BootstrapVerification.java` under its matching package and run a fresh flat server with `-Driftfall.bootstrapQA=true`. It checks real tool tiers and exact supply transfers, then actual bare-handed forester AI at a completed forestry hut through physical log delivery and replanting. Remove the temporary subscriber before packaging.

## Queued follow-up batches

After the shared smithing workshop: automatic village condemnation replaces the operator-command requirement for obsolete buildings. The planner needs positive evidence of obsolescence (completed replacement, abandoned/exhausted purpose), must preserve occupied homes/active workshops/jobs, and schedules the existing two-architect demolition/salvage workflow. Do not treat a temporarily absent worker or an empty building alone as obsolescence.

Optional HT's TreeChop integration remains required: use the installed 1.21.1 NeoForge mod's real chopping behavior when present, keep it a soft dependency, preserve protected work areas and actual loot/tool/seed accounting, and test installed/absent behavior. No hard dependency or unrelated Dynamic Trees dependency.
