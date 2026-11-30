package org.Azkerash.riftfall.justice;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import org.Azkerash.riftfall.construction.*;

import java.util.*;

/** Native jail asset, evidence inventory and layout-migration verification; never package. */
@EventBusSubscriber(modid = "riftfall")
public class JailInteriorVerification {
    static int ticks;
    static ServerPlayer a, b;
    static EvidenceVault old, vault;
    static BlockPos origin = new BlockPos(80, -60, 80),
            center = origin.offset(10, 1, 12),
            side = origin.offset(16, 1, 13);
    static BlockPos corner = center.offset(2, 1, -2);
    static CompoundTag evidence;
    static ItemStack sword;

    static void check(boolean v, String message) {
        if (!v) throw new AssertionError(message);
    }

    static int count(ServerPlayer player, Item item) {
        int n = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++)
            if (player.getInventory().getItem(i).is(item))
                n += player.getInventory().getItem(i).getCount();
        return n;
    }

    static void drain(ChestMenu menu, ServerPlayer player) {
        for (int i = 0; i < 54; i++) menu.quickMoveStack(player, i);
        menu.removed(player);
    }

    @SubscribeEvent
    public static void setup(ServerStartedEvent event) {
        if (!Boolean.getBoolean("riftfall.jailInteriorQA")) return;
        var l = event.getServer().overworld();
        event.getServer().tickRateManager().setTickRate(100);
        l.setDayTime(6000);
        l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, event.getServer());
        l.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, event.getServer());
        for (int x = 4; x <= 9; x++) for (int z = 4; z <= 8; z++) l.setChunkForced(x, z, true);
        VillageSurface.authorized(
                () -> {
                    for (int x = 70; x <= 140; x++)
                        for (int z = 70; z <= 120; z++) {
                            for (int y = -63; y <= -60; y++)
                                l.setBlock(
                                        new BlockPos(x, y, z), Blocks.DIRT.defaultBlockState(), 2);
                            for (int y = -59; y <= -43; y++)
                                l.setBlock(
                                        new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                        }
                    var id = ResourceLocation.parse("riftfall:village/plains/jailhouse");
                    var template = l.getStructureManager().getOrCreate(id);
                    template.placeInWorld(
                            l,
                            origin,
                            origin,
                            new StructurePlaceSettings().setIgnoreEntities(true),
                            l.random,
                            3);
                    check(
                            l.getBlockEntity(side) instanceof EvidenceVault,
                            "Missing wall-side evidence chest");
                    check(l.getBlockState(center).isAir(), "Chest still occupies the corridor");
                    check(
                            l.getBlockState(corner).getValue(IronBarsBlock.NORTH)
                                    && l.getBlockState(corner).getValue(IronBarsBlock.EAST),
                            "New template has disconnected bars");
                    l.setBlock(
                            corner,
                            Blocks.IRON_BARS.defaultBlockState(),
                            18); // Saved legacy disconnected state.
                    l.setBlock(center, JusticeContent.VAULT.get().defaultBlockState(), 3);
                    old = (EvidenceVault) l.getBlockEntity(center);
                    var descriptor = new CompoundTag();
                    descriptor.putString("Kind", "jailhouse");
                    descriptor.putString("Template", id.toString());
                    descriptor.putLong("Origin", origin.asLong());
                    descriptor.putString("Rotation", "NONE");
                    descriptor.putIntArray("Bounds", new int[] {80, -60, 80, 100, -50, 105});
                    var buildings = new CompoundTag();
                    buildings.put("jailhouse", descriptor);
                    VillageConstructionData.get(l).village(919).put("Buildings", buildings);
                    var hall = ResourceLocation.parse("riftfall:village/plains/association");
                    var hallAt = new BlockPos(110, -60, 80);
                    l.getStructureManager()
                            .getOrCreate(hall)
                            .placeInWorld(
                                    l,
                                    hallAt,
                                    hallAt,
                                    new StructurePlaceSettings().setIgnoreEntities(true),
                                    l.random,
                                    3);
                    for (int x : new int[] {-1, 1}) {
                        var base = hallAt.offset(12 + x, 1, 6);
                        check(
                                l.getBlockState(base).is(Blocks.BOOKSHELF)
                                        && l.getBlockState(base.above()).is(Blocks.BOOKSHELF),
                                "Carpet removed bookcase support");
                    }
                    return true;
                });
        for (var rotation : Rotation.values()) {
            var facing = rotation.rotate(Direction.SOUTH);
            var state =
                    JusticeContent.VAULT
                            .get()
                            .defaultBlockState()
                            .setValue(EvidenceVaultBlock.FACING, facing);
            var legacy = new EvidenceVault(center, state);
            var moved =
                    new EvidenceVault(
                            center.relative(facing.getCounterClockWise(), 6).relative(facing, 1),
                            state.setValue(EvidenceVaultBlock.WALL_SIDE, true));
            check(
                    legacy.cell(0).equals(moved.cell(0))
                            && legacy.cell(1).equals(moved.cell(1))
                            && legacy.exit().equals(moved.exit()),
                    "Rotated cells moved with chest");
        }
        a = FakePlayerFactory.get(l, new GameProfile(UUID.randomUUID(), "EvidenceA"));
        b = FakePlayerFactory.get(l, new GameProfile(UUID.randomUUID(), "EvidenceB"));
        a.moveTo(side.getX() + .5, side.getY(), side.getZ() + 1.5, 0, 0);
        b.moveTo(a.position());
        a.getInventory().clearContent();
        b.getInventory().clearContent();
        sword = new ItemStack(Items.IRON_SWORD);
        sword.set(DataComponents.CUSTOM_NAME, Component.literal("Custody QA Blade"));
        a.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 3));
        a.getInventory().setItem(10, sword.copy());
        b.getInventory().setItem(9, new ItemStack(Items.EMERALD, 7));
        old.confiscate(a, 0, l.getGameTime() + 100);
        old.confiscate(b, 1, l.getGameTime());
        check(
                count(a, Items.DIAMOND) == 0 && count(b, Items.EMERALD) == 0,
                "Confiscation did not remove goods");
        check(!old.accessible(a), "Sentence lock bypassed");
        evidence = old.saveWithoutMetadata(l.registryAccess()).getCompound("Evidence").copy();
        System.out.println(
                "JAIL_INTERIOR_SETUP passed=true wallSide=true connectedTemplate=true"
                    + " supportedBookcases=true rotatedCells=true realConfiscation=true");
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (!Boolean.getBoolean("riftfall.jailInteriorQA") || old == null) return;
        ticks++;
        var l = event.getServer().overworld();
        if (ticks == 40) {
            check(
                    l.getBlockState(corner).getValue(IronBarsBlock.NORTH)
                            && l.getBlockState(corner).getValue(IronBarsBlock.EAST),
                    "Legacy bars were not refreshed");
            String town = JailService.town(old);
            check(old.migrateLayout(), "Existing chest layout migration failed");
            vault = (EvidenceVault) l.getBlockEntity(side);
            check(l.getBlockState(center).isAir() && vault != null, "Old chest not moved");
            check(
                    vault.saveWithoutMetadata(l.registryAccess())
                            .getCompound("Evidence")
                            .equals(evidence),
                    "Migration changed prisoner records");
            check(
                    JailLocations.get(l).resolve(center).equals(side),
                    "Saved jail address not redirected");
            check(JailService.town(vault).equals(town), "Town identity changed");
            check(JailService.nearby(l, center) == vault, "Moved jail not discoverable");
            check(!vault.accessible(a) && vault.accessible(b), "Migration changed sentence locks");
            check(
                    vault.getBlockState().getRenderShape() == RenderShape.ENTITYBLOCK_ANIMATED,
                    "Static mesh still renders over chest");
            vault.triggerEvent(1, 1);
            for (int i = 0; i < 20; i++) vault.tickLid();
            check(vault.getOpenNess(1) > .99, "Lid did not open");
            vault.triggerEvent(1, 0);
            for (int i = 0; i < 20; i++) vault.tickLid();
            check(vault.getOpenNess(1) < .01, "Lid did not close");
            System.out.println(
                    "JAIL_MIGRATION passed=true recordsExact=true offlineAddressRedirect=true"
                        + " townPreserved=true legacyBars=true lidAnimation=true");
        }
        if (ticks == 140) {
            check(vault.accessible(a), "Expired sentence remains locked");
            var menu = vault.menu(1, a.getInventory());
            check(
                    menu.slots.size() == 90 && !menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)),
                    "Normal chest menu or withdrawal restriction missing");
            check(menu.stillValid(a), "Owner cannot open nearby evidence inventory");
            var goods = menu.getContainer();
            check(
                    goods.getItem(0).is(Items.DIAMOND) && goods.getItem(0).getCount() == 3,
                    "Wrong prisoner items shown");
            var one = goods.removeItem(0, 1);
            check(a.getInventory().add(one), "Partial withdrawal could not fit");
            menu.removed(a);
            vault.loadWithComponents(
                    vault.saveWithoutMetadata(l.registryAccess()), l.registryAccess());
            drain(vault.menu(2, a.getInventory()), a);
            check(
                    count(a, Items.DIAMOND) == 3 && count(a, Items.IRON_SWORD) == 1,
                    "Withdrawals duplicated/lost goods");
            boolean same = false;
            for (int i = 0; i < a.getInventory().getContainerSize(); i++)
                same |= ItemStack.isSameItemSameComponents(sword, a.getInventory().getItem(i));
            check(
                    same && !vault.hasEvidence(a) && vault.hasEvidence(b),
                    "Components lost or another prisoner's evidence removed");
            var tag = vault.saveWithoutMetadata(l.registryAccess());
            var records = tag.getCompound("Evidence");
            var bulk = new CompoundTag();
            var list = new ListTag();
            for (int i = 0; i < 60; i++) {
                var row = new CompoundTag();
                row.put("Stack", new ItemStack(Items.GOLD_NUGGET).save(l.registryAccess()));
                row.putString("Curio", "");
                row.putInt("Slot", -1);
                list.add(row);
            }
            bulk.put("Goods", list);
            bulk.putLong("Until", 0);
            bulk.putInt("Cell", 0);
            records.put(a.getStringUUID(), bulk);
            vault.loadWithComponents(tag, l.registryAccess());
            drain(vault.menu(3, a.getInventory()), a);
            check(
                    count(a, Items.GOLD_NUGGET) == 54 && vault.hasEvidence(a),
                    "Overflow records lost");
            drain(vault.menu(4, a.getInventory()), a);
            check(
                    count(a, Items.GOLD_NUGGET) == 60 && !vault.hasEvidence(a),
                    "Remaining evidence could not be recovered");
            drain(vault.menu(5, b.getInventory()), b);
            check(
                    count(b, Items.EMERALD) == 7 && !vault.hasEvidence(b),
                    "Prisoner isolation failed");
            System.out.println(
                    "JAIL_INTERIOR_RESULT passed=true normalChestMenu=true ownerOnly=true lock=true"
                        + " partialSave=true exactComponents=true overflow=60 noDuplication=true"
                        + " migration=true");
            event.getServer().halt(false);
        }
        if (ticks > 500) throw new AssertionError("Jail UI verification stalled");
    }
}
