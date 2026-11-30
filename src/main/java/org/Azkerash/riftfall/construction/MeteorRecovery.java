package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.*;

/** Exact before/after provenance for the installed radius-two/three crater generators. */
@EventBusSubscriber(modid = "riftfall")
public final class MeteorRecovery {
    private record Before(BlockPos pos, long village, BlockState state) {}

    public static <T> T track(ServerLevel level, Vec3 at, java.util.function.Supplier<T> crater) {
        var ground = BlockPos.containing(at).below();
        var before = new ArrayList<Before>();
        for (var p : BlockPos.betweenClosed(ground.offset(-4, -4, -4), ground.offset(4, 2, 4))) {
            if (!level.hasChunkAt(p)) continue;
            Long village = VillageDamage.managed(level, p);
            if (village != null)
                before.add(new Before(p.immutable(), village, level.getBlockState(p)));
        }
        try {
            return crater.get();
        } finally {
            record(level, ground, before);
        }
    }

    private static CompoundTag impacts(CompoundTag root) {
        if (!root.contains("MeteorImpacts")) root.put("MeteorImpacts", new CompoundTag());
        return root.getCompound("MeteorImpacts");
    }

    private static void record(ServerLevel level, BlockPos ground, List<Before> before) {
        var grouped = new LinkedHashMap<Long, List<Before>>();
        for (var b : before)
            if (level.getBlockState(b.pos()) != b.state())
                grouped.computeIfAbsent(b.village(), v -> new ArrayList<>()).add(b);
        var data = VillageConstructionData.get(level);
        for (var group : grouped.entrySet()) {
            var root = data.village(group.getKey());
            var impact = new CompoundTag();
            impact.putLong("Ground", ground.asLong());
            impact.putLong("At", level.getGameTime());
            var deposits = new CompoundTag();
            var repairs = new ListTag();
            for (var b : group.getValue()) {
                var now = level.getBlockState(b.pos());
                String key = Long.toString(b.pos().asLong());
                if (!b.state().isAir()
                        && !b.state().is(Blocks.BEDROCK)
                        && b.state().getFluidState().isEmpty()) {
                    var damage = root.getCompound("Damage");
                    if (!damage.contains(key) && damage.size() < 8192) {
                        var entry = new CompoundTag();
                        entry.putLong("Pos", b.pos().asLong());
                        entry.put("State", NbtUtils.writeBlockState(b.state()));
                        damage.put(key, entry);
                        root.put("Damage", damage);
                    }
                    repairs.add(StringTag.valueOf(key));
                }
                if (now.getBlock() != b.state().getBlock()
                        && !now.isAir()
                        && now.getFluidState().isEmpty()
                        && level.getBlockEntity(b.pos()) == null) {
                    var entry = new CompoundTag();
                    entry.putLong("Pos", b.pos().asLong());
                    entry.put("State", NbtUtils.writeBlockState(now));
                    deposits.put(key, entry);
                }
            }
            impact.put("Deposits", deposits);
            impact.put("Repairs", repairs);
            impact.putBoolean("Salvaged", deposits.isEmpty());
            impacts(root).put(UUID.randomUUID().toString(), impact);
            data.setDirty();
        }
    }

    public static Collection<CompoundTag> pending(ServerLevel level, long village) {
        var out = new ArrayList<CompoundTag>();
        var root = VillageConstructionData.get(level).village(village);
        var all = impacts(root);
        for (String id : new ArrayList<>(all.getAllKeys())) {
            var r = all.getCompound(id);
            refresh(level, r);
            if (!r.getBoolean("Salvaged")) out.add(r);
            else if (r.getList("Repairs", Tag.TAG_STRING).stream()
                    .noneMatch(t -> root.getCompound("Damage").contains(t.getAsString()))) {
                all.remove(id);
                VillageConstructionData.get(level).setDirty();
            }
        }
        out.sort(Comparator.comparingLong(r -> r.getLong("At")));
        return out;
    }

    public static void refresh(ServerLevel level, CompoundTag impact) {
        boolean pending = false;
        for (String id : impact.getCompound("Deposits").getAllKeys()) {
            var d = impact.getCompound("Deposits").getCompound(id);
            if (d.getBoolean("Done")) continue;
            var p = BlockPos.of(d.getLong("Pos"));
            if (!level.hasChunkAt(p)) {
                pending = true;
                continue;
            }
            var expected =
                    NbtUtils.readBlockState(
                            level.registryAccess()
                                    .lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK),
                            d.getCompound("State"));
            if (level.getBlockState(p) != expected) {
                d.putBoolean("Done", true);
                VillageConstructionData.get(level).setDirty();
            } else pending = true;
        }
        if (!pending && !impact.getBoolean("Salvaged")) {
            impact.putBoolean("Salvaged", true);
            impact.remove("Miner");
            VillageConstructionData.get(level).setDirty();
        }
    }

    /** Mining a last deposit must not commit its empty cell as the new terrain blueprint. */
    public static boolean preservesGround(
            ServerLevel level, long village, BlockPos pos, BlockState now) {
        var root = VillageConstructionData.get(level).village(village);
        var original = root.getCompound("Damage").getCompound(Long.toString(pos.asLong()));
        if (original.isEmpty()) return false;
        var state =
                NbtUtils.readBlockState(
                        level.holderLookup(net.minecraft.core.registries.Registries.BLOCK),
                        original.getCompound("State"));
        if (ConstructionMaterials.matches(now, state)) return false;
        for (String id : root.getCompound("MeteorImpacts").getAllKeys())
            for (var key :
                    root.getCompound("MeteorImpacts")
                            .getCompound(id)
                            .getList("Repairs", Tag.TAG_STRING))
                if (key.getAsString().equals(Long.toString(pos.asLong()))) return true;
        return false;
    }

    public static boolean blocksRepair(ServerLevel level, long village, BlockPos pos) {
        var all = impacts(VillageConstructionData.get(level).village(village));
        String key = Long.toString(pos.asLong());
        for (String id : all.getAllKeys()) {
            var impact = all.getCompound(id);
            refresh(level, impact);
            if (impact.getBoolean("Salvaged")) continue;
            for (var t : impact.getList("Repairs", Tag.TAG_STRING))
                if (t.getAsString().equals(key)) return true;
        }
        return false;
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void playerPlaced(BlockEvent.EntityPlaceEvent event) {
        if (event.isCanceled()
                || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof net.minecraft.world.entity.player.Player)) return;
        for (var root : VillageConstructionData.get(level).records().values())
            for (String id : root.getCompound("MeteorImpacts").getAllKeys()) {
                var impact = root.getCompound("MeteorImpacts").getCompound(id);
                String key = Long.toString(event.getPos().asLong());
                var d = impact.getCompound("Deposits").getCompound(key);
                if (!d.isEmpty()) d.putBoolean("Done", true);
                for (var t : impact.getList("Repairs", Tag.TAG_STRING))
                    if (t.getAsString().equals(key)
                            && (VillageProperty.playerLand(level, event.getPos())
                                    || VillageSurface.workstation(level, event.getPlacedBlock())))
                        root.getCompound("Damage").remove(key);
                VillageConstructionData.get(level).setDirty();
            }
    }

    public static void harvested(ServerLevel level, CompoundTag deposit) {
        deposit.putBoolean("Done", true);
        VillageConstructionData.get(level).setDirty();
    }

    private MeteorRecovery() {}
}
