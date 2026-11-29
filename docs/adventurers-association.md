# Adventurers Association and rift camps

There are two settlement structures:

- Small fortified camps beside some permanent Overworld rifts, retaining Player System's native rank-dependent chance and population. Camps have a palisade, sleeping shelter with two real beds, supplies, a campfire and the existing Hunter Board/shop terminal.
- Larger timber-and-stone Adventurers Association halls integrated into inhabited vanilla villages. Plains, desert, savanna, taiga and snowy styles use local materials. Halls include reception, sleeping quarters, a workshop and a back-room appraisal/receiving counter reserved for future services.

Village halls are alternative native village centers, selected for roughly one third of eligible starts when their complete footprint passes terrain checks. A bell in the public plaza provides the meeting point, and three outward street connectors let the native road and house generator grow the rest of the village around it. Unsupported sites retain the original village center. This creates at most one Association per village while preserving village variety.

A custom wall-mounted Association noticeboard replaces the original two-block terminal in new structures. Existing Contracts and shop behavior, including the native proximity and grade checks, remain available. Registration, badges, expanded NPC contracts, material trading and corpse appraisal are planned in [the roadmap](roadmap.md); their physical spaces do not imply those gameplay services are implemented.

## Placement

Rift camps search several nearby positions in all four directions after the native settlement chance succeeds. Their full footprint must have dry solid support within three blocks and enough clear headroom. The planner accommodates shallow slopes without accepting deep holes, water or cliffs. This replaces the previous single-position, one-block foundation check that rejected every settlement in the reported seed scan.

Stable rift platforms retain their rank/style/rotation-dependent terrain checks and shallow supports. Noise-column checks do not force neighboring chunks to load. Pieces retain their planned elevation while individual chunks generate, preventing later height checks from treating an already-built roof as ground.

Village halls use the existing village building terrain and foundation checks. Foundations and construction respect chunk clipping. They are native template pieces and retain their references across saving and loading.

## Existing worlds

These changes affect new generation. Existing buildings are not reconstructed, and a new world is not required. Explore new chunks to find the new structures.

## Delivery and future work

See [the ordered batches](roadmap.md#delivery-order-and-small-implementation-batches) for registration, grade-linked adventurer badges, hunting jobs, curated ingredient purchases and the corpse system. Rotten flesh is excluded from the proposed material buyer; useful monster bones remain eligible for future crafting.

## Verification for this batch

- The reported seed `6700418029111869324`: 64 candidate locations produced 26 valid rifts and 15 camps, compared with zero camps under the previous checks.
- Native flat-world generation across five village styles: ten Association centers with connecting streets, with no duplicate halls per village.
- Native clipped camp construction: expected blocks, preserved Hunter Board, two quartermasters/two humanoid guards in the walled variant, and supported stable-rift platform columns.
- All five templates contain a bell, three matching street connectors, two beds, custom staff and the wall-mounted noticeboard.

Custom player-shaped staff and the wall-mounted noticeboard are implemented; details are in [Association NPCs](association-npcs.md). Registration, new contracts and trading remain separate planned gameplay batches.
