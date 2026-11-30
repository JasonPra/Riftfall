package org.Azkerash.riftfall.association;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.level.Level;

/** Human village residents retain the village job, reputation, trading and household systems. */
public final class VillageResident extends Villager implements ResidentAppearance {
    private boolean appearanceChosen;
    private static final EntityDataAccessor<Integer> APPEARANCE =
            SynchedEntityData.defineId(VillageResident.class, EntityDataSerializers.INT);

    public VillageResident(EntityType<? extends VillageResident> type, Level level) {
        super(type, level);
        entityData.set(APPEARANCE, AssociationAppearance.seeded(getUUID().hashCode()).packed());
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
        if (org.Azkerash.riftfall.gathering.QuarryStaff.employed(this))
            return AssociationNpc.Role.MASON;
        var id =
                net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION
                        .getKey(getVillagerData().getProfession())
                        .getPath();
        return switch (id) {
            case "courier" -> AssociationNpc.Role.COURIER;
            case "forester" -> AssociationNpc.Role.FLETCHER;
            case "architect" -> AssociationNpc.Role.ARCHITECT;
            case "alchemist", "apothecary" -> AssociationNpc.Role.ALCHEMIST;
            case "mage", "wizard", "sorcerer" -> AssociationNpc.Role.MAGE;
            case "librarian" -> AssociationNpc.Role.RECEPTIONIST;
            case "armorer", "toolsmith", "weaponsmith" -> AssociationNpc.Role.BLACKSMITH;
            case "leatherworker" -> AssociationNpc.Role.LEATHERWORKER;
            case "miner", "quarry_worker", "mason" -> AssociationNpc.Role.MASON;
            case "cleric" -> AssociationNpc.Role.CLERIC;
            case "cartographer" -> AssociationNpc.Role.CARTOGRAPHER;
            case "fletcher" -> AssociationNpc.Role.FLETCHER;
            case "butcher" -> AssociationNpc.Role.BUTCHER;
            case "fisherman" -> AssociationNpc.Role.FISHERMAN;
            case "farmer" -> AssociationNpc.Role.FARMER;
            case "shepherd" -> AssociationNpc.Role.SHEPHERD;
            default -> AssociationNpc.Role.PEASANT;
        };
    }

    @Override
    protected net.minecraft.network.chat.Component getTypeName() {
        if (org.Azkerash.riftfall.gathering.QuarryStaff.employed(this))
            return net.minecraft.network.chat.Component.translatable(
                    org.Azkerash.riftfall.gathering.QuarryStaff.sieving(this)
                            ? "entity.riftfall.sieve_assistant"
                            : "entity.riftfall.quarry_worker");
        var job =
                net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION.getKey(
                        getVillagerData().getProfession());
        if (job.getNamespace().equals("minecraft")
                && (job.getPath().equals("none") || job.getPath().equals("nitwit"))) {
            return net.minecraft.network.chat.Component.translatable(
                    "entity.riftfall.village_resident");
        }
        return net.minecraft.network.chat.Component.translatable(
                "entity.minecraft.villager."
                        + (job.getNamespace().equals("minecraft") ? "" : job.getNamespace() + ".")
                        + job.getPath());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("VillageAppearance", appearance().packed());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        appearanceChosen = tag.contains("VillageAppearance");
        entityData.set(
                APPEARANCE,
                (tag.contains("VillageAppearance")
                                ? AssociationAppearance.unpack(tag.getInt("VillageAppearance"))
                                : AssociationAppearance.seeded(getUUID().hashCode()))
                        .packed());
    }

    @Override
    public Villager getBreedOffspring(ServerLevel level, AgeableMob other) {
        var child = AssociationEntities.RESIDENT.get().create(level);
        if (child == null) {
            return null;
        }
        double roll = getRandom().nextDouble();
        var type =
                roll < .5
                        ? VillagerType.byBiome(level.getBiome(blockPosition()))
                        : roll < .75
                                ? getVillagerData().getType()
                                : ((Villager) other).getVillagerData().getType();
        child.setVillagerData(child.getVillagerData().setType(type));
        child.finalizeSpawn(
                level, level.getCurrentDifficultyAt(blockPosition()), MobSpawnType.BREEDING, null);
        return child;
    }

    @Override
    protected net.minecraft.world.entity.ai.Brain<?> makeBrain(
            com.mojang.serialization.Dynamic<?> dynamic) {
        var brain = brainProvider().makeBrain(dynamic);
        ResidentRoutine.configure(this, brain);
        return brain;
    }

