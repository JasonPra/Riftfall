# Combined skill category and grade icons

Player System's Learned and Learnable lists show one custom pixel-art emblem per
skill, including locked entries. The category artwork and the grade letters share
a single icon. The old framed row badge is removed; skill names keep their native
position and available width. Header and quick-slot grades are unchanged.

| Category | Custom emblem |
| --- | --- |
| Combat | Crossed blades |
| Armor and defensive abilities | Shield |
| Health and vitality | Heart and restoration cross |
| Movement and mobility | Swept wing |
| Gathering and mining | Pick and mineral |
| Environment and survival | Leaf |
| Magic and mana | Crystal focus |
| System upgrades | Cog and luminous core |
| Special abilities | Eye and star |
| Crafting and skill synthesis | Hammer and anvil |

The lower-right overlay contains only the grade's inner letters, using the
original rarity color and a tight dark stroke for contrast. SS, SSS and EX fit
inside the icon without clipping or running into the skill name. Hovering the
combined icon identifies both category and grade. Active/passive labels,
selection, purchase, learning and binding retain their original meaning.

Classification follows Player System's existing category. Skill Synthesis uses
the crafting emblem. Names alone do not override mechanical classification:
Master Craftsman remains Gathering because its effects improve mining.

The original 32px sprites live in
`assets/riftfall/textures/gui/skill_categories.png`, with nearest-neighbor filtering.
`tools/art/skill_icons.py` reproduces this artwork using Pillow. The renderer uses
the atlas directly; it no longer draws vanilla item models for skill categories.
Native panel layout transforms apply to artwork, grade text and hover regions.
The marker range encodes all ten categories and twelve grade states (H–SSS and
EX) independently of native atlas icons and server-supplied shop item previews.
