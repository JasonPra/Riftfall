package org.Azkerash.riftfall.construction;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.phys.*;

import org.Azkerash.riftfall.compat.worldgen.VillageRoads;
import org.Azkerash.riftfall.construction.binding.*;
import org.Azkerash.riftfall.quest.QuestChains;

import java.util.*;

/** Preparation, intact transport and ground repair are phases of one shared construction job. */
public final class RelocationJobs {
    static final String KEY = "Relocation";

    public static boolean active(CompoundTag project) {
        return project.contains(KEY);
    }

    static CompoundTag state(CompoundTag project) {
        return project.getCompound(KEY);
    }

    static String phase(CompoundTag project) {
        return state(project).getString("Phase");
    }

    public static BoundingBox box(CompoundTag r, String key) {
        var b = r.getIntArray(key);
        return new BoundingBox(b[0], b[1], b[2], b[3], b[4], b[5]);
    }

    static IntArrayTag tag(BoundingBox b) {
        return new IntArrayTag(
                new int[] {b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()});
    }

    static Iterable<BlockPos> positions(BoundingBox b) {
        return BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ());
    }

    static boolean overlap(BoundingBox a, BoundingBox b) {
        return a.minX() <= b.maxX()
                && a.maxX() >= b.minX()
                && a.minZ() <= b.maxZ()
                && a.maxZ() >= b.minZ();
    }

    public static boolean request(
            Mob architect, String building, BlockPos destinationAnchor, Rotation turn) {
        if (!(architect.level() instanceof ServerLevel level)
                || !ConstructionSites.hasWorkshop(architect)) return false;
        var root = ConstructionSites.root(architect);
        var original = root.getCompound("Buildings").getCompound(building);
        if (original.isEmpty()
                || ConstructionSites.records(root).stream()
                        .anyMatch(
                                s ->
                                        s.getCompound("Project")
                                                .getString("BuildingKey")
                                                .equals(building))) return false;
        var template = ArchitectProjects.template(architect, original);
        var source =
                template.getBoundingBox(
                        new StructurePlaceSettings()
                                .setRotation(Rotation.valueOf(original.getString("Rotation"))),
                        BlockPos.of(original.getLong("Origin")));
        var anchor = BlueprintGrid.anchor(source);
        var target = BlueprintGrid.transform(source, anchor, destinationAnchor, turn);
        if (overlap(source, target) || ConstructionSites.reserved(level, root, target))
            return false;
        for (String key : root.getCompound("Buildings").getAllKeys()) {
            var b = root.getCompound("Buildings").getCompound(key);
            if (key.equals(building) || !b.contains("Bounds")) continue;
            if (overlap(box(b, "Bounds"), target)) return false;
        }
        var supports = new ArrayList<BlockPos>();
        var clearance = new ArrayList<BlockPos>();
        for (var pos : positions(source))
            if (!level.hasChunkAt(pos)
                    || !level.areEntitiesLoaded(
                            new net.minecraft.world.level.ChunkPos(pos).toLong())
                    || level.getBlockState(pos).getDestroySpeed(level, pos) < 0) return false;
        for (var pos : positions(target)) {
            if (!level.hasChunkAt(pos)
                    || !level.areEntitiesLoaded(
                            new net.minecraft.world.level.ChunkPos(pos).toLong())
                    || level.getBlockEntity(pos) != null
                    || !level.getFluidState(pos).isEmpty()
                    || !VillageRoads.natural(level.getBlockState(pos))) return false;
            if (!level.getBlockState(pos).isAir()) clearance.add(pos.immutable());
            if (pos.getY() == target.minY()) {
                var bottom = pos.below();
                int depth = 0;
                while (!level.getBlockState(bottom).isFaceSturdy(level, bottom, Direction.UP)) {
                    if (++depth > 8
                            || !level.getFluidState(bottom).isEmpty()
                            || !VillageRoads.natural(level.getBlockState(bottom))
                            || level.getBlockEntity(bottom) != null) return false;
                    supports.add(bottom.immutable());
                    bottom = bottom.below();
                }
            }
        }
        var r = new CompoundTag();
        r.put("Original", original.copy());
        r.put("SourceBounds", tag(source));
        r.put("TargetBounds", tag(target));
        r.putLong("SourceAnchor", anchor.asLong());
        r.putLong("DestinationAnchor", destinationAnchor.asLong());
        r.putString("Turn", turn.name());
        r.putString("Phase", "foundation");
        r.putString("BuildingKey", building);
        r.putBoolean("Ritual", anchor.distSqr(destinationAnchor) > 32 * 32);
        if (!r.getBoolean("Ritual")) {
            int padding = Math.max(source.getXSpan(), source.getZSpan()) / 2 + 3;
            r.put(
                    "TransitBounds",
                    tag(
                            new BoundingBox(
                                    Math.min(source.minX(), target.minX()) - padding,
                                    Math.min(source.minY(), target.minY()),
                                    Math.min(source.minZ(), target.minZ()) - padding,
                                    Math.max(source.maxX(), target.maxX()) + padding,
                                    level.getMaxBuildHeight() - 1,
                                    Math.max(source.maxZ(), target.maxZ()) + padding)));
        }
        var p =
                ArchitectProjects.descriptor(
                        ResourceLocation.parse("riftfall:relocation"),
                        original.getString("Kind"),
                        destinationAnchor,
                        Rotation.NONE);
        p.put(KEY, r);
        p.putString("BuildingKey", building);
        p.putBoolean("Approved", true);
        var preparation =
                new LinkedHashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
        for (var cell : supports) preparation.put(cell, Blocks.COBBLESTONE.defaultBlockState());
        for (var cell : clearance) preparation.put(cell, Blocks.AIR.defaultBlockState());
        writeInline(p, preparation, destinationAnchor);
        p.putBoolean("Renovation", true);
        ConstructionSites.enqueue(
                level,
                architect.getPersistentData().getLong("BuilderVillage"),
                p,
                ConstructionJobQueue.REPAIR,
                null);
        return true;
    }

    static boolean makeRoom(Mob npc, StructureTemplate desired) {
        var root = ConstructionSites.root(npc);
        var level = (ServerLevel) npc.level();
        if (!ConstructionSites.hasWorkshop(npc)
                || root.getLong("LastSpaceSurvey") + 200 > level.getGameTime()
                || ConstructionSites.records(root).stream()
                        .anyMatch(s -> active(s.getCompound("Project")))) return false;
        root.putLong("LastSpaceSurvey", level.getGameTime());
        var village = ArchitectProjects.start(level, ArchitectConstruction.home(npc));
        if (!village.isValid()) return false;
        for (String key : root.getCompound("Buildings").getAllKeys()) {
            var old = root.getCompound("Buildings").getCompound(key);
            if (!old.getBoolean("Native")) continue;
            var t = ArchitectProjects.template(npc, old);
            var oldBox =
                    old.contains("Bounds")
                            ? box(old, "Bounds")
                            : t.getBoundingBox(
                                    new StructurePlaceSettings()
                                            .setRotation(
                                                    Rotation.valueOf(old.getString("Rotation"))),
                                    BlockPos.of(old.getLong("Origin")));
            var civic =
                    RuntimePlots.find(
                            level,
                            village,
                            desired,
                            b -> {
                                if (ConstructionSites.reserved(level, root, b)) return false;
                                for (String other : root.getCompound("Buildings").getAllKeys()) {
                                    if (other.equals(key)) continue;
                                    var d = root.getCompound("Buildings").getCompound(other);
                                    if (d.contains("Bounds") && overlap(box(d, "Bounds"), b))
                                        return false;
                                }
                                return true;
                            },
                            oldBox);
            if (civic == null) continue;
            var future =
                    desired.getBoundingBox(
                            new StructurePlaceSettings().setRotation(civic.rotation()),
                            civic.origin());
            var site =
                    RuntimePlots.find(
                            level,
                            village,
                            t,
                            b ->
                                    !ConstructionSites.reserved(level, root, b)
                                            && !overlap(future, b));
            if (site == null) continue;
            var source =
                    t.getBoundingBox(
                            new StructurePlaceSettings()
                                    .setRotation(Rotation.valueOf(old.getString("Rotation"))),
                            BlockPos.of(old.getLong("Origin")));
            var turn =
                    Rotation.values()[
                            Math.floorMod(
                                    site.rotation().ordinal()
                                            - Rotation.valueOf(old.getString("Rotation")).ordinal(),
                                    4)];
            var relative =
                    BlueprintGrid.transform(
                            source, BlueprintGrid.anchor(source), BlockPos.ZERO, turn);
            var intended =
                    t.getBoundingBox(
                            new StructurePlaceSettings().setRotation(site.rotation()),
                            site.origin());
            var anchor =
                    new BlockPos(
                            intended.minX() - relative.minX(),
                            intended.minY() - relative.minY(),
                            intended.minZ() - relative.minZ());
            if (request(npc, key, anchor, turn)) return true;
        }
        return false;
    }

    static void inline(
            CompoundTag p,
            List<BlockPos> cells,
            net.minecraft.world.level.block.state.BlockState material,
            BlockPos fallback) {
        var map = new LinkedHashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
        for (var cell : cells) map.put(cell, material);
        writeInline(p, map, fallback);
    }

    static void writeInline(
            CompoundTag p,
            Map<BlockPos, net.minecraft.world.level.block.state.BlockState> cells,
            BlockPos fallback) {
        var origin =
                cells.isEmpty()
                        ? fallback
                        : new BlockPos(
                                cells.keySet().stream()
                                        .mapToInt(BlockPos::getX)
                                        .min()
                                        .orElseThrow(),
                                cells.keySet().stream()
                                        .mapToInt(BlockPos::getY)
                                        .min()
                                        .orElseThrow(),
                                cells.keySet().stream()
                                        .mapToInt(BlockPos::getZ)
                                        .min()
                                        .orElseThrow());
        var palette = new ListTag();
        var states = new ArrayList<net.minecraft.world.level.block.state.BlockState>();
        var blocks = new ListTag();
        int x = 1, y = 1, z = 1;
        for (var entry : cells.entrySet()) {
            var local = entry.getKey().subtract(origin);
            int index = states.indexOf(entry.getValue());
            if (index < 0) {
                index = states.size();
                states.add(entry.getValue());
                palette.add(NbtUtils.writeBlockState(entry.getValue()));
            }
            var e = new CompoundTag();
            e.putInt("state", index);
            e.put("pos", VillageDamage.ints(local.getX(), local.getY(), local.getZ()));
            blocks.add(e);
            x = Math.max(x, local.getX() + 1);
            y = Math.max(y, local.getY() + 1);
            z = Math.max(z, local.getZ() + 1);
        }
        var t = new CompoundTag();
        t.put("palette", palette);
        t.put("blocks", blocks);
        t.put("size", VillageDamage.ints(x, y, z));
        t.put("entities", new ListTag());
        p.put("Inline", t);
        p.putLong("Origin", origin.asLong());
        p.putString("Rotation", Rotation.NONE.name());
        p.putBoolean("Renovation", false);
        for (String key :
                List.of(
                        "Cursor",
                        "WorkDone",
                        "Scaffold",
                        "ScaffoldCursor",
                        "ScaffoldVersion",
                        "ScaffoldAccessUpgrade")) p.remove(key);
    }

    static void missing(Mob npc, CompoundTag p, String text) {
        p.putString("Missing", text);
        ArchitectProjects.dirty(npc);
    }

    static Vec3 point(BlockPos p) {
        return Vec3.atCenterOf(p);
    }

    static boolean crewOutside(Mob npc, BoundingBox source, BoundingBox target) {
        var crew = new ArrayList<Mob>();
        crew.add(npc);
        var other = ArchitectTeam.other(npc);
        if (other != null) crew.add(other);
        boolean ready = true;
        for (var worker : crew)
            if ((worker.getBoundingBox().intersects(AABB.of(source).inflate(.6))
                    || worker.getBoundingBox().intersects(AABB.of(target).inflate(.6)))) {
                ready = false;
                BlockPos exit =
                        source.getCenter()
                                .atY(source.minY())
                                .offset(
                                        source.getXSpan() / 2 + 3,
                                        0,
                                        ArchitectTeam.leader(worker) ? 0 : 2);
                exit =
                        exit.atY(
                                worker.level()
                                        .getHeight(
                                                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                                exit.getX(),
                                                exit.getZ()));
                worker.getNavigation().moveTo(exit.getX() + .5, exit.getY(), exit.getZ() + .5, 1);
            }
        if (ready) for (var worker : crew) worker.getNavigation().stop();
        return ready;
    }

    /**
     * Called every goal tick so a lifted building moves smoothly rather than in work-cadence jumps.
     */
    static boolean motion(Mob npc) {
        var p = ArchitectProjects.record(npc).getCompound("Project");
        if (!active(p) || phase(p).equals("foundation") || phase(p).equals("restore")) return false;
        if (npc.hurtTime > 0) return true;
        var r = state(p);
        var level = (ServerLevel) npc.level();
        var source = box(r, "SourceBounds");
        var target = box(r, "TargetBounds");
        if (org.Azkerash.riftfall.gathering.Worksites.get(level).requestRelocation(target)) {
            missing(npc, p, "waiting for the forestry surveyor to move");
            return true;
        }
        if (!crewOutside(npc, source, target)
                || !ArchitectTeam.leader(npc) && ArchitectTeam.other(npc) != null) return true;
        var container = SubLevelContainer.getContainer(level);
        ServerSubLevel body = null;
        if (r.hasUUID("Body")) {
            var found = container.getSubLevel(r.getUUID("Body"));
            if (found instanceof ServerSubLevel b) body = b;
            else {
                missing(npc, p, "waiting for the bound building to load");
                return true;
            }
        }
        var anchor = BlockPos.of(r.getLong("SourceAnchor"));
        var destination = BlockPos.of(r.getLong("DestinationAnchor"));
        var turn = Rotation.valueOf(r.getString("Turn"));
        if (body == null) {
            int channel = r.getInt("Channel");
            if (channel < 60) {
                r.putInt("Channel", channel + 1);
                if (npc.tickCount % 10 == 0)
                    level.sendParticles(
                            net.minecraft.core.particles.ParticleTypes.ENCHANT,
                            npc.getX(),
                            npc.getY() + 1,
                            npc.getZ(),
                            8,
                            .4,
                            .6,
                            .4,
                            0);
                return true;
            }
            if (!clear(level, target)) {
                missing(npc, p, "clear the prepared destination before binding");
                return true;
            }
            if (!r.getBoolean("Ritual")) {
                double cruise = cruise(level, source, target);
                if (!Double.isFinite(cruise)) {
                    missing(npc, p, "a loaded, clear route above the village");
                    return true;
                }
                r.putDouble("Cruise", cruise);
            }
            holdClaims(npc, p);
            try {
                body = BlueprintBinding.bind(level, source, UUID.fromString(p.getString("Id")));
            } catch (IllegalArgumentException wait) {
                missing(npc, p, wait.getMessage());
                return true;
            }
            r.putUUID("Body", body.getUniqueId());
            r.putString("Phase", "transport");
            redirect(
                    level,
                    ConstructionSites.root(npc),
                    source,
                    anchor,
                    body.getPlot().getCenterBlock(),
                    Rotation.NONE);
            ArchitectProjects.dirty(npc);
            return true;
        }
        if (r.getBoolean("Ritual")) {
            int tick = r.getInt("Progress");
            if (tick < 80) {
                r.putInt("Progress", tick + 1);
                if (npc.tickCount % 10 == 0)
                    level.sendParticles(
                            net.minecraft.core.particles.ParticleTypes.PORTAL,
                            npc.getX(),
                            npc.getY() + 1,
                            npc.getZ(),
                            16,
                            .7,
                            1,
                            .7,
                            .1);
                return true;
            }
            if (!BlueprintBinding.canLand(body, destination, turn)) {
                missing(npc, p, "the ritual destination is obstructed or unsupported");
                return true;
            }
            BlueprintBinding.ritual(body, destination, turn);
        } else {
            int duration =
                    Math.max(160, (int) Math.ceil(Math.sqrt(anchor.distSqr(destination)) * 10));
            int progress = r.getInt("Progress");
            if (progress < duration) {
                double t = (progress + 1.0) / duration;
                double vertical = Math.min(1, t * 4), descent = Math.min(1, (1 - t) * 4);
                double horizontal = Math.max(0, Math.min(1, (t - .25) * 2));
                var a = point(anchor);
                var b = point(destination);
                double y =
                        t < .25
                                ? a.y + (r.getDouble("Cruise") - a.y) * vertical
                                : t > .75
                                        ? b.y + (r.getDouble("Cruise") - b.y) * descent
                                        : r.getDouble("Cruise");
                BlueprintBinding.pose(
                        body,
                        new Vec3(a.x + (b.x - a.x) * horizontal, y, a.z + (b.z - a.z) * horizontal),
                        BlueprintGrid.angle(turn) * 90.0 * horizontal);
                r.putInt("Progress", progress + 1);
                ArchitectProjects.dirty(npc);
                return true;
            }
        }
        if (!BlueprintBinding.land(body, destination, turn)) {
            missing(npc, p, "clear the destination so the building can settle");
            return true;
        }
        var plot = BlockPos.of(BlueprintBinding.data(body).getLong("PlotAnchor"));
        var plotBox = BlueprintGrid.transform(source, anchor, plot, Rotation.NONE);
        redirect(level, ConstructionSites.root(npc), plotBox, plot, destination, turn);
        finishClaims(npc, p);
        registerLanding(npc, p);
        r.putString("Phase", "restore");
        var floor = new ArrayList<BlockPos>();
        for (int x = source.minX(); x <= source.maxX(); x++)
            for (int z = source.minZ(); z <= source.maxZ(); z++)
                floor.add(new BlockPos(x, source.minY(), z));
        inline(p, floor, Blocks.GRASS_BLOCK.defaultBlockState(), anchor);
        addMissing(npc, p, net.minecraft.world.item.Items.DIRT, floor.size());
        p.putBoolean("Approved", true);
        ArchitectProjects.dirty(npc);
        return true;
    }

    static boolean clear(ServerLevel l, BoundingBox b) {
        for (var pos : positions(b))
            if (!l.hasChunkAt(pos)
                    || !l.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(pos).toLong())
                    || !VillageRoads.natural(l.getBlockState(pos))
                    || !l.getFluidState(pos).isEmpty()
                    || l.getBlockEntity(pos) != null) return false;
        return true;
    }

    static double cruise(ServerLevel l, BoundingBox a, BoundingBox b) {
        int padding = Math.max(a.getXSpan(), a.getZSpan()) / 2 + 2;
        int height = Math.max(a.maxY(), b.maxY()) + 3;
        for (int x = Math.min(a.minX(), b.minX()) - padding;
                x <= Math.max(a.maxX(), b.maxX()) + padding;
                x++)
            for (int z = Math.min(a.minZ(), b.minZ()) - padding;
                    z <= Math.max(a.maxZ(), b.maxZ()) + padding;
                    z++) {
                if (!l.hasChunkAt(new BlockPos(x, 0, z))) return Double.NaN;
                height =
                        Math.max(
                                height,
                                l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 3);
            }
        return height + a.getYSpan() < l.getMaxBuildHeight() ? height + .5 : Double.NaN;
    }

    static void addMissing(Mob npc, CompoundTag p, net.minecraft.world.item.Item item, int count) {
        int missing = count - ArchitectProjects.count(ArchitectProjects.supplies(npc), item);
        if (missing > 0)
            MaterialOrders.add(
                    p.getList("Orders", Tag.TAG_COMPOUND),
                    Map.of(item, missing),
                    1,
                    MaterialOrders.category(item));
    }

    static boolean completed(Mob npc, CompoundTag p) {
        if (!active(p)) return false;
        var r = state(p);
        if (phase(p).equals("foundation")) {
            r.putString("Phase", "channel");
            p.putBoolean("Approved", true);
            ArchitectProjects.dirty(npc);
            return true;
        }
        registerLanding(npc, p);
        ArchitectTeam.completed(npc, p);
        ConstructionSites.remember(npc, ArchitectProjects.record(npc), p);
        if (ArchitectProjects.record(npc).contains("Quest")) {
            var q = ArchitectProjects.record(npc).getCompound("Quest");
            QuestChains.advance(q, p.getString("Kind"));
            if (p.getString("Kind").equals("association")) q.putBoolean("HallBenefit", true);
            ContributionPayments.finish(npc, ArchitectProjects.record(npc));
            ArchitectProjects.record(npc).remove("Quest");
            ArchitectProjects.record(npc).remove("QuestId");
        }
        ArchitectProjects.record(npc).remove("Project");
        ConstructionSites.finished(npc, p);
        ArchitectProjects.dirty(npc);
        return true;
    }

    static void registerLanding(Mob npc, CompoundTag p) {
        var r = state(p);
        var target = box(r, "TargetBounds");
        var anchor = BlockPos.of(r.getLong("SourceAnchor"));
        var destination = BlockPos.of(r.getLong("DestinationAnchor"));
        var turn = Rotation.valueOf(r.getString("Turn"));
        var original = r.getCompound("Original").copy();
        original.putLong(
                "Origin",
                BlueprintGrid.transform(
                                BlockPos.of(original.getLong("Origin")), anchor, destination, turn)
                        .asLong());
        original.putString(
                "Rotation",
                Rotation.valueOf(original.getString("Rotation")).getRotated(turn).name());
        original.put("Bounds", tag(target));
        var root = ConstructionSites.root(npc);
        root.getCompound("Buildings").put(r.getString("BuildingKey"), original);
        ConstructionSites.shared(root, "RetiredPlots")
                .putBoolean(
                        Arrays.toString(
                                r.getCompound("Original").contains("Bounds")
                                        ? r.getCompound("Original").getIntArray("Bounds")
                                        : r.getIntArray("SourceBounds")),
                        true);
    }

    static void redirect(
            ServerLevel level,
            CompoundTag root,
            BoundingBox old,
            BlockPos from,
            BlockPos to,
            Rotation turn) {
        for (var record : ConstructionSites.records(root)) {
            var p = record.getCompound("Project");
            if (p.contains("MaterialStore")
                    && old.isInside(BlockPos.of(p.getLong("MaterialStore"))))
                p.putLong(
                        "MaterialStore",
                        BlueprintGrid.transform(
                                        BlockPos.of(p.getLong("MaterialStore")), from, to, turn)
                                .asLong());
        }
        for (String key : root.getCompound("ContractArchives").getAllKeys()) {
            var p = root.getCompound("ContractArchives").getCompound(key).getCompound("Project");
            if (p.contains("MaterialStore")
                    && old.isInside(BlockPos.of(p.getLong("MaterialStore"))))
                p.putLong(
                        "MaterialStore",
                        BlueprintGrid.transform(
                                        BlockPos.of(p.getLong("MaterialStore")), from, to, turn)
                                .asLong());
        }
        for (String group : List.of("HaulReservations", "WarehouseTransfers"))
            for (String id : root.getCompound(group).getAllKeys()) {
                var row = root.getCompound(group).getCompound(id);
                for (String field : List.of("Source", "Destination"))
                    if (row.contains(field) && old.isInside(BlockPos.of(row.getLong(field))))
                        row.putLong(
                                field,
                                BlueprintGrid.transform(
                                                BlockPos.of(row.getLong(field)), from, to, turn)
                                        .asLong());
            }
        for (var entity : level.getAllEntities())
            if (entity instanceof Mob npc)
                for (String key :
                        List.of("BuilderChest", "MerchantStockPos", "QuarryDepot", "DeliveryStock"))
                    if (npc.getPersistentData().contains(key)
                            && old.isInside(BlockPos.of(npc.getPersistentData().getLong(key))))
                        npc.getPersistentData()
                                .putLong(
                                        key,
                                        BlueprintGrid.transform(
                                                        BlockPos.of(
                                                                npc.getPersistentData()
                                                                        .getLong(key)),
                                                        from,
                                                        to,
                                                        turn)
                                                .asLong());
    }

    static void holdClaims(Mob architect, CompoundTag p) {
        var r = state(p);
        if (r.contains("Links")) return;
        var list = new ListTag();
        var level = (ServerLevel) architect.level();
        var source = box(r, "SourceBounds");
        for (var entity : level.getAllEntities())
            if (entity instanceof Villager v) {
                var a = new CompoundTag();
                a.putUUID("Id", v.getUUID());
                for (String key : List.of("Job", "Home", "Meeting")) {
                    var memory =
                            key.equals("Job")
                                    ? MemoryModuleType.JOB_SITE
                                    : key.equals("Home")
                                            ? MemoryModuleType.HOME
                                            : MemoryModuleType.MEETING_POINT;
                    var pos = v.getBrain().getMemory(memory);
                    if (pos.isPresent()
                            && pos.get().dimension() == level.dimension()
                            && source.isInside(pos.get().pos()))
                        a.putLong(key, pos.get().pos().asLong());
                }
                if (a.size() > 1) {
                    list.add(a);
                    if (a.contains("Job")) {
                        a.put(
                                "Worksite",
                                org.Azkerash.riftfall
                                        .gathering
                                        .Worksites
                                        .get(level)
                                        .site(BlockPos.of(a.getLong("Job")))
                                        .copy());

                        var state = new CompoundTag();
                        state.putString("Status", "carried");
                        ConstructionSites.shared(
                                        ConstructionSites.root(architect), "WorkstationTransfers")
                                .put(v.getStringUUID(), state);
                        var locator = new CompoundTag();
                        locator.putString("Dimension", level.dimension().location().toString());
                        locator.putLong(
                                "Village", architect.getPersistentData().getLong("BuilderVillage"));
                        v.getPersistentData().put("WorkstationTransfer", locator);
                    }
                }
            }
        r.put("Links", list);
    }

    static void finishClaims(Mob architect, CompoundTag p) {
        var r = state(p);
        var level = (ServerLevel) architect.level();
        var from = BlockPos.of(r.getLong("SourceAnchor"));
        var to = BlockPos.of(r.getLong("DestinationAnchor"));
        var turn = Rotation.valueOf(r.getString("Turn"));
        for (var tag : r.getList("Links", Tag.TAG_COMPOUND)) {
            var a = (CompoundTag) tag;
            if (!(level.getEntity(a.getUUID("Id")) instanceof Villager v)) continue;
            for (String key : List.of("Job", "Home", "Meeting"))
                if (a.contains(key)) {
                    var memory =
                            key.equals("Job")
                                    ? MemoryModuleType.JOB_SITE
                                    : key.equals("Home")
                                            ? MemoryModuleType.HOME
                                            : MemoryModuleType.MEETING_POINT;
                    var target =
                            BlueprintGrid.transform(BlockPos.of(a.getLong(key)), from, to, turn);
                    v.getBrain().setMemory(memory, GlobalPos.of(level.dimension(), target));
                    if (key.equals("Job")) {
                        var transfer = new CompoundTag();
                        transfer.putString("Status", "placed");
                        transfer.putLong("Target", target.asLong());
                        ConstructionSites.shared(
                                        ConstructionSites.root(architect), "WorkstationTransfers")
                                .put(v.getStringUUID(), transfer);
                        WorkstationMoves.holdProfession(v);
                        level.getPoiManager()
                                .take(
                                        h ->
                                                v.getVillagerData()
                                                        .getProfession()
                                                        .heldJobSite()
                                                        .test(h),
                                        (h, pos) -> pos.equals(target),
                                        target,
                                        0);
                        org.Azkerash.riftfall
                                .gathering
                                .Worksites
                                .get(level)
                                .moveStation(BlockPos.of(a.getLong(key)), target);
                        if (a.contains("Worksite")) {
                            var sites = org.Azkerash.riftfall.gathering.Worksites.get(level);
                            sites.site(target).merge(a.getCompound("Worksite"));
                            sites.setDirty();
                        }
                    }
                }
        }
    }

    public static boolean retired(CompoundTag root, BoundingBox bounds) {
        return root.getCompound("RetiredPlots")
                .getBoolean(
                        Arrays.toString(
                                new int[] {
                                    bounds.minX(),
                                    bounds.minY(),
                                    bounds.minZ(),
                                    bounds.maxX(),
                                    bounds.maxY(),
                                    bounds.maxZ()
                                }));
    }

    private RelocationJobs() {}
}
