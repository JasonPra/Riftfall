# Church priests

Iron's Spells 'n Spellbooks priests are migrated to `riftfall:church_priest`, a subclass of the original `PriestEntity`. UUID, health, name, home, anger, offers, saved spell data and native support/combat goals are retained. Existing saved priests and new priest-house spawns follow the same migration path; the human replacement is not converted a second time.

Priests use the shaded, layered male/female cleric outfits, regional appearance distribution and seasonal clothing. They have the standard Epic Fight biped armature, collisions, damage reactions and visible casting/potion motions. The native priest robe items retain their stats and remain equipped; their visual robe layer is represented by our cleric outfit on priests, avoiding a failed GeckoLib armor conversion. Other armor and player-worn priest robes are unaffected. The village-allies tag includes our residents, guards, merchants and priests, so native healing goals recognize them. Structure-spawn home discovery is preserved across migration. The patch does not install infantry AI or replace Iron's casting goals. Their death loot references Iron's original priest loot table.

Native merchant interactions open the System coin ledger. The original offers and restock behavior are retained, emerald costs settle against System coins, and the priest has the same finite merchant purse as other coin merchants. Priests retain their native stock model rather than acquiring a normal villager's physical stockroom.

`NpcFactions.CHURCH` (`riftfall:church`) is an independent, stable affiliation with the temporary display name "Church". It is not an Association office. Church quest, reputation and naming mechanics remain future work.

Association-funded wages and completion payments emit tiny gold coins, using the Player System coin artwork. Player purchases and sales do not emit those coin particles. Green happy-villager stars are emitted on an actual positive personal reputation change or an architect's completed reputation reward, rather than on an unconditional client trade event. Trades that genuinely increase reputation can therefore still produce stars.
