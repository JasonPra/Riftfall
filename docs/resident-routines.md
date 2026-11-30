# Profession routines and guard shifts

Residents use a dedicated brain configuration. Bell meetings, social wandering,
gossip, villager-to-villager trading and scheduled gift routines are absent. POI
recruitment, profession validation, player trading and danger responses remain.
Idle workers stay within two blocks of their job site; farmer crop and compost
behaviors and custom production/delivery/construction goals retain their work.
Association staff no longer have a general random-stroll goal.

All human residents, association staff, priests and travelling merchants rest at
night (world day time 12000–23999). A rest goal interrupts work without discarding
project state or carried supplies. It reserves a reachable, unoccupied ordinary
bed within 64 blocks, or uses the resident's reserved household bed. Prison bunks
are excluded. NPCs without a bed remain off duty with `RoutineStatus=no_bed`;
this does not create beds or teleport them through walls.

With fewer than four guards, the force works nights and rests by day. At four or
more, the sorted UUID roster splits into balanced day and night shifts, with at
least two guards per shift. A village's loaded guards are counted together;
standalone posts use their local area. Rosters refresh every 200 world ticks.
Patrol/combat tasks retain priority over off-duty rest when danger is present.
Nearby visible monsters, damage or an active combat target interrupt sleep.
Wake-up also runs outside goal evaluation so sleeping animation states cannot
prevent a shift transition. Off-duty NPCs resume rest after the danger clears.

Bed reservations for association staff survive entity saves and are released on
waking or death. Household beds remain reserved to their residents. Rest-path
range is temporary. Epic Fight biped sleeping animations cover the human NPCs.

Validation: automated shift-policy tests cover staffing thresholds, balance,
roster-order stability and world-time boundaries. The native fixture in
`tools/CivicRoutineVerification.java` exercises civilian sleep/wake, both guard
shifts, a lone night guard, emergency wake-up, return to sleep, and absence of a
meeting-point memory. It is a temporary subscriber and must not be packaged.
