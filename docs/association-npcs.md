# Association personnel and noticeboards

Association staff use Riftfall's `association_npc` entity rather than villager bodies. New village templates contain a clerk, quartermaster, appraiser and guard. Rift camps retain their native staff/guard counts and hostile patrol rules, using humanoid quartermasters and guards for the friendly residents.

Only villagers and golems bearing an Association/outpost tag migrate on load. Unrelated villagers and village golems are retained. Migration preserves UUID, persistent metadata, names and health fraction. Roles, home locations and cosmetic appearance persist through saves; personnel remain near their home and do not despawn with distance.

## Appearance

Nine role outfits have male and female geometry: clerk, quartermaster, appraiser, guard, peasant, mage, blacksmith, alchemist and tailor. The latter five provide reusable appearances for future NPC services; they are not new settlements or a replacement of every ordinary villager.

Garments have articulated model layers: collars, sleeves, turned cuffs, belted tunics, coat/skirt panels, boots and pouches. Role-specific pieces include a clerk's cap and mantle, a mage's robe and hat, an artisan's apron/tool pockets, alchemist's vials, tailor's measuring tape and appraiser's spectacles. Guards wear actual equipped chain/iron armor and carry a sword and shield. Clothing materials have folds, weave, seams, highlights and wear rather than flat color fills.

Skin, eye and hair palettes vary independently and are saved and synchronized. Cosmetic variation does not change combat statistics or job eligibility. Original material atlases can be regenerated with `python tools/generate_association_materials.py` (Pillow required).

## Epic Fight

All personnel register the standard biped armature and a humanoid combat patch. The same layered model is transformed into an animated mesh, including articulated elbow/knee weights, rather than rendering an unrelated replacement body. NPCs support hit reactions, damage and synchronized living motions. Guards use Epic Fight weapon attack goals and native weapon colliders against nearby monsters. Other roles currently remain noncombatants; future roles can extend that policy.

## Wall noticeboard

The craftable `association_noticeboard` is a single shallow framed board attached to a solid wall. It faces away from its support, drops when that support is removed, and appears in the Functional Blocks creative tab. Its recipe uses eight planks around paper.

It subclasses Player System's Hunter Board, retaining the installed mod's current quest/shop entry point. Contract proximity recognizes either board; rank/progression requirements and the native shop's hub-only purchasing rule remain intact. Camp and hall layouts provide the supporting wall and replace the old two-block terminal. New templates use the custom board; existing structures are not destructively rebuilt. The board does not implement the planned registration, trading or new contract services by itself.

## Verification

- Unit checks cover every supported appearance's save/sync encoding, stable legacy variation and invalid cosmetic values.
- Native server checks cover role/home/appearance reload, tagged villager/golem migration, untouched ordinary villagers, camp clipping/resident counts, and custom/native/missing-board proximity decisions.
- A separate fresh-world combat run attributes actual sword damage to the new guard, checks civilian damage, and confirms equipped attack timing and exhaustion/rest behavior.
- Client checks bake all 18 outfits, validate finite geometry, UV bounds and biped weights, load all role textures, clear/rebuild generated caches, and exercise the noticeboard with a weapon equipped. The native Contracts controls recognize the new board.
- Temporary verification subscribers are excluded from the release jar.
