package org.Azkerash.riftfall;

import net.neoforged.bus.api.IEventBus;

/** Deferred content and attribute registrations, in dependency order. */
final class RiftfallContent {
    static void register(IEventBus bus) {
        org.Azkerash.riftfall.construction.VillageSurface.TYPES.register(bus);
        org.Azkerash.riftfall.economy.VillageEconomy.register(bus);
        org.Azkerash.riftfall.association.GuardStations.register(bus);
        org.Azkerash.riftfall.gathering.GatheringContent.register(bus);
        org.Azkerash.riftfall.quest.QuestContent.register(bus);
        org.Azkerash.riftfall.construction.ConstructionContent.register(bus);
        org.Azkerash.riftfall.justice.JusticeContent.register(bus);
        org.Azkerash.riftfall.compat.settlement.CivicRoadPiece.TYPES.register(bus);
        bus.addListener(
                (net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) ->
                        event.enqueueWork(
                                org.Azkerash.riftfall.equipment.player.WeaponEquipment
                                        ::registerValidator));
        bus.addListener(org.Azkerash.riftfall.equipment.MobEquipment::attributes);
        org.Azkerash.riftfall.compat.ShopStockEffect.TYPES.register(bus);
        org.Azkerash.riftfall.association.AssociationEntities.TYPES.register(bus);
        org.Azkerash.riftfall.association.CivicParticles.TYPES.register(bus);
        bus.addListener(
                (net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) ->
                        event.put(
                                org.Azkerash.riftfall.association.AssociationEntities.STAFF.get(),
                                org.Azkerash.riftfall
                                        .association
                                        .AssociationNpc
                                        .attributes()
                                        .build()));
        bus.addListener(
                (net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) ->
                        event.put(
                                org.Azkerash.riftfall.association.AssociationEntities.RESIDENT
                                        .get(),
                                net.minecraft.world.entity.npc.Villager.createAttributes()
                                        .add(
                                                net.minecraft.world.entity.ai.attributes.Attributes
                                                        .ATTACK_DAMAGE,
                                                1)
                                        .add(
                                                net.minecraft.world.entity.ai.attributes.Attributes
                                                        .ATTACK_SPEED,
                                                4)
                                        .add(
                                                yesman.epicfight.registry.entries
                                                        .EpicFightAttributes.IMPACT,
                                                .5)
                                        .add(
                                                yesman.epicfight.registry.entries
                                                        .EpicFightAttributes.STUN_ARMOR,
                                                0)
                                        .build()));
        bus.addListener(
                (net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) ->
                        event.put(
                                org.Azkerash.riftfall.association.AssociationEntities.MERCHANT
                                        .get(),
                                net.minecraft.world.entity.npc.Villager.createAttributes()
                                        .add(
                                                net.minecraft.world.entity.ai.attributes.Attributes
                                                        .ATTACK_DAMAGE,
                                                1)
                                        .add(
                                                net.minecraft.world.entity.ai.attributes.Attributes
                                                        .ATTACK_SPEED,
                                                4)
                                        .add(
                                                yesman.epicfight.registry.entries
                                                        .EpicFightAttributes.IMPACT,
                                                .5)
                                        .add(
                                                yesman.epicfight.registry.entries
                                                        .EpicFightAttributes.STUN_ARMOR,
                                                0)
                                        .build()));
        bus.addListener(
                (net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) ->
                        event.put(
                                org.Azkerash.riftfall.association.AssociationEntities.PRIEST.get(),
                                io.redspace.ironsspellbooks.entity.mobs.wizards.priest.PriestEntity
                                        .prepareAttributes()
                                        .add(
                                                net.minecraft.world.entity.ai.attributes.Attributes
                                                        .ATTACK_SPEED,
                                                4)
                                        .add(
                                                yesman.epicfight.registry.entries
                                                        .EpicFightAttributes.IMPACT,
                                                .5)
                                        .add(
                                                yesman.epicfight.registry.entries
                                                        .EpicFightAttributes.STUN_ARMOR,
                                                0)
                                        .build()));
        org.Azkerash.riftfall.association.AssociationBlocks.BLOCKS.register(bus);
        org.Azkerash.riftfall.association.AssociationBlocks.ITEMS.register(bus);
        bus.addListener(
                (net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
                    if (event.getTabKey()
                            == net.minecraft.world.item.CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                        event.accept(org.Azkerash.riftfall.economy.VillageEconomy.STOCK.get());
                        event.accept(
                                org.Azkerash.riftfall.construction.ConstructionContent
                                        .DEMOLITION_TNT.get());
                        event.accept(org.Azkerash.riftfall.association.GuardStations.POST.get());
                        event.accept(
                                org.Azkerash.riftfall.construction.ConstructionContent.TABLE.get());
                        event.accept(
                                org.Azkerash.riftfall.association.AssociationBlocks.NOTICEBOARD
                                        .get());
                    }
                });
        bus.addListener(
                (net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
                    if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.COMBAT) {
                        event.accept(org.Azkerash.riftfall.association.GuardStations.KITE.get());
                    }
                    if (event.getTabKey()
                            == net.minecraft.world.item.CreativeModeTabs.BUILDING_BLOCKS) {
                        event.accept(
                                org.Azkerash.riftfall.association.AssociationBlocks.LIME_PLASTER
                                        .get());
                    }
                });
        GoblinEntities.TYPES.register(bus);
        OrcEntities.TYPES.register(bus);
        bus.addListener(
                (net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) ->
                        event.put(OrcEntities.ORC_WARRIOR.get(), OrcEntity.attributes().build()));
        org.Azkerash.riftfall.spells.RiftfallSpells.register(bus);
        GoblinItems.register(bus);
        RiftfallSkills.SKILLS.register(bus);
        GoblinSounds.register(bus);
        yesman.epicfight.api.event.EpicFightEventHooks.Registry.WEAPON_CAPABILITY_PRESET
                .registerEvent(GoblinSwordCombat::presets);
        GoblinCombatRegistries.MOVESETS.register(bus);
        GoblinCombatRegistries.CONDITIONALS.register(bus);
        bus.addListener(GoblinEntities::attributes);
    }

    private RiftfallContent() {}
}
