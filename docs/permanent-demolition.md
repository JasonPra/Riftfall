# Permanent architectural demolition

Permanent removal uses an ordinary shared construction job with a `Demolition` phase record. The same scheduler, priorities, persistent progress, opposite-side two-architect crews and free temporary scaffolding apply. It does not replace Sable relocation: relocation moves an intact building and its inventories; demolition reclaims a building that is no longer wanted.

Architects build exterior access, dismantle from the top down through the foundation, return salvage to their actual supply room, remove the temporary frame and repair the ground with supplied dirt. Manual workers equip an actual supplied tool, consume durability and carry a finite eight-stack load plus that tool. Container contents are removed in real trips before their container is dismantled. Death drops carried goods and the tool. Missing tools, access or storage space pause the job.

## Reclamation TNT

`riftfall:demolition_tnt` is available in Creative under Functional Blocks, or with `/give`. Put it in the architect's actual supply chest. There is deliberately no crafting recipe yet; future NPC manufacture can supply the same item.

This is an architect-operated salvage charge rather than player-ignited vanilla TNT. A short smoke fuse precedes a bounded blast inside the selected building. It reclaims at most 32 nearby blocks per charge, respects the worker's side when there are two architects, and does not damage entities or neighbouring buildings. Actual block loot and container contents go directly into the supply room, as requested for this item. Embedded container-item contents are not copied a second time. The charge is consumed only when the entire recovery fits. Full storage leaves both the charge and world unchanged. Without a supplied charge, or when an occupied blast area prevents safe use, ordinary manual work continues.

## Requesting removal

The server API is `Demolition.request(architect, buildingKey)`. Until civic governance has its own player-facing planning interface, operators can use:

```
/riftfall demolish <architect entity or UUID> <x> <y> <z>
```

The coordinates select a registered building. This requires permission level 2; an ordinary citizen cannot order arbitrary public buildings destroyed. The architect needs its completed workshop. Active assigned workshops and jailhouses/escrow are protected; an active conflicting project, pending meteor salvage, private player land, fluids, immovable blocks or unsupported custom block entities also prevent scheduling. Custom storage without a supported inventory interface must be cleared manually rather than risk losing its contents.

Completion retires the source native plot and removes its building/request records, clears obsolete workstation/home memories, and adopts the repaired public parcel as the new chunk blueprint. Existing damage records or the original village structure reference cannot recreate the retired building. Shared material contracts and contribution payment handling remain available during ground repair.

## Verification

`tools/DemolitionVerification.java` temporarily runs two actual architects with completed workshops and real supplies. It verifies manual removal without TNT, both crew contributions, scaffold access, physical salvage/container delivery, ground restoration, supplied-charge use, a deliberately full storage room that cannot consume or partially detonate a charge, an unchanged neighbouring block, exact contents and retirement without a rebuild loop. Remove the temporary source before clean release packaging.
