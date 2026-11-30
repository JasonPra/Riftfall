# Village public works

Every loaded chunk in a saved village border gets a serialized `riftfall:village_surface` chunk attachment. Forestry/mining loading annexes do not become public town land merely because they are loaded. The blueprint records eight layers beneath each natural ground column, including paths, plus actual registered public-building block states and empty spaces. It stores no chest inventory, owner NBT or other block-entity contents. Existing recorded damage supplies the original target when a chunk is first surveyed after an impact.

Architects use ordinary shared repair jobs and real materials to restore changed ground, missing paths and removed structure blocks. Immediate server block-change tracking catches new damage; bounded scanning of loaded village chunks catches discrepancies after loading. Weather, crop/door state updates and ordinary soil ecology do not generate endless work. Existing meteor salvage gates remain in effect, including the last harvested deposit, so mining debris never replaces the original ground blueprint with empty space.

Authorized resident work updates the saved target immediately. That includes architectural construction, roads and Sable assembly/landing. Stale repair entries cannot undo a newer authorized change. The canonical building renovation system remains available for template updates. A safe edge approach lets architects see and fill narrow ordinary crater holes instead of trying to work through the rim.

## Player placement

Successful player placement on public/guild village land queues removal and restoration of the original cell. The normal renovation process drops the removed block's actual loot; a nonempty container must be emptied before replacement. Recruiting workstations are exempt, including actual modded profession POIs. Beds and meeting bells are not recruitment workstations. Removing an exempt workstation does not recreate it forever, and ordinary renovations respect its reserved cell.

Survival players incur a one-coin fine per placement action per affected village. The fine transfers actual Player System coins to that village's finite treasury. An unpaid balance persists and is collected when coins become available; it does not create coins or repeatedly charge an already paid placement. Creative/spectator testing follows existing law exemptions for fines; unauthorized blocks still enter the repair queue. Canceled placements do not incur a fine.

`VillageProperty.registerPlayerLand` is the server-side integration point for future player plots and homes. A provider marks owned cells exempt from fines, removal and repair. This does not claim that a land-ownership system already exists. Unregistered player builds within public borders are subject to removal.

## Verification

`tools/SurfaceVerification.java` is a temporary native development-server harness. Its fixture installs a real village registration, a completed workshop, accessible supplied storage and supported actors before enabling construction. It exercises tracked ground/structure damage, unauthorized placement, real and unpaid fines, workstation retention/removal, future owned-land exemption, authorized road grading and actual paid physical repairs. A second run with `-Driftfall.surfaceQA=true -Driftfall.surfaceReload=true` checks the saved chunk attachment and exemptions without resetting the fixture. Never ship the temporary subscriber in the release jar.
