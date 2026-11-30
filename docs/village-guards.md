# Village guards

Place a **Guard Post** inside a completed Adventurers Association, jailhouse or registered guardhouse. An adult jobless citizen can claim it through the normal workstation system. An exposed post, or one placed under a roof in an unrelated house, does not bypass the headquarters requirement.

The post is a physical armory. Supply a complete set of armor and either a sword/axe plus any shield, or a crossbow plus arrows. Recruitment consumes that actual equipment. Civilian belongings remain in the armory, and the recruit keeps their appearance, name and purse. Each post has one guard seat. A confirmed death frees it for a replacement; unloading a living guard does not.

Melee guards use Epic Fight blocking and stepping, and Riftfall's backstab when a genuine rear opening is available. The **parry skill** requires an offhand shield in `riftfall:guard_parry_shields`, initially the Association Kite Shield. Other shields retain ordinary blocking and remain valid recruitment equipment. Changing the equipped shield updates the default guard skill. This does not change player or vanilla shield rules.

The kite shield has its own layered model, shaded face, durability, crafting recipe and Epic Fight shield capability. Datapacks can approve additional parry shields through the item tag.

Crossbow guards roll away from close threats, consume real arrows, and return to their own post for more when empty. They cannot fire indefinitely without ammunition. Defensive skills spend the same finite NPC stamina used by the rest of combat. Guards abandon uncommitted skill actions against surrendering or jailed players.

All human village NPCs share Epic Fight's run motion. Panic, urgent travel and distant guard pursuit can trigger sprinting; routine movement remains walking. Exhaustion, using an item, casting, sleeping and yielding a doorway suppress sprinting.

## Verification

Native server checks cover normal POI acquisition, no recruitment without equipment or headquarters, preservation of civilian possessions and identity, shield parries, rear-opening backstab execution, dodges, sprint attributes and RUN motion, death vacancies, replacement recruitment, actual ammunition depletion and physical resupply. Shield approval checks also cover switching between approved and ordinary shields without restricting recruitment.
