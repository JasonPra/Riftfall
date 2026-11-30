package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.construction.NpcAccounts;

import java.util.*;

/** Dedicated underground mining, with reachable work faces and physical tool/depot trips. */
public final class MiningGoal extends Goal {
    private static final Set<VillageResident> ACTIVE =
            Collections.newSetFromMap(new WeakHashMap<>());
    private final VillageResident npc;
    private org.Azkerash.riftfall.economy.StockChest stock;
    private BlockPos face;
    private int striking;

    public MiningGoal(VillageResident npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static boolean profession(VillageResident npc) {
        return npc.getVillagerData().getProfession() == GatheringContent.MINER_JOB.get();
    }

    public static boolean working(VillageResident npc) {
        return ACTIVE.contains(npc);
    }

    private BlockPos station() {
        return npc.getBrain()
                .getMemory(MemoryModuleType.JOB_SITE)
                .filter(
                        p ->
                                p.dimension() == npc.level().dimension()
                                        && npc.level().hasChunkAt(p.pos())
                                        && npc.level()
                                                .getBlockState(p.pos())
                                                .is(GatheringContent.MINER.get()))
                .map(GlobalPos::pos)
                .orElse(null);
    }

    private boolean shift() {
        return profession(npc)
                && !npc.isBaby()
                && npc.hurtTime == 0
                && npc.getTarget() == null
                && !npc.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY)
                && npc.level().getDayTime() % 24000 < 12000
                && npc.level().getGameTime() >= npc.getPersistentData().getLong("GatherRetry")
                && station() != null;
    }

