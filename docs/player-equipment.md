# Player equipment and rolls

Players have four Curios equipment slots: primary right/left hand and secondary right/left hand. Open Equipment from the action wheel to manage them. F (the configurable vanilla offhand binding) draws or holsters both hands. R (the configurable Epic Fight mode binding) selects the other pair. Switching is refused during an action or item use. Epic Fight combat mode stays enabled.

First person shows the active pair while idle and uses Epic Fight's animated rendering during attacks. The reserve pair is never rendered.

With hands holstered, the hotbar supplies tools and consumables. Tools still mine normally, but utility mode cannot perform entity melee attacks. Draw an empty equipment pair to fight unarmed. Weapons and shields belong in equipment or backpack slots; tools can remain in the hotbar. Existing hotbar weapons move into available equipment/backpack space. If necessary, utility items move from the backpack into free hotbar space; unavoidable overflow drops at the player's feet. Weapon pickups stay on the ground if the backpack is full.

Equipment load counts worn armor, declared accessory weight, and all four equipped hand slots, including the reserve pair. Backpack and hotbar contents contribute nothing. Armor uses Epic Fight's declared weights. Weapons without declared weights use category weights: dagger 2, bow 5, sword/pickaxe 6, axe/crossbow 7, shield/trident/longsword 8, spear/tachi 9, greatsword 12. Totems weigh 2; shovel/hoe 4. Status displays load and the resulting roll tier beside Luck.

| Load | Tier | Playback speed | Travel distance | Extra stamina multiplier | Invulnerability window |
| --- | --- | --- | --- | --- | --- |
| 0–20 | Light | 100% | 100% | 1.00 | 0.10–0.40 seconds |
| >20–40 | Medium | 85% | 90% | 1.15 | 0.12–0.32 seconds |
| >40 | Heavy | 60% | 70% | 1.35 | 0.16–0.26 seconds |

Windows are measured in real playback time within the roll clip; animation linking can precede the clip. Epic Fight's normal damage-source exceptions still apply. Stamina multiplies the native weight-adjusted roll cost, without adding the weight penalty twice. Load is captured at roll start so changing equipment cannot lengthen its invulnerability window. These rules apply to forward/backward Roll, not Step; webbing still prevents dodge activation and movement.

Right-clicking blocks still follows vanilla block interaction while a weapon is drawn, including doors, containers, and modded terminals. Epic Fight's guard-related input cancellation is bypassed for block use; attacks, mining input and guarding in the air keep their normal handlers.
