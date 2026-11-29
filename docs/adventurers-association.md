# Adventurers Association and stable-rift terrain checks

Player System's inhabited Overworld outposts now generate as one timber-and-stone
Adventurers Association building. This is a single building, not a town or a new
race-based settlement system. The native 17×17 footprint gains a gabled roof,
windows, a broad entrance for iron golems, reception, a carpeted central hall,
lanterns, sleeping alcoves with two real beds, storage, benches and a workshop
with reachable villager workstations. The front sign names the association.

The original two-block Hunter Board remains at `OutpostBuilder.boardPos(base)`
with its native block types, facing and variants. Its original Contracts screen
and progression rules remain intact. Native inhabitants and persistence tags are
retained: the walled variant has two villagers and two golems; the thin variant
keeps its original lower population. Spawn points stay in the unobstructed main
hall and the chunk being generated. Ruined, hostile outposts keep their original
appearance and patrol population.

## Placement

The native planners previously chose locations from a center height. The patch
samples generator noise columns across the full association envelope, or the
stable gate's actual style/rank/rotation-dependent platform plus its approach.
It checks solid support, fluids, obstructed headroom and world-height limits.
Trees cannot serve as foundations. Candidates can rise at most two blocks to
accommodate gentle terrain; invalid candidates are skipped rather than embedded
into a cliff or extended over a deep drop.

The association requires support within one block beneath every sampled column,
including its entrance/eaves. Stable rifts permit at most three blocks of shallow
foundation. Every column must have clear space through the required structure
height. This is stricter than sampling just corners or the center: holes and
cliffs anywhere in the footprint reject the site. Noise columns are cached and
sampled lazily per candidate; planning does not request neighboring live chunks.

Each piece retains its planned elevation across all generated chunks. It no
longer samples a surface height that can include the roof or platform it just
built. Association bounds include the entire roof and clearing envelope.

Stable gate platforms receive shallow solid supports below their actual ground
columns, clipped to the current chunk. Replaceable vegetation in the checked
volume is cleared. Intentionally floating rift shards are not converted into
pillars. These changes apply to world-generated stable gates, not temporary rifts
or player/admin-placed gates with an unrestricted build clip.

## Existing worlds and validation

Explore new chunks to find the new hall and improved placements. Already built
settlements and rifts are not automatically reconstructed; there is no destructive
retrofit pass and no new-world requirement.

Tests cover shallow slopes, cliffs, interior holes, overhangs, water, obstructed
supports and the stricter association slope limit. Platform coverage is checked
against native layout ground cells for every rank, style and horizontal facing.
Native server verification exercises the actual generation planner, clipped hall
construction, preserved terminal states and resident counts, and supported stable
platform columns. Live client checks cover the exterior, interior and the native
terminal interaction. Temporary QA fixtures are excluded from the release jar.
