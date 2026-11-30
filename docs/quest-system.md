# Shared NPC quest framework

The `quest` package does not depend on architects, blueprints, village storage or Association factions. Construction is its first provider, not its base class.

- `QuestChains` stores a definition ID, ordered stages, progress counters and per-actor contributions in a caller-owned compound. Advancing requires the expected current stage.
- `QuestClaims` gives one player or NPC exclusive ownership of a task. Other actors cannot see or accept that reserved task. Completed tasks cannot be reserved again; only the current owner can release an unfinished reservation.
- `QuestRequirement` supports item quantities, usable tool durability and event counters. Providers can implement additional objective types.
- `QuestHandIns` plans the entire delivery against copies, verifies inventory capacity, and commits only if both inventories are unchanged. Incomplete, stale and replayed transfers do not consume items or duplicate goods. Armour and equipment slots are excluded from player material deliveries.
- `QuestProviders` resolves an opaque task locator for a `QuestActor`. A provider owns its backing storage, issuer/range rules, domain actions and task completion. Actors can be players or NPCs with real supplied inventories.
- `QuestRewards` owns one-time redemption receipts. Reward adapters preflight and apply their currency, reputation, items or other rewards; the quest engine does not assume any particular economy or faction.
- `QuestLedger`, its menu and screen are shared inventory-progress interfaces. A ledger can be read away from its issuer, but a provider controls where it can be submitted.

To add a different NPC quest, register a provider ID, return its requirements/progress, and implement submit/release actions using the shared claims, hand-in, chain and reward services. Hunting objectives can use counters without importing construction code. No second quest menu or hand-in transaction implementation is required.

`ConstructionQuestProvider`, `MaterialOrders` and `ArchitectProjects` own the architectural decisions: material categories, foundation orders, blueprint comparison, worksite selection, resource storage, physical building and construction reward policy. Their village save data remains owned by the construction system.

This is the foundation for NPC suppliers competing for jobs. NPC reservations and submissions use the same provider and transaction APIs as players. An autonomous village production, bidding and courier simulation is separate work; this batch does not invent free NPC materials or simulate deliveries from nonexistent inventories.
