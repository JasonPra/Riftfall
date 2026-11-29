# Association personnel and noticeboards

Association staff use Riftfall's `association_npc` entity rather than villager bodies. New village templates contain a clerk, quartermaster, appraiser and guard. Rift camps retain their native staff/guard counts and hostile patrol rules, using humanoid quartermasters and guards for the friendly residents.

All ordinary villagers migrate on load to `riftfall:village_resident`, retaining professions, trades, inventory, gossip and homes. Wandering traders migrate to `riftfall:wandering_merchant`, retaining their offers, UUID, escorts and despawn behavior. Tagged Association villagers/golems still become Association staff; ordinary iron golems retain their native role. Migration preserves UUID, persistent metadata, names and health fraction. Roles, home locations and cosmetic appearance persist through saves; personnel remain near their home and do not despawn with distance.

## Appearance

Profession-specific outfits have male and female geometry for Association staff and village residents: clerks/librarians, quartermasters, appraisers, guards, peasants, mages, smiths, alchemists, tailors, farmers, fishermen, shepherds, masons, fletchers, leatherworkers, cartographers, clerics and butchers. Village professions choose their clothing automatically.

Garments have articulated model layers: collars, sleeves, turned cuffs, belted tunics, coat/skirt panels, boots and pouches. Role-specific pieces include a clerk's cap and mantle, a mage's robe and hat, an artisan's apron/tool pockets, alchemist's vials, tailor's measuring tape and appraiser's spectacles. Guards wear actual equipped chain/iron armor and carry a sword and shield. Clothing materials have folds, weave, seams, highlights and wear rather than flat color fills.

Skin, eye and hair palettes vary independently and are saved or derived from the persistent UUID. Near-matching hair colors resolve to a contrasting palette. Equipped helmets select a model without outer hair, buns or clothing headwear in both vanilla and Epic Fight rendering. Cosmetic variation does not change combat statistics or job eligibility. Original material atlases can be regenerated with `python tools/generate_association_materials.py` (Pillow required).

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
