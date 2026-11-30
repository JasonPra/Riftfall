package org.Azkerash.riftfall.association;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** Association personnel have their own identity and home, without villager trades or breeding. */
public final class AssociationNpc extends PathfinderMob {
    public enum Role {
        RECEPTIONIST,
        QUARTERMASTER,
        APPRAISER,
        GUARD,
        PEASANT,
        MAGE,
        BLACKSMITH,
        ALCHEMIST,
        TAILOR,
        FARMER,
        FISHERMAN,
        SHEPHERD,
        MASON,
        FLETCHER,
        LEATHERWORKER,
        CARTOGRAPHER,
        CLERIC,
        BUTCHER,
        ARCHITECT
    }

    private static final EntityDataAccessor<Integer> ROLE =
            SynchedEntityData.defineId(AssociationNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> APPEARANCE =
            SynchedEntityData.defineId(AssociationNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<java.util.Optional<BlockPos>> SYNCED_HOME =
            SynchedEntityData.defineId(
                    AssociationNpc.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private BlockPos home;
    private boolean appearanceChosen;

    public AssociationNpc(EntityType<? extends AssociationNpc> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setAppearance(AssociationAppearance.seeded(getUUID().hashCode()));
        appearanceChosen = false;
        for (var slot : EquipmentSlot.values()) {
            setDropChance(slot, 0);
        }
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(yesman.epicfight.registry.entries.EpicFightAttributes.IMPACT, .5)
                .add(yesman.epicfight.registry.entries.EpicFightAttributes.STUN_ARMOR, 0)
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.MOVEMENT_SPEED, .23)
                .add(Attributes.ATTACK_DAMAGE, 5)
                // Equipped weapons apply their native speed modifiers to this player-style base.
                .add(Attributes.ATTACK_SPEED, 4)
                .add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ROLE, 0);
        builder.define(APPEARANCE, 0);
        builder.define(SYNCED_HOME, java.util.Optional.empty());
    }

    public AssociationAppearance appearance() {
        return AssociationAppearance.unpack(entityData.get(APPEARANCE));
    }

    public void setAppearance(AssociationAppearance appearance) {
        entityData.set(APPEARANCE, appearance.packed());
        appearanceChosen = true;
    }

    public Role role() {
        return Role.values()[Math.clamp(entityData.get(ROLE), 0, Role.values().length - 1)];
    }

    public void setRole(Role role) {
        setRole(role, true);
    }

    private void setRole(Role role, boolean equipDefaults) {
        entityData.set(ROLE, role.ordinal());
        if (!level().isClientSide) {
            boolean full = getHealth() >= getMaxHealth();
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(role == Role.GUARD ? 40 : 24);
            if (full) {
                setHealth(getMaxHealth());
            }
            // Saved equipment (including wear or empty slots) must survive a reload.
            if (!equipDefaults) {
                return;
            }
            setItemSlot(
                    EquipmentSlot.MAINHAND,
                    role == Role.GUARD ? new ItemStack(Items.IRON_SWORD) : ItemStack.EMPTY);
            setItemSlot(
                    EquipmentSlot.OFFHAND,
                    role == Role.GUARD
                            ? new ItemStack(Items.SHIELD)
                            : role == Role.RECEPTIONIST
                                    ? new ItemStack(Items.WRITABLE_BOOK)
                                    : ItemStack.EMPTY);
            setItemSlot(
                    EquipmentSlot.HEAD,
                    role == Role.GUARD ? new ItemStack(Items.IRON_HELMET) : ItemStack.EMPTY);
            setItemSlot(
                    EquipmentSlot.CHEST,
                    role == Role.GUARD
                            ? new ItemStack(Items.CHAINMAIL_CHESTPLATE)
                            : ItemStack.EMPTY);
            setItemSlot(
                    EquipmentSlot.LEGS,
                    role == Role.GUARD ? new ItemStack(Items.CHAINMAIL_LEGGINGS) : ItemStack.EMPTY);
            setItemSlot(
                    EquipmentSlot.FEET,
                    role == Role.GUARD ? new ItemStack(Items.IRON_BOOTS) : ItemStack.EMPTY);
            if (role == Role.BLACKSMITH) {
                setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            }
            if (role == Role.TAILOR) {
                setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SHEARS));
            }
            if (role == Role.ALCHEMIST) {
                setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GLASS_BOTTLE));
            }
        }
    }

    public void setHome(BlockPos pos) {
        home = pos.immutable();
        entityData.set(SYNCED_HOME, java.util.Optional.of(home));
        restrictTo(home, role() == Role.ARCHITECT ? 128 : 10);
    }

    public BlockPos home() {
        return entityData.get(SYNCED_HOME).orElse(home);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));

        goalSelector.addGoal(
                2, new org.Azkerash.riftfall.construction.ArchitectConstruction.WorkGoal(this));
        goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .65));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(
                0,
                new NearestAttackableTargetGoal<>(
                        this,
                        Player.class,
                        1,
                        false,
                        false,
                        target ->
                                role() == Role.GUARD
                                        && org.Azkerash.riftfall.economy.StockTheft.wanted(
                                                this, (Player) target)));
        targetSelector.addGoal(
                1,
                new NearestAttackableTargetGoal<>(
                        this,
                        Monster.class,
                        10,
                        true,
                        false,
                        target ->
                                role() == Role.GUARD
                                        && isWithinRestriction(target.blockPosition())));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && !appearanceChosen) {
            setAppearance(RegionalAppearance.at(level(), blockPosition(), getUUID().hashCode()));
        }
        if (!level().isClientSide && home == null) {
            setHome(blockPosition());
        }
        org.Azkerash.riftfall.construction.ArchitectConstruction.tick(this);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public Component getName() {
        return hasCustomName()
                ? getCustomName()
                : Component.translatable(
                        "entity.riftfall.association_npc."
                                + role().name().toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide
                && hand == InteractionHand.MAIN_HAND
                && role() == Role.ARCHITECT) {
            player.sendSystemMessage(
                    org.Azkerash.riftfall.construction.ArchitectConstruction.status(this));
            return InteractionResult.SUCCESS;
        }
        if (!level().isClientSide && hand == InteractionHand.MAIN_HAND) {
            player.displayClientMessage(
                    Component.translatable("message.riftfall.association.noticeboard"), false);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("AssociationRole", role().name());
        tag.putInt("AssociationAppearance", appearance().packed());
        if (home != null) {
            tag.putLong("AssociationHome", home.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setAppearance(
                tag.contains("AssociationAppearance")
                        ? AssociationAppearance.unpack(tag.getInt("AssociationAppearance"))
                        : AssociationAppearance.seeded(getUUID().hashCode()));
        appearanceChosen = tag.contains("AssociationAppearance");
        try {
            setRole(
                    Role.valueOf(tag.getString("AssociationRole")),
                    !tag.contains("HandItems") && !tag.contains("ArmorItems"));
        } catch (IllegalArgumentException ignored) {
            setRole(Role.RECEPTIONIST, !tag.contains("HandItems") && !tag.contains("ArmorItems"));
        }
        if (tag.contains("AssociationHome")) {
            setHome(BlockPos.of(tag.getLong("AssociationHome")));
        }
    }
}
