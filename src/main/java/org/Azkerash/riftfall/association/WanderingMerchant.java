package org.Azkerash.riftfall.association;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.level.Level;

/** Keeps wandering-trader offers, llama ownership and despawn rules under a humanoid body. */
public final class WanderingMerchant extends WanderingTrader implements ResidentAppearance {
    public WanderingMerchant(EntityType<? extends WanderingMerchant> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(-3, new CivicRestGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        CivicRestGoal.maintain(this);
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        CivicRestGoal.releaseReservation(this);
        super.die(source);
    }

    public AssociationAppearance appearance() {
        return AssociationAppearance.seeded(getUUID().hashCode());
    }

    public AssociationNpc.Role role() {
        return AssociationNpc.Role.QUARTERMASTER;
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
