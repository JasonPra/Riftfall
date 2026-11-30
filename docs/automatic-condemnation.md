# Automatic village condemnation

Architects periodically compare registered production workplaces with their completed replacements. A duplicate production building, or a vanilla smithing shop superseded by the shared smithing workshop, can be marked for condemnation. A temporary vacancy alone is never evidence that a structure is obsolete. Ordinary homes, the association hall, jail and builders' huts are not treated as obsolete workshops.

The old site must remain unused for 2,400 game ticks. Beds, assigned homes/workstations/meeting points, pending construction, assigned architects' workshops, occupants and player-owned land protect it. Unloaded sites are deferred. If use returns during the grace period, the notice is cleared.

After the grace period, the planner queues the existing shared demolition job without a command. Up to two architects use the normal scaffold, tool, physical salvage, optional supplied Reclamation TNT and ground restoration workflow. Contents remain real salvage; there is no free TNT or alternate task system. Before each destructive step, automatic jobs recheck that the replacement remains intact and the old site remains unused. The replacement must be the same registered plot; moving or replacing it pauses the job for review by the planner's conditions.

Other genuinely obsolete purposes can be added to `VillagePlanner.replacementKind` as their lifecycle rules become available. Unknown mod structures and empty residential buildings are deliberately not guessed to be obsolete.

Verification: four classification regression tests and native `tools/DemolitionVerification.java`, with both `-Driftfall.demolitionQA=true` and `-Driftfall.condemnationQA=true`. The native fixture exercises home protection, the grace period, renewed workstation use, command-free scheduling, two actual architects, physical contents salvage, restored ground and preservation of the replacement building. Temporary native subscribers must be removed before release.
