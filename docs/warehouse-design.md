# Warehouse and couriers

The implemented building is a single-storey, timber-framed warehouse with a decorative rear loft. All operational storage stays on the ground floor. The 25 × 25 parcel includes receiving/dispatch counters, broad storage aisles, two dispatch desks, a covered loading yard and 17 actual 54-slot stock chests (one receiving bin plus 16 reserve bins). Five village-style templates share the functional layout. The loft has scenery rather than working storage or housing.

## Getting a warehouse

Craft a **Courier Dispatch Desk** from planks, paper and an ink sac, and place it in an existing village. An adult jobless citizen can claim the workstation through the ordinary profession/POI system. A courier without a completed warehouse requests one through the architect's production-building queue. Architects still need their own hut first, and construct the warehouse using actual supplied materials, ordinary construction jobs and scaffolding. Existing workstation relocation can move the desk into the project. The completed building has space for two recruited couriers.

A desk alone does not authorize courier work. A missing workstation, broken required structure, missing bin or conflicting bin ownership prevents new dispatch. Couriers use the existing human resident/Epic Fight support, including shared sprint and door handling. Their male/female models use the established regional/seasonal clothing variations, a distinct shaded tunic, modelled shoulder strap and satchel. Their profession becomes experienced after a successful delivery.

## Physical stock and permissions

Communal bins start empty. A stable village warehouse owner protects them through the existing theft/jail rules even if one courier dies. Players can deposit actual goods at receiving; these are reserve deposits, not a substitute for handing in an already claimed player ledger. Withdrawing protected stock still follows the ordinary theft rules.

Private merchant stockrooms remain separate. Couriers can use completed, assigned production stockrooms and the village's actual warehouse bins. They do not gain general access to every merchant or player chest. Production workplaces retain working inputs: a spare tool/bucket, eight coal/charcoal, and 32 units of relevant raw stone/sand/gravel/logs/saplings when another carrier picks up from them. Normal owner-operated fallback supply remains available.

The courier reserves both the existing quest and exact source quantities, then walks to the source and takes the real goods. Source reservations are saved metadata against the physical bin, not a hidden inventory. Several couriers cannot reserve the same units. Carried stacks preserve their components. Orders and reservations time out safely; a failed delivery releases its request and returns goods physically. Death drops carried inventory rather than refunding or recreating it. Building relocation transforms source/destination and quantity-reservation references while preserving the bins themselves.

## Dispatch and redistribution

Courier coverage is checked per request, including workload, available stock and routes. Idle, eligible couriers take priority; production workers provide fallback when courier coverage is unavailable, including when the whole courier crew is busy. Already claimed player orders stay with the player. The delivery engine and shared provider/claim/receipt contracts are the same ones used by ordinary worker supply.

Dispatch order is replacement tools, explicit worker shortages/fuel, construction supply, workplace minimum-stock replenishment, then surplus collection. Masons can receive coal, cobblestone and sand from communal reserves; miners can receive empty buckets. Additional explicit worker supply requests use their normal providers. Surplus collection starts above 128 units of an item and moves batches of up to 64 into real available warehouse space. Opposite high/low thresholds avoid constant stock shuffling. Internal redistribution is represented by saved, exclusively claimed warehouse-transfer tasks.

Each trip uses a nine-slot pack and one physical source container for a complete order. Orders needing several source containers or exceeding pack capacity remain unclaimed. Searches use loaded local stock and bounded routes; the warehouse does not introduce remote inventory withdrawals or teleport transport.

## Finite economy

The supplying worker receives material contribution credit for a direct external delivery, or once when its surplus enters Association reserves. A courier receives one transport coin for a completed trip plus the existing small daily employee salary. Using already funded communal reserves does not award the material value again. Supplier credit persists if its chunk unloads; the finite treasury pays when the worker is available, with the existing unpaid-work mechanism if funds are insufficient. Player receipts and contribution records retain their original project identity through reassignment.

## Validation

The native harness is retained in `tools/WarehouseVerification.java`; temporarily compile it in its matching package and launch a fresh flat development server with `-Driftfall.warehouseQA=true`. It establishes supported starting positions and actual routes before enabling delivery. Checks cover initially empty protected bins, rejection of incomplete premises, duplicate source-quantity reservations, courier priority, a controlled both-couriers-busy fallback, player-claim protection, material-owner/transport pay separation, real surplus collection and fuel redistribution. Material and coin totals are checked throughout. Remove the temporary subscriber source and clean before packaging.
