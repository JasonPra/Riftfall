# Association personnel and noticeboards

Association staff use Riftfall's `association_npc` entity rather than villager bodies. New village templates contain a clerk, quartermaster, appraiser and guard. Rift camps retain their native staff/guard counts and hostile patrol rules, using humanoid quartermasters and guards for the friendly residents.

All ordinary villagers migrate on load to `riftfall:village_resident`, retaining professions, trades, inventory, gossip and homes. Wandering traders migrate to `riftfall:wandering_merchant`, retaining their offers, UUID, escorts and despawn behavior. Tagged Association villagers/golems still become Association staff; ordinary iron golems retain their native role. Migration preserves UUID, persistent metadata, names and health fraction. Roles, home locations and cosmetic appearance persist through saves; personnel remain near their home and do not despawn with distance.

## Appearance

Profession-specific outfits have male and female geometry for Association staff and village residents: clerks/librarians, quartermasters, appraisers, guards, peasants, mages, smiths, alchemists, tailors, farmers, fishermen, shepherds, masons, fletchers, leatherworkers, cartographers, clerics butchers and architects. Village professions choose their clothing automatically.

Garments have articulated model layers: collars, sleeves, turned cuffs, belted tunics, coat/skirt panels, boots and pouches. Role-specific pieces include a clerk's cap and mantle, a mage's robe and hat, an artisan's apron/tool pockets, alchemist's vials, tailor's measuring tape and appraiser's spectacles. Guards wear actual equipped chain/iron armor and carry a sword and shield. Clothing materials have folds, weave, seams, highlights and wear rather than flat color fills.

New residents and staff draw skin and eye palettes from regional population weights. Every skin tone and eye colour remains possible in every region; colder and sunnier regions have different average distributions, with a weaker bias for eye colour. These are worldbuilding probabilities, not appearance restrictions. Saved appearances remain stable when NPCs travel. Hair varies separately. Near-matching hair colors resolve to a contrasting palette. Equipped helmets select a model without outer hair, buns or clothing headwear in both vanilla and Epic Fight rendering. Cosmetic variation does not change combat statistics or job eligibility. Original material atlases can be regenerated with `python tools/generate_association_materials.py` (Pillow required).

Clothing has four profession-preserving cuts: standard, arid sun coverage with head wraps, humid-region lighter clothing, and insulated winter layers. Village culture and staff home biomes select regional styles; Tempest Almanac’s actual season selects winter layers in suitable climates. The optional season integration also follows Tempest’s Serene Seasons bridge when available. Equipment helmets suppress hair and cloth headwear. Male/female, role, helmet and regional combinations produce 304 Epic Fight mesh variants.

Architects use the native profession/workstation system through a custom drafting-table POI. They can begin without a hut, accepting ledger supplies in persistent village escrow, and move supplies into the physical workshop chest after construction. They place blocks incrementally, consume materials and tool durability, pause when supplies run out, and save project progress. The workshop-to-Association chain takes priority over later jail construction. This is a construction foundation, not a complete autonomous production chain.

## Epic Fight

Association staff, residents and wandering merchants register the standard biped armature and a humanoid combat patch. The same layered model is transformed into an animated mesh, including articulated elbow/knee weights, rather than rendering an unrelated replacement body. NPCs support hit reactions, damage and synchronized living motions. Guards use Epic Fight weapon attack goals and native weapon colliders against nearby monsters. Other roles currently remain noncombatants; future roles can extend that policy.

## Wall noticeboard

The craftable `association_noticeboard` is a single shallow framed board attached to a solid wall. It faces away from its support, drops when that support is removed, and appears in the Functional Blocks creative tab. Its recipe uses eight planks around paper.

It subclasses Player System's Hunter Board, retaining the installed mod's current quest/shop entry point. Contract proximity recognizes either board; rank/progression requirements and the native shop's hub-only purchasing rule remain intact. Camp and hall layouts provide the supporting wall and replace the old two-block terminal. New templates use the custom board; existing structures are not destructively rebuilt. The board does not implement the planned registration, trading or new contract services by itself.

## Verification

- Unit checks cover every supported appearance's save/sync encoding, stable legacy variation and invalid cosmetic values.
- Native server checks cover role/home/appearance reload, tagged villager/golem migration, world-wide resident conversion, camp clipping/resident counts, and custom/native/missing-board proximity decisions.
- A separate fresh-world combat run attributes actual sword damage to the new guard, checks civilian damage, and confirms equipped attack timing and exhaustion/rest behavior.
- Client checks bake all profession/gender/helmet combinations, validate finite geometry, UV bounds and biped weights, load all role textures, clear/rebuild generated caches, and exercise the noticeboard with a weapon equipped. The native Contracts controls recognize the new board.
- Temporary verification subscribers are excluded from the release jar.

## Lime plaster and hall interior

`riftfall:lime_plaster` replaces calcite as the hall's timber-frame infill in all village styles. It has its own lightly troweled texture, building-tab item, drops and a recipe: calcite plus a clay ball makes four plaster blocks.

New hall templates have a public reception/waiting room, timber seating and tables, an enclosed stone hearth, a separate appraisal room, a staff room and a quartermaster counter. Clear routes connect the entrance, noticeboards and service doors. Existing halls are not automatically rebuilt; NPC conversion and helmet fixes apply when their entities load.
