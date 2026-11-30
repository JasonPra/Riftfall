# Mason workshop and quarry

A mason keeps the vanilla stonecutter profession and needs a registered, intact **mason workshop and quarry yard** before production. The architect requests that combined building as production infrastructure. Its stockroom is physical, owned and finite. It has a cutting bench, an actual furnace and an enclosed cobblestone-generator basin. Water and lava are supplied in real buckets; the blueprint grants neither fluid for free.

The mason reads outstanding construction material needs. Stonecutting, smelting and normal stone/glass crafting follow the installed recipes, including short ingredient chains such as cobblestone → stone → stone bricks and sand → glass → panes. Normal crafting uses the actual shaped/shapeless matrix, produces the recipe output and preserves crafting remainders. Coloured and tinted glass require their actual dyes or other inputs. Inputs are carried from the stockroom to the workstation. Stonecutting produces its recipe's actual output; smelting runs in the real furnace with real fuel and ordinary cooking time. Outputs are carried back. There is no automatic inventory credit, instant furnace simulation or through-wall access. Once the workplace is valid, normal use opens coin trading; sneak-use asks about supply work. Missing raw materials can create ordinary supply tickets.

The quarry uses a conventional water catch pit and lava channel. Workers prepare the pit, carry supplied buckets to it and mine the cobblestone that Minecraft's fluid ticks actually generate. One worker handles setup so the crew does not independently demand duplicate setup buckets. The sources remain protected from natural-fluid collectors. Workers carry finite packs, use actual pickaxes and return outputs to the employer's stockroom. Free resources are not granted when workers are recruited.

## Optional crew

A mason can temporarily employ up to two adult jobless citizens. They keep their underlying profession slot free: quarry work does not permanently lock a profession or reserve another POI. Their displayed role and clothing reflect quarry work while employed.

With a miner present, unresolved stone demand below 96 stored raw-stone blocks can recruit overflow crew. Existing crew remain through the intermediate stock band and leave at 256 blocks, preventing constant hiring and dismissal around one threshold. Without a miner, retain one quarry worker whenever the labour pool permits, even at surplus; that worker waits instead of continuing to mine. Permanent workstation opportunities take priority. Returning workers physically return their carried supplies and equipment before clearing their temporary employment. A full stockroom delays that return without deleting goods. Guard conversion waits until the temporary worker has returned equipment.

Workers' small production payments and daily wages use the existing finite Association treasury. Supply hand-ins reward the Masons Guild and debit the issuer's finite purse. NPC ticket deliveries are a separate integration batch; this facility produces physical stock rather than silently transferring resources between workplaces.

## Bucket collection

Miners with an empty bucket can collect natural lava sources; fishermen with an empty bucket can collect natural water sources. Mining requires the miner's lodge. Fishermen require their normal barrel in a registered or native fishing cottage and accessible owned storage. They retain their existing fishing profession and merchant behaviour; this does not add a complete fish-harvesting job.

Source searches are bounded and only inspect loaded blocks. Both workers approach the source physically, consume one carried empty bucket, use the block's actual bucket-pickup operation and return the filled bucket to their stockroom. Filled stock is capped at four buckets of that fluid. Player-placed/protected sources, village structure footprints and the quarry's own sources are excluded. Collectors cannot reach through walls or fabricate filled buckets. Interrupted trips preserve carried buckets across saves and drop them on death through the common cargo handler.

## Crushing and workshop sieve

The workshop includes a physical crushing anvil and custom timber-frame gravel sieve beside its stonecutter, crafting bench and furnace. The mason carries cobblestone to the anvil and consumes one point of actual pickaxe durability per gravel. Supply requests ask for one usable replacement tool when needed. Existing stone/glass work remains available if a crushing tool is missing.

One temporarily hired assistant carries up to 16 gravel to the sieve, works each unit for 60 game ticks, and returns the sand and traces to physical stock. Each gravel yields one sand. Independent chances per gravel are 2% for an iron nugget, 0.5% for a gold nugget and 0.2% for redstone dust. Reserve output capacity before rolling; full packs do not consume input or reroll rewards. The operator's saved cargo and work progress preserve interrupted work. A sieve has no unattended timer or hidden inventory.

A small reserve of 64 sand supports glass production; direct sand orders can raise that target up to 256. Gravel crushing keeps up to 32 gravel available while there is sand or gravel demand. The assistant uses the existing temporary-employment system, shares real workshop stock, yields to permanent jobs and returns carried goods on layoff. Quarry crew and sieve crew have independent limits (two and one). Association-funded production pay uses the finite treasury. The player's sieve recipe uses planks, string and iron bars; the block drops itself when broken.

## Validation

350 automated tests pass. Native server checks verified actual stone/glass recipes, furnace fuel, two quarry workers, vanilla cobblestone generation, carried buckets and tools, finite wages, surplus layoffs, retaining one worker without a miner, and yielding to permanent professions. Separate real miner-lava and fisherman-water collection trips removed natural sources and returned filled buckets to physical storage. Fishermen reuse the cottage’s existing chest, preserving its contents rather than placing inaccessible storage inside the foundation.

The sieve extension also passed a fresh-world physical loop: 64 cobblestone → 64 gravel → 64 sand, exactly 64 tool durability, and conserved material counts on every tick. Full-pack rejection, saved cargo, rare-output boundaries, workshop/station access and the one-assistant limit were checked before/during the run. A second fresh-world run used 16 cobblestone and 48 existing sand; the final delivery and layoff paid one assistant coin plus four mason coins, debiting exactly five from the finite treasury.

`tools/SieveVerification.java` retains the native test harness. Temporarily copy it into the matching source package, compile development classes and launch an isolated fresh flat server with `-Driftfall.sieveQA=true`; add `-Driftfall.sievePayQA=true` for the final-payment scenario. It validates the supported starting placement and actual route after world initialization, before activating the mason. Remove the temporary source and clean before packaging; this tool must never be included in the release jar.
