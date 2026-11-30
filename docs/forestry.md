# Foresters

Craft a Forester’s Workbench and place it in a village so an adult jobless citizen can claim the profession. A workstation alone does not permit harvesting: the village architect requests a **forester’s hut** after their own workshop. Construction uses the existing material ledgers, real building resources and block-by-block construction. Five regional hut blueprints provide a covered sorting workshop, tool bench, stockroom, barrels and an outdoor log rack.

The hut’s physical stockroom must contain an axe, suitable saplings and a Forestry Survey Marker. There is no free opening production inventory. The worker takes supplies from that stockroom, carries a finite nine-slot pack (including the equipped tool), fells small single-trunk natural trees, replants and physically returns the logs. Tool wear and block drops are real. A missing seed, inadequate tool, full pack or full stockroom prevents that operation. A missing structural block, work area or stockroom pauses production; decorative lighting and pots do not define workplace eligibility.

The worker places a physical marker at a suitable **chunk centre**. Its permitted woodland spans five chunks in every direction. Searches run incrementally over loaded columns, rather than scanning the entire volume in one tick. An occupied village can tick that 121-chunk worksite annex through the existing region-loading system. Travel uses short navigation stages for distant destinations and retries blocked routes without teleporting. Foresters work during the day and stop when their stockroom holds 256 logs.

Player-placed blocks recorded by the protection system, village structure pieces, registered buildings and active construction footprints are excluded. Large or ambiguous connected trunks are left alone. The initial tree set is oak, birch, spruce, acacia, jungle and cherry; dark-oak/mangrove and large multi-trunk harvesting need separate support.

An architect whose planned footprint contains a survey marker requests relocation and waits. The forester physically retrieves and moves it, preserving the same marker rather than creating one. If there is no suitable loaded parcel, a shared ledger quest identifies a chunk-centred 3×3 level soil parcel to prepare. Supply requests use the shared quest claim, ledger, exact hand-in and release services; replacement axe orders require a usable axe, rather than accepting worn-out tools. Claims remain exclusive to one player or NPC. The worker’s finite purse funds small supply rewards with Forestry guild reputation; direct stockroom deposits close satisfied requests without fabricating a reward.

Worker cargo drops on death. A marker being carried also drops once; a replacement worker can reclaim the workplace’s physical stock. There is no cargo or equipment duplication from the rendered tool.

## Validation

Policy tests cover negative-coordinate survey bounds and complete bounded column traversal. Native server verification exercises real AI tool collection, felling/replanting, durability, stockroom deposits, physical marker placement and relocation, 121-chunk annex registration, naked/damaged workplace gates, full cargo, missing seeds, protected structures, death drops and exclusive claims. Tool hand-in verification rejects wrong and worn-out tools and rejects a second commit. Release builds exclude temporary verification subscribers.

## Separate pending work

The multi-site construction scheduler and dedicated miners are implemented in separate batches. The combined mason/quarry workplace, NPC contract deliveries and meteor recovery remain separate pending batches. Foresters do not imply those systems are complete. The architect requests the hut through the shared preemptible construction queue.
