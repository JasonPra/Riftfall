# Jail evidence chest and supported interiors

Evidence chests now use a single animated chest renderer and a normal six-row chest menu. The old static model's overlapping lid/band faces are no longer rendered in the world, and the inventory model's corner bands end at the lid seam. Opening/closing uses chest sounds, opener tracking and lid animation.

Only the released prisoner's own items appear in their menu; the sentence lock still applies. Collection slots reject deposits. Partial withdrawals persist with exact item components and untouched evidence metadata. If a confiscation contains more than 54 stacks, remaining stacks are retained for the next opening, with a short reminder when closing. Existing automatic release restitution remains supported.

New jail templates put evidence storage in the side work area, outside the cells and central walkway. A persisted `wall_side` blockstate keeps cell/exit coordinates anchored to the building rather than the chest. Loaded legacy jails can move the original chest to the new spot when the destination is clear (or contains the newly constructed empty replacement). All evidence is copied once, the original is removed, and saved jail addresses redirect to the new location, including for offline prisoners. Open inventories defer migration. Cell positions and town identity remain unchanged in every rotation.

Jail templates contain explicit iron-bar connections, loaded vaults refresh legacy disconnected bars once, and architects notify neighboring connected blocks when placing them. The association's carpet pass now preserves the lower bookshelf blocks beneath its upper shelves.

Native verification: `tools/JailInteriorVerification.java`, temporarily compiled with `-Driftfall.jailInteriorQA=true`, checks generated bars and bookcases, legacy bar refresh, all rotated cell/exit coordinates, migration of real confiscated items, saved address redirection, lock preservation, normal menu slots, lid state, per-player isolation, partial save/load, named item components and 60-stack overflow recovery. Remove the temporary subscriber before release.
