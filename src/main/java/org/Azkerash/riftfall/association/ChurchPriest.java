package org.Azkerash.riftfall.association;

import io.redspace.ironsspellbooks.entity.mobs.wizards.priest.PriestEntity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Iron's original priest AI, spells, home and offers, with the village's human appearance. */
public final class ChurchPriest extends PriestEntity implements ResidentAppearance {
    private static final EntityDataAccessor<Integer> APPEARANCE =
            SynchedEntityData.defineId(ChurchPriest.class, EntityDataSerializers.INT);
    private boolean appearanceChosen;

    public ChurchPriest(EntityType<? extends ChurchPriest> type, Level level) {
        super(type, level);
        entityData.set(APPEARANCE, AssociationAppearance.seeded(getUUID().hashCode()).packed());
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(-3, new CivicRestGoal(this));
        goalSelector.addGoal(0, new DoorYieldGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(APPEARANCE, 0);
    }

    public AssociationAppearance appearance() {
        return AssociationAppearance.unpack(entityData.get(APPEARANCE));
    }

    public AssociationNpc.Role role() {
        return AssociationNpc.Role.CLERIC;
    }

    @Override
    protected void customServerAiStep() {
        if (!CivicRestGoal.resting(this)) super.customServerAiStep();
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        CivicRestGoal.releaseReservation(this);
        super.die(source);
    }

    @Override
    public void tick() {
        super.tick();
        CivicRestGoal.maintain(this);
        if (getPersistentData()
                .hasUUID(org.Azkerash.riftfall.construction.binding.BlueprintBinding.KEY)) return;
        if (!level().isClientSide && !appearanceChosen) {
            entityData.set(
                    APPEARANCE,
                    RegionalAppearance.at(level(), blockPosition(), getUUID().hashCode()).packed());
            appearanceChosen = true;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("VillageAppearance", appearance().packed());
        net.minecraft.world.entity.npc.VillagerData.CODEC
                .encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, getVillagerData())
                .result()
                .ifPresent(data -> tag.put("PriestVillageData", data));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("PriestVillageData")) {
            net.minecraft.world.entity.npc.VillagerData.CODEC
                    .parse(net.minecraft.nbt.NbtOps.INSTANCE, tag.get("PriestVillageData"))
                    .result()
                    .ifPresent(this::setVillagerData);
        }
        appearanceChosen = tag.contains("VillageAppearance");
        entityData.set(
                APPEARANCE,
                (appearanceChosen
                                ? AssociationAppearance.unpack(tag.getInt("VillageAppearance"))
                                : AssociationAppearance.seeded(getUUID().hashCode()))
                        .packed());
    }

    @Override
    public void openTradingScreen(
            net.minecraft.world.entity.player.Player player,
            net.minecraft.network.chat.Component name,
            int level) {
        org.Azkerash.riftfall.economy.CoinTradeMenu.open(this, player, name, level);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(
            net.minecraft.world.damagesource.DamageSource source) {
        return net.minecraft.sounds.SoundEvents.PLAYER_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return net.minecraft.sounds.SoundEvents.PLAYER_DEATH;
    }

    @Override
    public net.minecraft.sounds.SoundEvent getNotifyTradeSound() {
        return net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getTradeUpdatedSound(boolean accepted) {
        return net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN;
    }
}