    @Override
    public boolean canUse() {
        if (!shift()) return false;
        stock = ProductionWorkplaces.stock(npc, station(), "miners_lodge");
        if (stock == null) {
            WorkerLogistics.pause(npc, "workplace");
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return npc.isAlive() && shift();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ACTIVE.add(npc);
        WorkerLogistics.shift(npc, true);
        face = null;
        striking = 0;
    }

    @Override
    public void stop() {
        ACTIVE.remove(npc);
        WorkerLogistics.shift(npc, false);
        npc.getNavigation().stop();
        face = null;
        striking = 0;
    }

    @Override
    public void tick() {
        if (npc.tickCount % 10 != 0) return;
        var level = (ServerLevel) npc.level();
        var station = station();
        if (station == null) return;
        if (npc.tickCount % 100 == 0)
            stock = ProductionWorkplaces.stock(npc, station, "miners_lodge");
        if (stock == null || level.getBlockEntity(stock.getBlockPos()) != stock) {
            WorkerLogistics.pause(npc, "workplace");
            return;
        }
        var cargo = new WorkerCargo(npc);
        int load = 0;
        for (int i = 1; i < 9; i++) load += cargo.getItem(i).getCount();
        if (load >= 48
                || load > 0
                        && (cargo.getItem(0).isEmpty()
                                || cargo.getItem(0).getMaxDamage()
                                                - cargo.getItem(0).getDamageValue()
                                        < 16
                                || npc.getPersistentData().getBoolean("MineReturn"))) {
            if (depotTravel() && WorkerLogistics.unload(npc, cargo, stock, stock.getBlockPos())) {
                int work = npc.getPersistentData().getInt("MinedDeliveryWork");
                if (work >= 16) {
                    NpcAccounts.contribution(npc, work / 16);
                    npc.getPersistentData().putInt("MinedDeliveryWork", work % 16);
                }
                npc.getPersistentData().remove("MineReturn");
            }
            return;
        }
        boolean diamond = npc.getPersistentData().getBoolean("MineNeedsDiamond");
        var held = cargo.getItem(0);
        if (!miningTool(held, diamond)
                || !adequate(held, requiredTool())
                || held.getMaxDamage() - held.getDamageValue() < 16) {
            if (!depotTravel()
                    || !WorkerLogistics.tool(
                            npc,
                            cargo,
                            stock,
                            stock.getBlockPos(),
                            s -> miningTool(s, diamond) && adequate(s, requiredTool()),
                            diamond ? Items.DIAMOND_PICKAXE : requiredTool())) return;
        }
        var permit = Worksites.get(level).site(station);
        var entrance = BlockPos.of(npc.getPersistentData().getLong("MineEntrance"));
        var direction = Direction.from2DDataValue(npc.getPersistentData().getInt("MineFacing"));
        if (!permit.contains("RouteOrigin") || permit.getLong("RouteOrigin") != entrance.asLong()) {
            permit.putLong("RouteOrigin", entrance.asLong());
            permit.putInt("MineStep", 0);
            Worksites.get(level).setDirty();
        }
        int step = permit.getInt("MineStep");
        if (step >= MineRoute.LENGTH) {
            npc.getPersistentData().putBoolean("MineReturn", true);
            WorkerLogistics.pause(npc, "mine_exhausted");
            return;
        }
        var current = MineRoute.cell(entrance, direction, step, level.getMinBuildHeight() + 5);
        var next = MineRoute.cell(entrance, direction, step + 1, level.getMinBuildHeight() + 5);
        if (!level.hasChunkAt(next)
                || !level.getBlockState(next.below())
                        .isFaceSturdy(level, next.below(), Direction.UP)
                || !level.getFluidState(next.below()).isEmpty()) {
            blocked(cargo);
            return;
        }
        boolean solid = false;
        for (int y = 0; y <= 2; y++) solid |= !level.getBlockState(next.above(y)).isAir();
        if (solid
                && npc.distanceToSqr(net.minecraft.world.phys.Vec3.atBottomCenterOf(current))
                        > .64) {
            travel(step);
            return;
        }
        BlockPos target = null;
        boolean obstructed = false;
        // Work only an exposed face: the lower block can hide the ceiling block behind it.
        for (int y = 2; y >= 0; y--) {
            var p = next.above(y);
            if (!level.getBlockState(p).isAir()) {
                obstructed = true;
                if (WorkerLogistics.visible(npc, p)) {
                    target = p;
                    break;
                }
            }
        }
        if (obstructed && target == null) {
            WorkerLogistics.pause(npc, "path_blocked");
            return;
        }
        if (target == null) {
            // Exposed ore adjoining the current tunnel, without excavating its supporting floor.
            for (var p : BlockPos.betweenClosed(current.offset(-2, 0, -2), current.offset(2, 2, 2)))
                if (level.getBlockState(p).is(net.neoforged.neoforge.common.Tags.Blocks.ORES)
                        && Mining.safe(level, p)
                        && cargo.getItem(0).isCorrectToolForDrops(level.getBlockState(p))
                        && WorkerLogistics.visible(npc, p)
                        && npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(p)) < 16) {
                    target = p.immutable();
                    break;
                }
            if (target == null) {
                if (!WorkerLogistics.approach(npc, next, .9)) return;
                permit.putInt("MineStep", step + 1);
                Worksites.get(level).setDirty();
                npc.getPersistentData().putString("GatherStatus", "mining");
                face = null;
                striking = 0;
                return;
            }
        }
        if (!Mining.safe(level, target)) {
            blocked(cargo);
            return;
        }
        var tool = cargo.getItem(0);
        if (level.getBlockState(target).requiresCorrectToolForDrops()
                && !tool.isCorrectToolForDrops(level.getBlockState(target))) {
            Item upgrade = Items.DIAMOND_PICKAXE;
            for (Item candidate :
                    new Item[] {
                        Items.WOODEN_PICKAXE,
                        Items.STONE_PICKAXE,
                        Items.IRON_PICKAXE,
                        Items.DIAMOND_PICKAXE
                    })
                if (new ItemStack(candidate).isCorrectToolForDrops(level.getBlockState(target))) {
                    upgrade = candidate;
                    break;
                }
            npc.getPersistentData()
                    .putString(
                            "MineRequiredPickaxe",
                            net.minecraft.core.registries.BuiltInRegistries.ITEM
                                    .getKey(upgrade)
                                    .toString());
            WorkerRequests.need(npc, upgrade, 1);
            WorkerLogistics.pause(npc, "better_pickaxe");
            return;
        }
        if (!WorkerLogistics.visible(npc, target)) {
            WorkerLogistics.pause(npc, "path_blocked");
            return;
        }
        npc.getNavigation().stop();
        if (!target.equals(face)) {
            face = target;
            striking = 0;
        }
        npc.getLookControl().setLookAt(target.getX() + .5, target.getY() + .5, target.getZ() + .5);
        npc.swing(InteractionHand.MAIN_HAND);
        if (++striking < 4) return;
        if (!Mining.harvest(npc, target, cargo)) {
            npc.getPersistentData().putBoolean("MineReturn", true);
            WorkerLogistics.pause(npc, "mining_blocked");
        }
        face = null;
        striking = 0;
    }

