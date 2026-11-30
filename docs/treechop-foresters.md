# Optional HT's TreeChop forestry

Riftfall detects HT's TreeChop through its IMC API when installed (tested with NeoForge 1.21.1 TreeChop 0.19.3). The integration is optional and the jar is not bundled. Without the mod, foresters retain the existing bounded felling operation.

With TreeChop, each work action applies a real progressive chop. The mod's chop counts and chopped-log block entities determine when the tree is ready to fall. Its felling implementation harvests the logs with real loot, and the forester collects those drops into finite carried inventory. The final target block is harvested with the same loot context, matching TreeChop's normal caller contract. Leaves retain natural decay rather than extending the operation outside the approved log footprint.

Foresters revalidate the natural tree, approved work area, protected structures, exact log footprint, actual tool, seed and cargo space before acting. TreeChop's detected log set and every chop target must match the approved footprint. Existing chopped logs are recognized through their stored original block state so partially chopped trees can be found again. Block entities belonging to other blocks remain protected.

Axe chops have a 20-tick work interval; bare-hand chops take 200 ticks. Actual axes lose durability per chop. A real sapling is consumed only after successful felling and replanted at the root. Overflow from modded loot remains as real item entities reserved for that forester, rather than being deleted or added to an unlimited inventory. Pickup and stockroom delivery remain physical.

Verification: temporarily compile `tools/TreeChopVerification.java` in its matching package. Run a fresh world with `-Driftfall.treechopQA=true`, first without TreeChop, then with the optional jar and `-Driftfall.expectTreeChop=true`. The fixture establishes supported ground and a route before enabling AI, rejects a full-cargo chop, then checks actual hand/axe work, chopped-log progress when installed, exact output from two trees, seed replanting and real axe wear. Remove the QA subscriber before packaging.

Both native modes passed: two trees produced exactly 16 logs and both roots were replanted. Installed TreeChop showed actual progressive chopped-log states and six points of axe wear; absent-mode fallback used eight points. The test also exposed the old forester navigation target inside a solid trunk. Foresters now use the shared supported, visible access points for nearby trunks/storage, retaining waypoints for distant forest trips.
