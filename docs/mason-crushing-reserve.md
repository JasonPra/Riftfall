# Mason crushing reserve

Optional cobblestone crushing keeps four stacks (256 blocks) for construction. Active courier reservations are subtracted first, so reserved shipments and the construction reserve are both protected. The mason checks again at the physical chest withdrawal after approaching it and fetching a tool. A block already carried to the crusher has already been withdrawn; processing it does not take another block from storage.

This limits crushing, not legitimate construction, crafting or deliveries. Sieve assistants are not recruited solely on the strength of reserved cobblestone.

Verification: native `tools/CrushingReserveVerification.java` checks reserve boundaries, a real 64-block courier reservation and pickup, release, and non-mutating availability checks. The existing sieve fixture retains its original production allowance plus the new protected four stacks.
