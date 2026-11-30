# Shared smithing workshop

## Agreed production policy

The weaponsmith profession supplies the blacksmith: smelt miners' ores into ingots and make weapons only against village requests. Armorers likewise have no speculative armor stock target. Toolsmiths maintain about five usable tools of each standard family (pickaxe, axe, shovel, hoe, shears, buckets and flint-and-steel), rather than five of every material tier. Prefer iron for new crafts, substitute stone when iron is unavailable, then wood when stone is unavailable. Shears, buckets and flint-and-steel require their real iron recipes; they have no invented stone/wood variants. Higher-tier tools are request-only.

Actual stock, outgoing reservations, goods in production and reserved incoming deliveries participate in the target calculation. Outstanding requests never grant free materials. The pure `SmithingPolicy` owns this decision separately from recipes and inventories.

## Shared workshop and physical production

One workshop houses the three existing professions. Its larger dedicated, shared multi-bin storage room holds raw ore, fuel, ingots and production supplies. Each profession separately owns its personal finished-goods stock chest for player trade. Courier supply goes to production storage, not into the sale inventory. Storage-room support should be reusable when other workplaces are expanded later.

The completed 21×25 workshop has eight shared 54-slot supply bins (432 slots) and three separate personal sale chests. All five village styles have templates. Recruited smiths request this workplace through the existing architect construction queue; a standalone workstation does not permit automated production.

Workers walk to actual bins, carry finite ingredients to the crafting bench, and use registered recipes with exact item components and crafting remainders. The weaponsmith physically loads a furnace with raw ore and fuel, waits for vanilla smelting, then returns ingots to shared storage. Planning never consumes ingredients. Existing courier reservations are respected at withdrawal. Salaries and completed-work payments use the finite association account.

Out-of-stock, craftable plain weapons, armor and higher-tier tools offer a Request button in the coin trade screen. Explicit player orders retain the chosen item and material even when cheaper substitute tools are already stocked. Queuing a request charges nothing; buying the finished item uses the normal trade transaction. Enchanted offers and unsupported smithing-table upgrades are not silently converted into plain crafted goods. Village supply requests use the existing quest and courier claim system.

Native verification: temporarily compile `tools/SmithingVerification.java` in the matching package and run a fresh server with `-Driftfall.smithQA=true`. The fixture validates the intact template, accessible supply bins, separate empty sale stock, partial-ingredient planning, bootstrap tools, real smelting, five-per-family limits, utility tools, and demand-only weapon/armor/diamond production. Repeat with `-Driftfall.smithResumeQA=true` against the saved QA world to check persisted inventories, exact-material orders and protected workshop iron. The native run produced five of each routine tool and only the requested sword, helmet and diamond pickaxe. Its iron balance reconciled as 64 supplied + 8 smelted − 67 crafted = 5 stored; the resumed explicit iron pickaxe order left 2. Remove temporary QA subscribers before packaging.

## Worker bootstrap

Miners can begin with wooden pickaxes, obtain cobblestone and progress to stone and iron tools. They still require the correct actual tool for each block; exposed ores beyond the current tier are skipped, and an obstruction can request the lowest sufficient upgrade. Higher tools satisfy lower-tier pickaxe requests; wrong lower tiers do not. Supply hand-ins move the actual item with its components once.

Foresters without an axe can use empty hands, with ten times the axe work delay. This preserves existing natural-tree protection, seed reservation, real loot, replanting and finite cargo. They periodically check for a supplied axe rather than returning to storage every swing. Optional HT's TreeChop integration is queued separately so its progressive chopping can replace the fallback when installed.

Native verification: temporarily compile `tools/BootstrapVerification.java` under its matching package and run a fresh flat server with `-Driftfall.bootstrapQA=true`. It checks real tool tiers and exact supply transfers, then actual bare-handed forester AI at a completed forestry hut through physical log delivery and replanting. Remove the temporary subscriber before packaging.

## Queued follow-up batches

After the shared smithing workshop: automatic village condemnation replaces the operator-command requirement for obsolete buildings. The planner needs positive evidence of obsolescence (completed replacement, abandoned/exhausted purpose), must preserve occupied homes/active workshops/jobs, and schedules the existing two-architect demolition/salvage workflow. Do not treat a temporarily absent worker or an empty building alone as obsolescence.

Optional HT's TreeChop integration remains required: use the installed 1.21.1 NeoForge mod's real chopping behavior when present, keep it a soft dependency, preserve protected work areas and actual loot/tool/seed accounting, and test installed/absent behavior. No hard dependency or unrelated Dynamic Trees dependency.

## Iron reserve

The shared supply room retains two stacks (128 iron ingots) across all eight bins combined. The weaponsmith, toolsmith and armorer can consume that stock for their own production. Couriers and other workers, including smiths performing fallback deliveries, can reserve or withdraw only the excess. The allowance is recalculated at pickup; a stale courier reservation cannot drain the live reserve. Ordinary personal sale stock and the central warehouse remain separate.

The blacksmith requests real raw iron when the reserve falls below 128, then refills it through the existing physical furnace and fuel workflow. Reaching the reserve does not conjure items or block productive crafting. Direct player theft still uses the existing stockroom theft/guard rules.

`tools/SmithingReserveVerification.java` runs against the saved smithing QA world with `-Driftfall.smithReserveQA=true`. It verifies a reserve spread across bins, access by all three professions, blocked fallback exports, stale reservation rejection without mutation, exact excess pickup, production consuming three protected ingots, and real smelting restoring the reserve.