    private static boolean miningTool(ItemStack tool, boolean diamond) {
        return tool.getItem() instanceof PickaxeItem
                && (!diamond || tool.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()));
    }

    private Item requiredTool() {
        var id =
                net.minecraft.resources.ResourceLocation.tryParse(
                        npc.getPersistentData().getString("MineRequiredPickaxe"));
        return id == null
                ? Items.WOODEN_PICKAXE
                : net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
    }

    private static boolean adequate(ItemStack actual, Item requested) {
        var state =
                (requested == Items.DIAMOND_PICKAXE
                                ? Blocks.OBSIDIAN
                                : requested == Items.IRON_PICKAXE
                                        ? Blocks.DIAMOND_ORE
                                        : requested == Items.STONE_PICKAXE
                                                ? Blocks.IRON_ORE
                                                : Blocks.STONE)
                        .defaultBlockState();
        return actual.getItem() instanceof PickaxeItem && actual.isCorrectToolForDrops(state);
    }

    private boolean depotTravel() {
        var entrance = BlockPos.of(npc.getPersistentData().getLong("MineEntrance"));
        // Finish climbing the surveyed stairway before routing through the village to storage.
        if (npc.getY() + .25 < entrance.getY()) {
            travel(0);
            return false;
        }
        if (npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(stock.getBlockPos()))
                <= 14 * 14) return true;
        travel(0);
        return false;
    }

    private void travel(int destination) {
        var entrance = BlockPos.of(npc.getPersistentData().getLong("MineEntrance"));
        var direction = Direction.from2DDataValue(npc.getPersistentData().getInt("MineFacing"));
        int nearest = 0;
        double best = Double.POSITIVE_INFINITY;
        var station = station();
        if (station == null) return;
        int end = Worksites.get((ServerLevel) npc.level()).site(station).getInt("MineStep");
        for (int i = 0; i <= end; i++) {
            double d =
                    npc.distanceToSqr(
                            net.minecraft.world.phys.Vec3.atBottomCenterOf(
                                    MineRoute.cell(
                                            entrance,
                                            direction,
                                            i,
                                            npc.level().getMinBuildHeight() + 5)));
            if (d < best) {
                best = d;
                nearest = i;
            }
        }
        int next = nearest + Integer.signum(destination - nearest);
        var point = MineRoute.cell(entrance, direction, next, npc.level().getMinBuildHeight() + 5);
        var feet = net.minecraft.world.phys.Vec3.atBottomCenterOf(point);
        var delta = feet.subtract(npc.position());
        // The surveyed tunnel supplies a known local route even when A* rejects the stair exit.
        // Use ordinary collision and jump controls, never position changes or block bypasses.
        if (delta.horizontalDistanceSqr() < 6.25
                && Math.abs(delta.y) < 1.3
                && npc.level().getBlockState(point).getCollisionShape(npc.level(), point).isEmpty()
                && npc.level()
                        .getBlockState(point.above())
                        .getCollisionShape(npc.level(), point.above())
                        .isEmpty()
                && npc.level()
                        .getBlockState(point.below())
                        .isFaceSturdy(npc.level(), point.below(), Direction.UP)
                && npc.level().getFluidState(point).isEmpty()) {
            npc.getNavigation().stop();
            npc.getMoveControl().setWantedPosition(feet.x, feet.y, feet.z, 1);
            if (delta.y > .2) npc.getJumpControl().jump();
            return;
        }
        WorkerLogistics.approach(npc, point, .65);
    }

    private void blocked(WorkerCargo cargo) {
        if (WorkerLogistics.carrying(cargo)) npc.getPersistentData().putBoolean("MineReturn", true);
        WorkerLogistics.pause(npc, "mining_blocked");
    }
}
