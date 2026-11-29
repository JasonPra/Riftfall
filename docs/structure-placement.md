# Land structure placement

Vanilla village houses and town centers use the solid floor columns in the bottom two layers of their templates for terrain checks and foundations. Paths, decorations, roofs and other mods' pool elements are excluded. Candidate buildings are rejected before reserving jigsaw space when they need more than eight blocks of support or more than two blocks of excavation. Vanilla can try another building or orientation at that connection.

Accepted buildings gain foundations beneath their real floor columns. Wooden floors use cobblestone supports; other floors extend their existing material. Foundation placement stays inside the current generation chunk, fills only air, replaceable vegetation or fluid, and stops at existing solid terrain. It does not create unsupported pillars when ground cannot be reached within eight blocks.

Village building sites and the starting footprints of Iron's mountain and pyromancer towers require dry pre-structure terrain. Water, frozen lake surfaces and empty columns are rejected. Towers check every column of their starting footprint, allowing at most eight blocks of downward variation and three blocks of upward variation. These checks read generator noise columns, avoiding neighboring chunk loads and avoiding mistaking the structure's own platform for natural ground. Structures intended for water are not targeted.

Iron's `mountain_tower` and `pyromancer_tower` structure sets also use Minecraft's native exclusion zones around `minecraft:villages`: 12 and 16 chunks respectively. The radius covers their possible piece extents and works independently of generation order. Upstream structure weights, placement salts, spacing and separation remain unchanged. Exclusion uses potential village placement chunks, so towers can be less frequent around village regions even where the village itself fails a biome or terrain check.

The changes affect newly generated structures; existing villages and towers are not rebuilt. Reproduction seed: `6700418029111869324`, location `327 68 195`.