    @Override
    public void refreshBrain(ServerLevel level) {
        getBrain().stopAll(level, this);
        brain = getBrain().copyWithoutBehaviors();
        ResidentRoutine.configure(this, getBrain());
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
        if (!org.Azkerash.riftfall.construction.ArchitectConstruction.isArchitect(this)
                && !org.Azkerash.riftfall.gathering.GatheringGoal.profession(this)) {
            org.Azkerash.riftfall.economy.ResidentStock.tick(this);
        }
        org.Azkerash.riftfall.construction.ArchitectWorkstations.tick(this);
        org.Azkerash.riftfall.construction.NpcAccounts.tick(this);
        org.Azkerash.riftfall.construction.ArchitectConstruction.bootstrap(this);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(-3, new CivicRestGoal(this));
        goalSelector.addGoal(1, new org.Azkerash.riftfall.gathering.MeteorSalvageGoal(this));
        goalSelector.addGoal(1, new org.Azkerash.riftfall.gathering.DeliveryGoal(this));
        goalSelector.addGoal(2, new org.Azkerash.riftfall.gathering.GatheringGoal(this));
        goalSelector.addGoal(2, new org.Azkerash.riftfall.gathering.MiningGoal(this));
        goalSelector.addGoal(2, new org.Azkerash.riftfall.gathering.MasonryGoal(this));
        goalSelector.addGoal(2, new org.Azkerash.riftfall.gathering.SmithingGoal(this));
        goalSelector.addGoal(2, new org.Azkerash.riftfall.gathering.QuarryGoal(this));
        goalSelector.addGoal(0, new DoorYieldGoal(this));
        goalSelector.addGoal(1, new org.Azkerash.riftfall.gathering.FluidCollectionGoal(this));
        // Construction pauses the villager brain, including its InteractWithDoor behavior.
        // Keep doors usable on construction paths without competing with the normal brain.
        goalSelector.addGoal(
                1,
                new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this, true) {
                    @Override
                    public boolean canUse() {
                        return super.canUse();
                    }
                });
        goalSelector.addGoal(
                2, new org.Azkerash.riftfall.construction.ArchitectConstruction.WorkGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        if (CivicRestGoal.resting(this)) return;
        ResidentRoutine.activity(this);
        if (DoorYieldGoal.waiting(this)
                || org.Azkerash.riftfall.gathering.GatheringGoal.working(this)) return;
        if (org.Azkerash.riftfall.construction.WorkstationMoves.holdProfession(this)) {
            return;
        }
        if (!org.Azkerash.riftfall.construction.ArchitectProjects.busy(this)) {
            super.customServerAiStep();
        }
    }

    @Override
    public net.minecraft.world.InteractionResult mobInteract(
            net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand) {
        if (org.Azkerash.riftfall.construction.ArchitectConstruction.isArchitect(this)) {
            if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && !level().isClientSide) {
                org.Azkerash.riftfall.construction.ArchitectProjects.open(this, player);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (org.Azkerash.riftfall.gathering.GatheringGoal.profession(this)
                && hand == net.minecraft.world.InteractionHand.MAIN_HAND
                && player instanceof net.minecraft.server.level.ServerPlayer server) {
            if (org.Azkerash.riftfall.gathering.MasonryGoal.profession(this)
                    && !player.isShiftKeyDown()
                    && org.Azkerash.riftfall.gathering.MasonryGoal.workplace(this) != null) {
                if (!server.getPersistentData().getBoolean("RiftfallMasonSupplyHint")) {
                    server.sendSystemMessage(
                            net.minecraft.network.chat.Component.translatable(
                                    "message.riftfall.mason_supplies"));
                    server.getPersistentData().putBoolean("RiftfallMasonSupplyHint", true);
                }
                return super.mobInteract(player, hand);
            }
            boolean offered = org.Azkerash.riftfall.gathering.WorkerRequests.interact(this, server);
            if (!offered)
                server.displayClientMessage(
                        net.minecraft.network.chat.Component.translatable(
                                "worker.riftfall.status."
                                        + getPersistentData().getString("GatherStatus")),
                        false);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void openTradingScreen(
            net.minecraft.world.entity.player.Player player,
            net.minecraft.network.chat.Component name,
            int level) {
        org.Azkerash.riftfall.economy.CoinTradeMenu.open(this, player, name, level);
    }

    @Override
    public void onReputationEventFrom(
            net.minecraft.world.entity.ai.village.ReputationEventType type, Entity target) {
        int before =
                target instanceof net.minecraft.world.entity.player.Player player
                        ? getPlayerReputation(player)
                        : 0;
        super.onReputationEventFrom(type, target);
        if (target instanceof net.minecraft.world.entity.player.Player player
                && getPlayerReputation(player) > before) {
            CivicParticles.reputation(this);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        // Green stars are emitted by actual reputation increases on the server.
        if (id != 14) {
            super.handleEntityEvent(id);
        }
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
