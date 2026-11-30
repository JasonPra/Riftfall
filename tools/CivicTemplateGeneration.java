package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.SharedConstants;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.nio.file.*;
import java.util.*;

/**
 * Asset tool only: temporarily compile under the matching source package, run a development server
 * with -Driftfall.civicTemplates=true -Driftfall.projectRoot=/absolute/repository/path, then remove
 * the temporary source and clean the build before packaging. Never ship this subscriber.
 */
@EventBusSubscriber(modid = "riftfall")
public final class CivicTemplateGeneration {
    @SubscribeEvent
    public static void generate(ServerStartedEvent event) throws Exception {
        if (!Boolean.getBoolean("riftfall.civicTemplates")) return;
        for (String style : VillageAssociations.STYLES)
            for (var kind : CivicPlots.Kind.values()) {
                if (Boolean.getBoolean("riftfall.interiorTemplates")
                        && kind != CivicPlots.Kind.JAIL
                        && kind != CivicPlots.Kind.ASSOCIATION) continue;
                if (Boolean.getBoolean("riftfall.minerTemplates") && kind != CivicPlots.Kind.MINER)
                    continue;
                if (Boolean.getBoolean("riftfall.masonTemplates") && kind != CivicPlots.Kind.MASON)
                    continue;
                if (Boolean.getBoolean("riftfall.warehouseTemplates")
                        && kind != CivicPlots.Kind.WAREHOUSE) continue;
                if (Boolean.getBoolean("riftfall.builderTemplates")
                        && kind != CivicPlots.Kind.BUILDER) continue;
                if (Boolean.getBoolean("riftfall.smithTemplates") && kind != CivicPlots.Kind.SMITHY)
                    continue;
                var layout = new LinkedHashMap<BlockPos, BlockState>();
                BlockPos base;
                int width, height, depth;
                if (kind == CivicPlots.Kind.ASSOCIATION) {
                    base = new BlockPos(12, 1, 12);
                    width = 25;
                    height = 11;
                    depth = 31;
                    AdventurersAssociation.plan(layout::put, base);
                    for (int x = 0; x <= 24; x++)
                        for (int z = 21; z <= 30; z++) {
                            layout.put(
                                    new BlockPos(x, 0, z),
                                    (x == 0 || x == 24 || z == 30
                                                    ? Blocks.STONE_BRICKS
                                                    : Blocks.COARSE_DIRT)
                                            .defaultBlockState());
                            for (int y = 1; y <= 5; y++)
                                layout.put(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                        }
                    layout.put(new BlockPos(12, 1, 25), Blocks.BELL.defaultBlockState());
                    for (int z = 21; z <= 30; z++)
                        for (int x = 11; x <= 13; x++)
                            layout.put(new BlockPos(x, 0, z), Blocks.DIRT_PATH.defaultBlockState());
                } else if (kind == CivicPlots.Kind.SMITHY) {
                    base = new BlockPos(10, 1, 10);
                    width = 21;
                    height = 11;
                    depth = 25;
                    SmithingWorkshop.plan(layout::put, base);
                } else if (kind == CivicPlots.Kind.WAREHOUSE) {
                    base = new BlockPos(12, 1, 10);
                    width = 25;
                    height = 13;
                    depth = 25;
                    Warehouse.plan(layout::put, base);
                } else if (kind == CivicPlots.Kind.JAIL) {
                    base = new BlockPos(10, 1, 12);
                    width = 21;
                    height = 11;
                    depth = 26;
                    Jailhouse.plan(layout::put, base);
                } else {
                    base = new BlockPos(6, 1, 6);
                    width = 13;
                    height = 9;
                    depth = 15;
                    if (kind == CivicPlots.Kind.MASON) {
                        width = 21;
                        MasonsQuarry.plan(layout::put, base);
                    } else if (kind == CivicPlots.Kind.MINER) MinersLodge.plan(layout::put, base);
                    else if (kind == CivicPlots.Kind.FORESTER) ForestersHut.plan(layout::put, base);
                    else BuildersHut.plan(layout::put, base);
                }
                var root = new CompoundTag();
                root.putInt(
                        "DataVersion",
                        SharedConstants.getCurrentVersion().getDataVersion().getVersion());
                root.put("size", ints(width, height, depth));
                var palette = new ListTag();
                var blocks = new ListTag();
                var states = new LinkedHashMap<BlockState, Integer>();
                for (var entry : layout.entrySet()) {
                    var state = restyle(entry.getValue(), style);
                    var pos = entry.getKey();
                    if (pos.getX() < 0
                            || pos.getY() < 0
                            || pos.getZ() < 0
                            || pos.getX() >= width
                            || pos.getY() >= height
                            || pos.getZ() >= depth)
                        throw new AssertionError("Template bounds " + kind + " " + pos);
                    var b = new CompoundTag();
                    b.put("pos", ints(pos.getX(), pos.getY(), pos.getZ()));
                    int index =
                            states.computeIfAbsent(
                                    state,
                                    s -> {
                                        palette.add(NbtUtils.writeBlockState(s));
                                        return palette.size() - 1;
                                    });
                    b.putInt("state", index);
                    if (state.getBlock() instanceof WallSignBlock) {
                        String line1, line2;
                        if (kind == CivicPlots.Kind.ASSOCIATION && pos.getZ() == base.getZ() - 1) {
                            line1 = pos.getX() < base.getX() ? "APPRAISAL" : "RECEIVING";
                            line2 = pos.getX() < base.getX() ? "EXAMINATION" : "STOCK & DELIVERY";
                        } else if (kind == CivicPlots.Kind.ASSOCIATION) {
                            line1 = "ADVENTURERS";
                            line2 = "ASSOCIATION";
                        } else if (kind == CivicPlots.Kind.JAIL) {
                            line1 = "TOWN WATCH";
                            line2 = "JAILHOUSE";
                        } else if (kind == CivicPlots.Kind.FORESTER) {
                            line1 = "FORESTER";
                            line2 = "WOODLAND & SUPPLIES";
                        } else if (kind == CivicPlots.Kind.SMITHY) {
                            line1 = "SMITHING WORKSHOP";
                            line2 = "FORGE & STORES";
                        } else if (kind == CivicPlots.Kind.WAREHOUSE) {
                            line1 = "WAREHOUSE";
                            line2 = pos.getX() < 10 ? "RECEIVING" : "DISPATCH & STORES";
                        } else if (kind == CivicPlots.Kind.MASON) {
                            line1 = "MASON";
                            line2 = "CUTTING & QUARRY";
                        } else if (kind == CivicPlots.Kind.MINER) {
                            line1 = "MINERS";
                            line2 = "TOOLS & ORE";
                        } else {
                            line1 = "ARCHITECT";
                            line2 = "WORKSHOP";
                        }
                        var tag = new CompoundTag();
                        tag.putString("id", "minecraft:sign");
                        var text =
                                new SignText()
                                        .setColor(DyeColor.YELLOW)
                                        .setHasGlowingText(true)
                                        .setMessage(0, Component.literal(line1))
                                        .setMessage(1, Component.literal(line2));
                        tag.put(
                                "front_text",
                                SignText.DIRECT_CODEC
                                        .encodeStart(
                                                event.getServer()
                                                        .registryAccess()
                                                        .createSerializationContext(
                                                                NbtOps.INSTANCE),
                                                text)
                                        .getOrThrow());
                        b.put("nbt", tag);
                    }
                    blocks.add(b);
                }
                root.put("palette", palette);
                root.put("blocks", blocks);
                var entities = new ListTag();
                if (kind == CivicPlots.Kind.ASSOCIATION) {
                    entities.add(resident("RECEPTIONIST", base.offset(0, 0, -1), style));
                    entities.add(resident("QUARTERMASTER", base.offset(5, 0, 0), style));
                    entities.add(resident("APPRAISER", base.offset(-4, 0, -6), style));
                    entities.add(resident("GUARD", base.offset(0, 0, 5), style));
                } else if (kind == CivicPlots.Kind.JAIL) {
                    entities.add(resident("GUARD", base.offset(-4, 0, 5), style));
                    entities.add(resident("RANGER", base.offset(4, 0, 5), style));
                } else if (kind == CivicPlots.Kind.BUILDER)
                    entities.add(resident("ARCHITECT", base, style));
                root.put("entities", entities);
                var path =
                        Path.of(
                                System.getProperty("riftfall.projectRoot", ".."),
                                "src/main/resources/data/riftfall/structure/village",
                                style,
                                kind.path + ".nbt");
                Files.createDirectories(path.getParent());
                NbtIo.writeCompressed(root, path);
                System.out.println(
                        "CIVIC_TEMPLATE " + style + " " + kind.path + " blocks=" + blocks.size());
            }
        event.getServer().halt(false);
    }

    private static CompoundTag resident(String role, BlockPos p, String style) {
        var entry = new CompoundTag();
        var pos = new ListTag();
        pos.add(DoubleTag.valueOf(p.getX() + .5));
        pos.add(DoubleTag.valueOf((double) p.getY()));
        pos.add(DoubleTag.valueOf(p.getZ() + .5));
        entry.put("pos", pos);
        entry.put("blockPos", ints(p.getX(), p.getY(), p.getZ()));
        var nbt = new CompoundTag();
        nbt.putString("id", "riftfall:association_npc");
        nbt.putString("AssociationRole", role);
        if (role.equals("ARCHITECT")) {
            nbt.putString("id", "riftfall:village_resident");
            var job = new CompoundTag();
            job.putString("type", "minecraft:" + (style.equals("snowy") ? "snow" : style));
            job.putString("profession", "riftfall:architect");
            job.putInt("level", 1);
            nbt.put("VillagerData", job);
            nbt.putInt("Xp", 1);
        }
        nbt.putBoolean("PersistenceRequired", true);
        entry.put("nbt", nbt);
        return entry;
    }

    private static ListTag ints(int... values) {
        var out = new ListTag();
        for (int n : values) out.add(IntTag.valueOf(n));
        return out;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static BlockState restyle(BlockState state, String style) {
        Block replacement = null;
        var block = state.getBlock();
        if (style.equals("desert")) {
            if (block == Blocks.SPRUCE_PLANKS) replacement = Blocks.SMOOTH_SANDSTONE;
            else if (block == Blocks.SPRUCE_LOG || block == Blocks.STRIPPED_SPRUCE_LOG)
                replacement = Blocks.CUT_SANDSTONE;
            else if (block == Blocks.DARK_OAK_STAIRS || block == Blocks.SPRUCE_STAIRS)
                replacement = Blocks.SANDSTONE_STAIRS;
            else if (block == Blocks.DARK_OAK_SLAB || block == Blocks.SPRUCE_SLAB)
                replacement = Blocks.SANDSTONE_SLAB;
        } else if (style.equals("savanna")) {
            if (block == Blocks.SPRUCE_PLANKS) replacement = Blocks.ACACIA_PLANKS;
            else if (block == Blocks.SPRUCE_LOG) replacement = Blocks.ACACIA_LOG;
            else if (block == Blocks.STRIPPED_SPRUCE_LOG) replacement = Blocks.STRIPPED_ACACIA_LOG;
            else if (block == Blocks.DARK_OAK_STAIRS || block == Blocks.SPRUCE_STAIRS)
                replacement = Blocks.ACACIA_STAIRS;
            else if (block == Blocks.DARK_OAK_SLAB || block == Blocks.SPRUCE_SLAB)
                replacement = Blocks.ACACIA_SLAB;
        }
        if (replacement == null) return state;
        var result = replacement.defaultBlockState();
        for (var e : state.getValues().entrySet()) {
            Property property = e.getKey();
            if (result.hasProperty(property))
                result = result.setValue(property, (Comparable) e.getValue());
        }
        return result;
    }
}
