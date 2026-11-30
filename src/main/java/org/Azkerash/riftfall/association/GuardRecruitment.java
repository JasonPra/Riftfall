package org.Azkerash.riftfall.association;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;

/**
 * A workstation recruits an existing adult; only a designated, covered headquarters can train it.
 */
@EventBusSubscriber(modid = "riftfall")
public final class GuardRecruitment {
    public static boolean headquarters(ServerLevel level, BlockPos pos) {
        if (level.canSeeSky(pos.above())) return false;
        var start = ArchitectProjects.start(level, pos);
        if (start.isValid())
            for (var piece : start.getPieces()) {
                if (!piece.getBoundingBox().isInside(pos)
                        || !(piece
                                instanceof
                                net.minecraft.world.level.levelgen.structure
                                                        .PoolElementStructurePiece
                                                pool)
                        || !(pool.getElement()
                                instanceof
                                net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement
                                                single)) continue;
                var id =
                        ((org.Azkerash.riftfall.mixin.VillagePoolElementAccess) single)
                                .riftfall$template()
                                .left()
                                .orElse(null);
                if (id != null
                        && (id.getPath().endsWith("/association")
                                || id.getPath().endsWith("/jailhouse"))) return true;
            }
        for (var record : VillageConstructionData.get(level).records().values()) {
            var buildings = record.getCompound("Buildings");
            for (String kind : List.of("association", "jailhouse", "guardhouse")) {
                int[] b = buildings.getCompound(kind).getIntArray("Bounds");
                if (b.length == 6
                        && new net.minecraft.world.level.levelgen.structure.BoundingBox(
                                        b[0], b[1], b[2], b[3], b[4], b[5])
                                .isInside(pos)) return true;
            }
        }
        return false;
    }

    private static boolean usable(ItemStack s) {
        return !s.isEmpty() && (!s.isDamageableItem() || s.getDamageValue() < s.getMaxDamage());
    }

    private static ItemStack take(
            List<ItemStack> stock, java.util.function.Predicate<ItemStack> match) {
        for (var s : stock)
            if (usable(s) && match.test(s)) {
                var result = s.copyWithCount(1);
                s.shrink(1);
                return result;
            }
        return ItemStack.EMPTY;
    }

    public static boolean recruit(VillageResident citizen, BlockPos post) {
        var level = (ServerLevel) citizen.level();
        var roster = GuardRoster.get(level);
        if (citizen.isBaby()
                || org.Azkerash.riftfall.gathering.QuarryStaff.employed(citizen)
                || citizen.hurtTime > 0
                || citizen.isRemoved()
                || citizen.getVillagerData().getProfession() != GuardStations.RECRUIT.get()
                || roster.guard(post).isPresent()
                || !headquarters(level, post)
                || citizen.distanceToSqr(Vec3At(post)) > 9
                || !(level.getBlockEntity(post) instanceof GuardArmory armory)) return false;
        var stock = InventoryTransactions.copy(armory, armory.getContainerSize());
        var kit = new EnumMap<EquipmentSlot, ItemStack>(EquipmentSlot.class);
        var weapon =
                take(
                        stock,
                        s ->
                                s.getItem() instanceof SwordItem
                                        || s.getItem() instanceof AxeItem
                                        || s.getItem() instanceof CrossbowItem);
        if (weapon.isEmpty()) return false;
        boolean ranged = weapon.getItem() instanceof CrossbowItem;
        kit.put(EquipmentSlot.MAINHAND, weapon);
        for (var slot :
                List.of(
                        EquipmentSlot.HEAD,
                        EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS,
                        EquipmentSlot.FEET)) {
            var armor =
                    take(
                            stock,
                            s ->
                                    s.getItem() instanceof ArmorItem a
                                            && a.getType().getSlot() == slot);
            if (armor.isEmpty()) return false;
            kit.put(slot, armor);
        }
        if (ranged) {
            ItemStack arrows = ItemStack.EMPTY;
            for (var s : stock)
                if (s.is(net.minecraft.tags.ItemTags.ARROWS)) {
                    arrows = s.copyWithCount(Math.min(64, s.getCount()));
                    s.shrink(arrows.getCount());
                    break;
                }
            if (arrows.isEmpty()) return false;
            kit.put(EquipmentSlot.OFFHAND, arrows);
        } else {
            var shield = take(stock, org.Azkerash.riftfall.shield.ShieldCollisions::isShield);
            if (shield.isEmpty()) return false;
            kit.put(EquipmentSlot.OFFHAND, shield);
        }
        // Preserve civilian possessions; training never deletes their food or worn equipment.
        for (int i = 0; i < citizen.getInventory().getContainerSize(); i++)
            if (!InventoryTransactions.add(stock, citizen.getInventory().getItem(i))) return false;
        for (var slot : EquipmentSlot.values())
            if (!InventoryTransactions.add(stock, citizen.getItemBySlot(slot))) return false;
        var guard = AssociationEntities.STAFF.get().create(level);
        if (guard == null) return false;
        guard.moveTo(citizen.getX(), citizen.getY(), citizen.getZ(), citizen.getYRot(), 0);
        guard.setRole(ranged ? AssociationNpc.Role.RANGER : AssociationNpc.Role.GUARD);
        guard.getPersistentData().merge(citizen.getPersistentData().copy());
        guard.getPersistentData().putLong("GuardPost", post.asLong());
        guard.getPersistentData()
                .putString("GuardPostDimension", level.dimension().location().toString());
        guard.setAppearance(citizen.appearance());
        guard.setCustomName(citizen.getCustomName());
        guard.setHome(post);
        guard.setPersistenceRequired();
        guard.setHealth(guard.getMaxHealth() * citizen.getHealth() / citizen.getMaxHealth());
        kit.forEach(guard::setItemSlot);
        if (!level.addFreshEntity(guard)) return false;
        InventoryTransactions.commit(armory, stock);
        roster.bind(post, guard.getUUID());
        armory.claim(guard.getUUID());
        var civilianStock = org.Azkerash.riftfall.economy.ResidentStock.get(citizen);
        if (civilianStock != null && civilianStock != armory) civilianStock.claim(guard.getUUID());
        citizen.releasePoi(MemoryModuleType.HOME);
        citizen.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
        citizen.discard();
        level.getPoiManager()
                .take(h -> h.is(GuardStations.SITE), (h, p) -> p.equals(post), post, 0);
        return true;
    }

    private static net.minecraft.world.phys.Vec3 Vec3At(BlockPos p) {
        return net.minecraft.world.phys.Vec3.atBottomCenterOf(p);
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof VillageResident citizen)
                || !(citizen.level() instanceof ServerLevel level)
                || citizen.tickCount % 20 != 0
                || citizen.getVillagerData().getProfession() != GuardStations.RECRUIT.get()) return;
        citizen.getBrain()
                .getMemory(MemoryModuleType.JOB_SITE)
                .filter(p -> p.dimension() == level.dimension())
                .ifPresent(p -> recruit(citizen, p.pos()));
    }

    private GuardRecruitment() {}
}
