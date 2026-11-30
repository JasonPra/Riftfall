package org.Azkerash.riftfall.compat.treechop;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.*;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Optional API adapter: no TreeChop classes are linked when the mod is absent. */
public final class TreeChopCompat {
    private static Object api;
    private static Class<?> apiType, treeType, chopType;
    private static Method originalState;
    private static boolean failed;

    private record Capture(
            ServerLevel level,
            Set<BlockPos> logs,
            VillageResident npc,
            net.minecraft.world.Container cargo) {}

    private static final ThreadLocal<Capture> CAPTURE = new ThreadLocal<>();

    public enum Result {
        BLOCKED,
        PROGRESS,
        FELLED
    }

    public static void register(IEventBus bus) {
        bus.addListener(
                (InterModEnqueueEvent event) -> {
                    if (ModList.get().isLoaded("treechop"))
                        InterModComms.sendTo(
                                "treechop",
                                "getTreeChopAPI",
                                () -> (Consumer<Object>) TreeChopCompat::receive);
                });
        NeoForge.EVENT_BUS.addListener(TreeChopCompat::drops);
    }

    private static void receive(Object value) {
        try {
            apiType = Class.forName("ht.treechop.api.TreeChopAPI");
            treeType = Class.forName("ht.treechop.api.TreeDataImmutable");
            chopType = Class.forName("ht.treechop.common.chop.Chop");
            originalState =
                    Class.forName("ht.treechop.common.chop.ChopUtil")
                            .getMethod("getLogState", Level.class, BlockPos.class);
            api = value;
        } catch (ReflectiveOperationException | LinkageError e) {
            fail(e);
        }
    }

    private static void fail(Throwable error) {
        if (!failed)
            com.mojang.logging.LogUtils.getLogger()
                    .error(
                            "TreeChop forester integration could not complete; leaving the tree in"
                                    + " place",
                            error);
        failed = true;
    }

    public static boolean active() {
        return api != null;
    }

    public static boolean chopped(Level l, BlockPos p) {
        return active()
                && BuiltInRegistries.BLOCK
                        .getKey(l.getBlockState(p).getBlock())
                        .toString()
                        .equals("treechop:chopped_log");
    }

    public static BlockState original(Level l, BlockPos p) {
        if (chopped(l, p))
            try {
                return (BlockState) originalState.invoke(null, l, p);
            } catch (ReflectiveOperationException e) {
                fail(e);
            }
        return l.getBlockState(p);
    }

    private static void drops(EntityJoinLevelEvent event) {
        var c = CAPTURE.get();
        if (c == null
                || event.isCanceled()
                || event.getLevel() != c.level()
                || !(event.getEntity() instanceof ItemEntity item)
                || !c.logs().contains(item.blockPosition())) return;
        var copy = InventoryTransactions.copy(c.cargo(), c.cargo().getContainerSize());
        if (InventoryTransactions.add(copy, item.getItem(), 1)) {
            InventoryTransactions.commit(c.cargo(), copy);
            event.setCanceled(true);
        } else item.setTarget(c.npc().getUUID()); // Finite cargo: real overflow stays in the world.
    }

    /** Caller has revalidated natural-tree protection, seed, tool and finite cargo before entry. */
    public static Result chop(
            VillageResident n,
            net.minecraft.world.Container cargo,
            BlockPos root,
            Set<BlockPos> allowed) {
        if (!active() || failed) return Result.BLOCKED;
        var l = (ServerLevel) n.level();
        try {
            var tree =
                    apiType.getMethod("getTree", Level.class, BlockPos.class).invoke(api, l, root);
            Set<BlockPos> detected;
            try (var logs = (Stream<?>) treeType.getMethod("streamLogs").invoke(tree)) {
                detected = new HashSet<>();
                logs.limit(33).forEach(p -> detected.add(((BlockPos) p).immutable()));
            }
            if (!detected.equals(allowed)) return Result.BLOCKED;
            int current = (Integer) treeType.getMethod("getChops").invoke(tree);
            boolean fell =
                    (Boolean)
                            treeType.getMethod("readyToFell", int.class).invoke(tree, current + 1);
            int count =
                    fell
                            ? Math.min(
                                    10,
                                    Math.max(
                                            0,
                                            (Integer)
                                                            treeType.getMethod(
                                                                            "numChopsNeededToFell")
                                                                    .invoke(tree)
                                                    - current))
                            : 1;
            var chops =
                    (Collection<?>)
                            treeType.getMethod("chop", BlockPos.class, int.class)
                                    .invoke(tree, root, count);
            for (var action : chops)
                if (!allowed.contains(chopType.getMethod("getBlockPos").invoke(action)))
                    return Result.BLOCKED;
            if (!fell && chops.isEmpty()) return Result.BLOCKED;
            var agent = FakePlayerFactory.get(l, new GameProfile(n.getUUID(), "[Forester]"));
            agent.setGameMode(GameType.SURVIVAL);
            agent.setPos(n.getX(), n.getY(), n.getZ());
            agent.setItemInHand(
                    net.minecraft.world.InteractionHand.MAIN_HAND, cargo.getItem(0).copy());
            CAPTURE.set(new Capture(l, allowed, n, cargo));
            try {
                if (fell) {
                    var result =
                            Class.forName("ht.treechop.common.chop.FellTreeResult")
                                    .getConstructor(
                                            Level.class,
                                            Class.forName("ht.treechop.api.TreeData"),
                                            boolean.class,
                                            Collection.class)
                                    .newInstance(l, tree, false, chops);
                    result.getClass()
                            .getMethod(
                                    "apply",
                                    BlockPos.class,
                                    net.minecraft.server.level.ServerPlayer.class,
                                    ItemStack.class)
                            .invoke(result, root, agent, cargo.getItem(0));
                    // TreeChop leaves the target block to its caller, as vanilla's break handler
                    // does.
                    if (allowed.stream()
                            .filter(p -> !p.equals(root))
                            .allMatch(p -> l.getBlockState(p).isAir()))
                        Class.forName("ht.treechop.common.util.LevelUtil")
                                .getMethod(
                                        "harvestBlock",
                                        net.minecraft.world.entity.Entity.class,
                                        Level.class,
                                        BlockPos.class,
                                        ItemStack.class,
                                        boolean.class)
                                .invoke(null, agent, l, root, cargo.getItem(0), false);
                } else {
                    var apply =
                            chopType.getMethod(
                                    "apply",
                                    Level.class,
                                    net.minecraft.world.entity.player.Player.class,
                                    ItemStack.class,
                                    boolean.class);
                    for (var action : chops)
                        apply.invoke(action, l, agent, cargo.getItem(0), false);
                }
            } finally {
                CAPTURE.remove();
                agent.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
            if (!cargo.getItem(0).isEmpty())
                cargo.getItem(0).hurtAndBreak(1, n, EquipmentSlot.MAINHAND);
            cargo.setChanged();
            return fell && allowed.stream().allMatch(p -> l.getBlockState(p).isAir())
                    ? Result.FELLED
                    : Result.PROGRESS;
        } catch (ReflectiveOperationException | LinkageError e) {
            fail(e);
            return Result.BLOCKED;
        }
    }

    private TreeChopCompat() {}
}
