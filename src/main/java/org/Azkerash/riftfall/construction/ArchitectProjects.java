package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import org.Azkerash.riftfall.association.*;
import org.Azkerash.riftfall.compat.settlement.*;
import org.Azkerash.riftfall.economy.*;
import org.Azkerash.riftfall.inventory.InventoryTransactions;
import org.Azkerash.riftfall.mixin.VillagePoolElementAccess;
import org.Azkerash.riftfall.quest.*;

import java.util.*;

/**
 * Village-owned material escrow, staged construction contracts and bounded blueprint renovations.
 */
@EventBusSubscriber(modid = "riftfall")
public final class ArchitectProjects {
    public record Need(Item item, int required) {}

    public record Bill(List<Need> items, int tools, boolean ready) {}

    static CompoundTag record(Mob npc) {
        return ConstructionSites.record(npc);
    }

    static void dirty(Mob npc) {
        VillageConstructionData.get((ServerLevel) npc.level()).setDirty();
    }

    public static StructureStart start(ServerLevel level, BlockPos pos) {
        var direct = level.structureManager().getStructureWithPieceAt(pos, StructureTags.VILLAGE);
        if (direct.isValid()) {
            return direct;
        }
        var registry =
                level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        return level
                .structureManager()
                .startsForStructure(
                        new net.minecraft.world.level.ChunkPos(pos),
                        s -> {
                            var id = registry.getKey(s);
                            return id != null
                                    && id.getNamespace().equals("minecraft")
                                    && id.getPath().startsWith("village_");
                        })
                .stream()
                .filter(
                        s ->
                                net.minecraft
                                        .world
                                        .phys
                                        .AABB
                                        .of(s.getBoundingBox())
                                        .inflate(24)
                                        .contains(net.minecraft.world.phys.Vec3.atCenterOf(pos)))
                .findFirst()
                .orElse(StructureStart.INVALID_START);
    }

    public static boolean link(Mob npc) {
        var level = (ServerLevel) npc.level();
        StructureStart start = start(level, ArchitectConstruction.home(npc));
        if (!start.isValid() && npc.getPersistentData().contains("BuilderVillage")) {
            var cp =
                    new net.minecraft.world.level.ChunkPos(
                            npc.getPersistentData().getLong("BuilderVillage"));
            var registry =
                    level.registryAccess()
                            .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            start =
                    level
                            .structureManager()
                            .startsForStructure(
                                    cp,
                                    s -> {
                                        var id = registry.getKey(s);
                                        return id != null && id.getPath().startsWith("village_");
                                    })
                            .stream()
                            .filter(s -> s.getChunkPos().equals(cp))
                            .findFirst()
                            .orElse(StructureStart.INVALID_START);
        }
        if (!start.isValid()) {
            return false;
        }
        var data = VillageConstructionData.get(level);
        var r = data.village(start.getChunkPos().toLong());
        if (!ArchitectTeam.join(level, r, npc)) return false;
        npc.getPersistentData().putLong("BuilderVillage", start.getChunkPos().toLong());
        var buildings = r.getCompound("Buildings");
        for (var piece : start.getPieces()) {
            if (piece instanceof PoolElementStructurePiece pool
                    && pool.getElement() instanceof SinglePoolElement single) {
                var id = ((VillagePoolElementAccess) single).riftfall$template().left();
                if (id.isEmpty()
                        || (!CivicPlots.civic(id.get()) && !id.get().getPath().contains("/houses/"))
                        || RelocationJobs.retired(r, pool.getBoundingBox())) {
                    continue;
                }
                boolean nativeHouse = !CivicPlots.civic(id.get());
                String kind =
                        nativeHouse
                                ? "native:" + pool.getPosition().asLong()
                                : id.get()
                                        .getPath()
                                        .substring(id.get().getPath().lastIndexOf('/') + 1);
                if (!buildings.contains(kind)) {
                    var b =
                            descriptor(
                                    id.get(),
                                    nativeHouse ? "village_house" : kind,
                                    pool.getPosition(),
                                    pool.getRotation());
                    b.putBoolean("Native", nativeHouse);
                    var box = pool.getBoundingBox();
                    b.putIntArray(
                            "Bounds",
                            new int[] {
                                box.minX(),
                                box.minY(),
                                box.minZ(),
                                box.maxX(),
                                box.maxY(),
                                box.maxZ()
                            });
                    buildings.put(kind, b);
                }
            }
        }
        r.put("Buildings", buildings);
        data.setDirty();
        return true;
    }

    static CompoundTag descriptor(
            ResourceLocation id, String kind, BlockPos origin, Rotation rotation) {
        var p = new CompoundTag();
        p.putString("Template", id.toString());
        p.putString("Kind", kind);
        p.putLong("Origin", origin.asLong());
        p.putString("Rotation", rotation.name());
        return p;
    }

    static StructureTemplate template(Mob npc, CompoundTag project) {
        return project.contains("Inline")
                ? VillageDamage.inline(npc, project.getCompound("Inline"))
                : ((ServerLevel) npc.level())
                        .getStructureManager()
                        .getOrCreate(ResourceLocation.parse(project.getString("Template")));
    }

    public static BlockPos worldPosition(CompoundTag project, BlockPos local) {
        return position(project, local);
    }

    public static java.util.List<StructureTemplate.StructureBlockInfo> blueprint(
            StructureTemplate template) {
        return ArchitectConstruction.blocks(template);
    }

    static BlockPos position(CompoundTag p, BlockPos local) {
        return StructureTemplate.transform(
                        local,
                        Mirror.NONE,
                        Rotation.valueOf(p.getString("Rotation")),
                        BlockPos.ZERO)
                .offset(BlockPos.of(p.getLong("Origin")));
    }

    static boolean matches(
            Mob npc, CompoundTag p, StructureTemplate.StructureBlockInfo entry, BlockPos pos) {
        var state = entry.state().rotate(Rotation.valueOf(p.getString("Rotation")));
        if (!Demolition.active(p)
                && (VillageSurface.stationOverride((ServerLevel) npc.level(), pos)
                        || p.getString("Kind").equals("village_repairs")
                                && VillageSurface.obsoleteRepair(
                                        (ServerLevel) npc.level(), pos, state))) return true;
        if (state.is(Blocks.JIGSAW)) {
            state = Blocks.DIRT_PATH.defaultBlockState();
        }
        if (!ConstructionMaterials.matches(npc.level().getBlockState(pos), state)) {
            return false;
        }
        if (entry.nbt() != null
                && entry.nbt().contains("front_text")
                && npc.level().getBlockEntity(pos)
                        instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign) {
            return sign.saveWithoutMetadata(npc.registryAccess())
                    .getCompound("front_text")
                    .equals(entry.nbt().getCompound("front_text"));
        }
        return true;
    }

    static boolean withinOldFootprint(CompoundTag project, BlockPos pos) {
        var a = project.getIntArray("Bounds");
        return a.length != 6 || new BoundingBox(a[0], a[1], a[2], a[3], a[4], a[5]).isInside(pos);
    }

    static String revision(StructureTemplate t) {
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            for (var b : ArchitectConstruction.blocks(t)) {
                digest.update(
                        (b.pos() + ":" + b.state() + ":" + b.nbt())
                                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            return java.util.HexFormat.of().formatHex(digest.digest());
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static CompoundTag building(Mob npc, String kind) {
        return record(npc)
                .getCompound("Buildings")
                .getCompound(
                        kind.equals("builders_hut") ? ConstructionSites.workshopKey(npc) : kind);
    }

    public static boolean busy(Mob npc) {
        return npc.getPersistentData().contains("BuilderVillage")
                && ArchitectTeam.member(npc)
                && record(npc).contains("Project")
                && record(npc).getCompound("Project").getBoolean("Approved");
    }

    public static void tick(Mob npc) {
        if (!link(npc)) return;
        VillagePlanner.tick(npc);
        ConstructionSites.schedule(npc);
        ConstructionSites.plan(npc);
        ConstructionSites.schedule(npc);
    }

    static void planWaiting(Mob npc) {
        var r = record(npc);
        if (r.contains("Project")) {
            MaterialOrders.ensure(npc);
            return;
        }

        for (var workplace :
                java.util.List.of(
                        CivicPlots.Kind.FORESTER,
                        CivicPlots.Kind.MINER,
                        CivicPlots.Kind.MASON,
                        CivicPlots.Kind.WAREHOUSE,
                        CivicPlots.Kind.SMITHY)) {
            if (r.getCompound("WorkplaceRequests").getBoolean(workplace.path)
                    && !r.getCompound("Buildings").contains(workplace.path)
                    && !ConstructionSites.pending(npc, workplace.path)) {
                planNew(npc, workplace);
                return;
            }
        }
        if (r.contains("NextKind")) {
            if (planNew(npc, CivicPlots.Kind.ASSOCIATION)) {
                r.remove("NextKind");
                dirty(npc);
            }
            return;
        }
        if (VillageDamage.plan(npc)) {
            return;
        }
        var buildings = r.getCompound("Buildings");
        for (var kind : new CivicPlots.Kind[] {CivicPlots.Kind.ASSOCIATION, CivicPlots.Kind.JAIL}) {
            if (!buildings.contains(kind.path)
                    && !r.getBoolean("Completed_" + kind.path)
                    && !ConstructionSites.records(ConstructionSites.root(npc)).stream()
                            .anyMatch(
                                    site ->
                                            site.getCompound("Project")
                                                    .getString("Kind")
                                                    .equals(kind.path))) {
                planNew(npc, kind);
                return;
            }
        }
        for (String kind : buildings.getAllKeys()) {
            if (!buildings.contains(kind)) {
                continue;
            }
            var b = buildings.getCompound(kind);
            if (b.getBoolean("Native")
                    || !b.contains("Template")
                    || ConstructionSites.records(ConstructionSites.root(npc)).stream()
                            .anyMatch(
                                    site ->
                                            site.getCompound("Project")
                                                            .getString("BuildingKey")
                                                            .equals(kind)
                                                    || site.getCompound("Project")
                                                            .getString("Kind")
                                                            .equals(kind))) continue;
            var t = template(npc, b);
            boolean mismatch = false, loaded = true;
            for (var entry : ArchitectConstruction.blocks(t)) {
                var pos = position(b, entry.pos());
                if (!npc.level().hasChunkAt(pos)) {
                    loaded = false;
                    break;
                }
                if (!matches(npc, b, entry, pos)) {
                    mismatch = true;
                    break;
                }
            }
            if (!loaded) {
                continue;
            }
            if (mismatch) {
                var project = b.copy();
                project.putString("BuildingKey", kind);
                project.putBoolean("Renovation", true);
                project.putInt("Cursor", 0);
                project.putString("Revision", revision(t));
                r.put("Project", project);
                dirty(npc);
                if (bill(npc).ready()) {
                    project.putBoolean("Approved", true);
                }
                return;
            }
            b.putString("Revision", revision(t));
        }
    }

    static boolean planNew(Mob npc, CivicPlots.Kind kind) {
        var level = (ServerLevel) npc.level();
        var village = start(level, ArchitectConstruction.home(npc));
        if (!village.isValid()) {
            var cp =
                    new net.minecraft.world.level.ChunkPos(
                            npc.getPersistentData().getLong("BuilderVillage"));
            village = start(level, cp.getMiddleBlockPosition(npc.getBlockY()));
        }
        if (!village.isValid()) {
            return false;
        }
        var id = kind.id(ArchitectConstruction.style(level, ArchitectConstruction.home(npc)));
        var t = level.getStructureManager().getOrCreate(id);
        var site =
                RuntimePlots.find(
                        level,
                        village,
                        t,
                        box -> {
                            if (ConstructionSites.reserved(level, ConstructionSites.root(npc), box))
                                return false;
                            for (String key : record(npc).getCompound("Buildings").getAllKeys()) {
                                var b = building(npc, key);
                                var other =
                                        template(npc, b)
                                                .getBoundingBox(
                                                        new StructurePlaceSettings()
                                                                .setRotation(
                                                                        Rotation.valueOf(
                                                                                b.getString(
                                                                                        "Rotation"))),
                                                        BlockPos.of(b.getLong("Origin")));
                                if (ConstructionSites.intersects(other, box)) {
                                    return false;
                                }
                            }
                            return true;
                        });
        if (site == null) {
            RelocationJobs.makeRoom(npc, t);
            return false;
        }
        // Previously added civic plots are not native structure pieces; reserve those footprints
        // too.
        var box =
                t.getBoundingBox(
                        new StructurePlaceSettings().setRotation(site.rotation()), site.origin());
        for (String key : record(npc).getCompound("Buildings").getAllKeys()) {
            var b = building(npc, key);
            var other =
                    template(npc, b)
                            .getBoundingBox(
                                    new StructurePlaceSettings()
                                            .setRotation(Rotation.valueOf(b.getString("Rotation"))),
                                    BlockPos.of(b.getLong("Origin")));
            if (ConstructionSites.intersects(other, box)) {
                return false;
            }
        }
        var project = descriptor(id, kind.path, site.origin(), site.rotation());
        project.putInt("Cursor", 0);
        project.putString("Revision", revision(t));
        record(npc).put("Project", project);
        dirty(npc);
        return true;
    }

    public static Container supplies(Mob npc) {
        var level = (ServerLevel) npc.level();
        var r = record(npc);
        var hut = ConstructionSites.storeHut(npc, r);
        var project = r.getCompound("Project");
        BlockPos pos = null;
        if (project.contains("MaterialStore")) {
            pos = BlockPos.of(project.getLong("MaterialStore"));
        } else if (!hut.isEmpty()) {
            pos = position(hut, new BlockPos(9, 1, 4));
            if (r.getBoolean("SiteRecord")) project.putLong("MaterialStore", pos.asLong());
        } else if (!r.getBoolean("SiteRecord")
                && npc.getPersistentData().contains("BuilderChest")) {
            pos = BlockPos.of(npc.getPersistentData().getLong("BuilderChest"));
        }
        if (pos != null
                && level.hasChunkAt(pos)
                && level.getBlockEntity(pos) instanceof StockChest chest
                && (!hut.isEmpty()
                        || project.contains("MaterialStore")
                        || chest.owner() == null
                        || chest.owner().equals(npc.getUUID()))) {
            if (chest.owner() == null) chest.claim(npc.getUUID());
            npc.getPersistentData().putLong("BuilderChest", pos.asLong());
            var portable = new Escrow(npc);
            var destination = InventoryTransactions.copy(chest, chest.getContainerSize());
            for (int i = 0; i < portable.getContainerSize(); i++) {
                var stack = portable.getItem(i);
                if (!stack.isEmpty()) {
                    var copy = new ArrayList<ItemStack>();
                    destination.forEach(s -> copy.add(s.copy()));
                    if (InventoryTransactions.add(copy, stack)) {
                        destination = copy;
                        portable.setItem(i, ItemStack.EMPTY);
                    }
                }
            }
            InventoryTransactions.commit(chest, destination);
            portable.setChanged();
            return chest;
        }
        return new Escrow(npc);
    }

    static final class Escrow extends SimpleContainer {
        final Mob npc;
        boolean loading = true;

        Escrow(Mob npc) {
            super(54);
            this.npc = npc;
            var items = NonNullList.withSize(54, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(
                    record(npc).getCompound("ConstructionSupplies"), items, npc.registryAccess());
            for (int i = 0; i < 54; i++) {
                setItem(i, items.get(i));
            }
            loading = false;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (loading || npc == null) {
                return;
            }
            var items = NonNullList.withSize(54, ItemStack.EMPTY);
            for (int i = 0; i < 54; i++) {
                items.set(i, getItem(i));
            }
            var tag = new CompoundTag();
            ContainerHelper.saveAllItems(tag, items, npc.registryAccess());
            record(npc).put("ConstructionSupplies", tag);
            dirty(npc);
        }
    }

    static int count(Container c, Item item) {
        int result = 0;
        for (int i = 0;
                i
                        < (c instanceof net.minecraft.world.entity.player.Inventory
                                ? 36
                                : c.getContainerSize());
                i++) {
            if (c.getItem(i).is(item)) {
                result += c.getItem(i).getCount();
            }
        }
        return result;
    }

    static int tools(Container c) {
        int result = 0;
        for (int i = 0;
                i
                        < (c instanceof net.minecraft.world.entity.player.Inventory
                                ? 36
                                : c.getContainerSize());
                i++) {
            result += ConstructionMaterials.durability(c.getItem(i));
        }
        return result;
    }

    public static Bill bill(Mob npc) {
        var r = record(npc);
        if (!r.contains("Project")) {
            return new Bill(List.of(), 0, false);
        }
        var p = r.getCompound("Project");
        WorkstationMoves.plan(npc, p);
        var t = template(npc, p);
        var blocks = ArchitectConstruction.blocks(t);
        var costs = new LinkedHashMap<Item, Integer>();
        int wear = 0;
        var completed = WorkProgress.done(p);
        for (int i = p.getInt("Cursor"); i < blocks.size(); i++) {
            if (completed.get(i)) continue;
            var e = blocks.get(i);
            var pos = position(p, e.pos());
            var target = e.state().rotate(Rotation.valueOf(p.getString("Rotation")));
            if (target.is(Blocks.JIGSAW)) {
                target = Blocks.DIRT_PATH.defaultBlockState();
            }
            if (!npc.level().hasChunkAt(pos)) {
                return new Bill(List.of(), 0, false);
            }
            if ((!p.getBoolean("Renovation") && target.isAir()) || matches(npc, p, e, pos)) {
                continue;
            }
            wear++;
            var needed = ConstructionMaterials.material(target);
            if (!needed.isEmpty() && !WorkstationMoves.credit(p, pos)) {
                costs.merge(needed.getItem(), needed.getCount(), Integer::sum);
            }
            if (e.pos().getY() == 0 && !target.isAir()) {
                var below = pos.below();
                int depth = 0;
                while (npc.level().getBlockState(below).isAir() && depth < 8) {
                    costs.merge(Items.COBBLESTONE, 1, Integer::sum);
                    wear++;
                    below = below.below();
                    depth++;
                }
            }
        }
        var chest = supplies(npc);
        boolean ready = tools(chest) >= wear;
        var list = new ArrayList<Need>();
        for (var e : costs.entrySet()) {
            list.add(new Need(e.getKey(), e.getValue()));
            if (count(chest, e.getKey()) < e.getValue()) {
                ready = false;
            }
        }
        return new Bill(List.copyOf(list), wear, ready);
    }

    public static void open(Mob npc, Player player) {
        if (!(player instanceof ServerPlayer server) || !ArchitectConstruction.isArchitect(npc)) {
            return;
        }
        if (!link(npc)) {
            player.sendSystemMessage(
                    Component.translatable("message.riftfall.architect_no_village"));
            return;
        }
        tick(npc);
        if (npc instanceof Villager villager) {
            villager.setTradingPlayer(player);
        }
        server.openMenu(
                new SimpleMenuProvider(
                        (id, inv, p) -> new ArchitectQuestMenu(id, inv, npc),
                        Component.translatable("gui.riftfall.architect_contract")));
    }

    public static boolean accept(Mob npc, ServerPlayer player) {
        return acceptActor(npc, QuestActor.player(player));
    }

    static boolean acceptActor(Mob npc, QuestActor actor) {
        var r = record(npc);
        if (!r.contains("Project")) {
            return false;
        }
        if (!r.getBoolean("CompletedContract")) MaterialOrders.ensure(npc);
        if (!r.contains("Quest")) {
            String kind = r.getCompound("Project").getString("Kind");
            var stages = new ArrayList<String>();
            stages.add(kind);
            if (kind.equals("builders_hut")
                    && !RelocationJobs.active(r.getCompound("Project"))
                    && !r.getCompound("Buildings").contains("association")
                    && !r.getBoolean("Completed_association")) {
                stages.add("association");
            }
            stages.add("return");
            var q =
                    QuestChains.create(
                            ResourceLocation.parse("riftfall:architect_project"),
                            stages,
                            actor.id());
            q.putUUID("Issuer", npc.getUUID());
            q.putString("IssuerName", npc.getName().getString());
            q.put("Revisions", new CompoundTag());
            r.put("Quest", q);
            ConstructionSites.bindQuest(ConstructionSites.root(npc), r);
        }
        if (!r.getCompound("Quest").hasUUID("Issuer")) {
            r.getCompound("Quest").putUUID("Issuer", npc.getUUID());
            r.getCompound("Quest").putString("IssuerName", npc.getName().getString());
        }
        QuestChains.join(r.getCompound("Quest"), actor.id(), actor.kind());
        if (npc instanceof VillageResident resident) {
            resident.setVillagerXp(Math.max(1, resident.getVillagerXp()));
        }
        dirty(npc);
        return true;
    }

    public static boolean donate(Mob npc, ServerPlayer player) {
        return MaterialOrders.fulfillAll(npc, player);
    }

    public static boolean canBegin(Mob npc) {
        var bill = bill(npc);
        var chest = supplies(npc);
        return tools(chest) > 0
                && (bill.items().isEmpty()
                        || bill.items().stream().anyMatch(n -> count(chest, n.item()) > 0));
    }

    public static boolean begin(Mob npc, ServerPlayer player) {
        if (!accept(npc, player) || !canBegin(npc)) {
            return false;
        }
        record(npc).getCompound("Project").putBoolean("Approved", true);
        dirty(npc);
        return true;
    }

    public static void finished(Mob npc) {
        var r = record(npc);
        var p = r.getCompound("Project");
        String kind = p.getString("Kind");
        boolean renovation = p.getBoolean("Renovation");
        var buildings = r.getCompound("Buildings");
        var saved = p.copy();
        saved.remove("Approved");
        saved.remove("Scaffold");
        saved.remove("ScaffoldCursor");
        saved.remove("WorkDone");
        saved.remove("CrewWork");
        saved.remove("Cursor");
        saved.remove("Missing");
        saved.remove("Renovation");
        saved.putString("Revision", revision(template(npc, p)));
        var bounds =
                template(npc, p)
                        .getBoundingBox(
                                new StructurePlaceSettings()
                                        .setRotation(Rotation.valueOf(p.getString("Rotation"))),
                                BlockPos.of(p.getLong("Origin")));
        saved.putIntArray(
                "Bounds",
                new int[] {
                    bounds.minX(),
                    bounds.minY(),
                    bounds.minZ(),
                    bounds.maxX(),
                    bounds.maxY(),
                    bounds.maxZ()
                });
        if (!kind.equals("village_repairs")) {
            buildings.put(p.contains("BuildingKey") ? p.getString("BuildingKey") : kind, saved);
        } else {
            VillageDamage.finished(npc, p);
        }
        r.put("Buildings", buildings);
        r.putBoolean("Completed_" + kind, true);
        ConstructionSites.remember(npc, r, p);
        r.remove("Project");
        if (kind.equals("builders_hut")
                && (!p.getBoolean("OwnWorkshop")
                        || p.getUUID("WorkshopOwner").equals(npc.getUUID()))) {
            if (p.getBoolean("OwnWorkshop"))
                ConstructionSites.root(npc)
                        .getCompound("WorkshopOwners")
                        .putString(
                                p.getUUID("WorkshopOwner").toString(),
                                p.contains("BuildingKey")
                                        ? p.getString("BuildingKey")
                                        : "builders_hut");
            r.putLong("Hut", position(p, new BlockPos(6, 1, 6)).asLong());
            supplies(npc);
            var workstation = position(p, new BlockPos(3, 1, 3));
            var moved =
                    p.getCompound("WorkstationMoves")
                            .getCompound(Long.toString(workstation.asLong()));
            if (npc instanceof VillageResident resident
                    && (!moved.hasUUID("Owner") || moved.getUUID("Owner").equals(npc.getUUID()))) {
                resident.releasePoi(MemoryModuleType.JOB_SITE);
                resident.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
                var level = (ServerLevel) npc.level();
                level.getPoiManager()
                        .take(
                                h -> h.is(ConstructionContent.SITE_KEY),
                                (h, pos) -> pos.equals(workstation),
                                workstation,
                                1)
                        .ifPresent(
                                pos ->
                                        resident.getBrain()
                                                .setMemory(
                                                        MemoryModuleType.JOB_SITE,
                                                        GlobalPos.of(level.dimension(), pos)));
            } else if (npc instanceof AssociationNpc staff) {
                staff.setHome(workstation);
            }
        }
        if (!renovation && (kind.equals("association") || kind.equals("jailhouse"))) {
            spawnStaff(npc, p);
        }
        ArchitectTeam.completed(npc, p);
        if (r.contains("Quest")) {
            var q = r.getCompound("Quest");
            QuestChains.advance(q, kind);
            q.getCompound("Revisions").putString(kind, saved.getString("Revision"));
            if (kind.equals("association")) {
                q.putBoolean("HallBenefit", true);
            }
            if (kind.equals("builders_hut")
                    && !buildings.contains("association")
                    && !r.getBoolean("Completed_association")) {
                if (!planNew(npc, CivicPlots.Kind.ASSOCIATION)) {
                    r.putString("NextKind", "association");
                }
                ConstructionSites.finished(npc, p);
                dirty(npc);
                return;
            }
            ContributionPayments.finish(npc, r);
            r.remove("Quest");
            r.remove("QuestId");
        }
        ConstructionSites.finished(npc, p);
        dirty(npc);
    }

    private static void spawnStaff(Mob architect, CompoundTag p) {
        var base =
                p.getString("Kind").equals("association")
                        ? new BlockPos(12, 1, 12)
                        : new BlockPos(10, 1, 12);
        var roles =
                p.getString("Kind").equals("association")
                        ? List.of(
                                AssociationNpc.Role.RECEPTIONIST,
                                AssociationNpc.Role.QUARTERMASTER,
                                AssociationNpc.Role.APPRAISER,
                                AssociationNpc.Role.GUARD)
                        : List.of(AssociationNpc.Role.GUARD, AssociationNpc.Role.RANGER);
        int i = 0;
        for (var role : roles) {
            var local =
                    p.getString("Kind").equals("association")
                            ? switch (role) {
                                case RECEPTIONIST -> base.offset(0, 0, -1);
                                case QUARTERMASTER -> base.offset(5, 0, 0);
                                case APPRAISER -> base.offset(-4, 0, -6);
                                default -> base.offset(0, 0, 5);
                            }
                            : base.offset(i++ == 0 ? -4 : 4, 0, 5);
            var pos = position(p, local);
            var npc = AssociationEntities.STAFF.get().create(architect.level());
            if (npc != null) {
                npc.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
                npc.setRole(role);
                npc.setHome(pos);
                architect.level().addFreshEntity(npc);
            }
        }
    }

    public static CompoundTag pending(Mob npc, Player player) {
        var list =
                record(npc)
                        .getCompound("PendingRewards")
                        .getList(player.getStringUUID(), Tag.TAG_COMPOUND);
        for (var tag : list) {
            var receipt = (CompoundTag) tag;
            if (!receipt.hasUUID("Issuer") || receipt.getUUID("Issuer").equals(npc.getUUID()))
                return receipt;
        }
        return new CompoundTag();
    }

    public static AssociationReputation.Reward reward(Mob npc, Player player) {
        var p = pending(npc, player);
        if (p.contains("ToEffort"))
            return ContributionPayments.reward(
                    p,
                    AssociationReputation.main(player),
                    AssociationReputation.points(player, AssociationReputation.Branch.ARCHITECTS));
        return AssociationReputation.reward(
                p.getLong("Effort"),
                p.getBoolean("HallBenefit"),
                AssociationReputation.main(player),
                AssociationReputation.points(player, AssociationReputation.Branch.ARCHITECTS));
    }

    public static boolean claim(
            Mob npc, ServerPlayer player, AssociationReputation.Branch recommendation) {
        var pending = pending(npc, player);
        if (pending.isEmpty()) {
            return false;
        }
        var reward = reward(npc, player);
        long cash = Math.min(reward.coins(), NpcAccounts.balance(npc));
        if (cash < reward.coins() && recommendation == null) {
            return false;
        }
        int oldMainReputation = AssociationReputation.main(player);
        int oldGuildReputation =
                AssociationReputation.points(player, AssociationReputation.Branch.ARCHITECTS);
        if (!AssociationReputation.award(
                player,
                pending.getString("Id"),
                AssociationReputation.Branch.ARCHITECTS,
                new AssociationReputation.Reward(cash, reward.faction(), reward.branch()))) {
            return false;
        }
        if (AssociationReputation.main(player) > oldMainReputation
                || AssociationReputation.points(player, AssociationReputation.Branch.ARCHITECTS)
                        > oldGuildReputation) {
            org.Azkerash.riftfall.association.CivicParticles.reputation(npc);
        }
        if (pending.contains("Chain") && !pending.getBoolean("Partial")) {
            QuestChains.advance(pending.getCompound("Chain"), "return");
        }
        NpcAccounts.balance(npc, NpcAccounts.balance(npc) - cash);
        if (cash < reward.coins()) {
            RecommendationLetter.give(
                    player,
                    recommendation,
                    Math.min(25, 1 + (int) Math.sqrt(reward.coins() - cash) / 4),
                    pending.getString("Id"));
        }
        var records = record(npc).getCompound("PendingRewards");
        var list = records.getList(player.getStringUUID(), Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++)
            if (list.getCompound(i).getString("Id").equals(pending.getString("Id"))) {
                list.remove(i);
                break;
            }
        records.put(player.getStringUUID(), list);
        dirty(npc);
        return true;
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof Mob npc
                && npc.getPersistentData().contains("BuilderVillage")
                && npc.level() instanceof ServerLevel) {
            var r = record(npc);
            ArchitectTeam.death(npc);
        }
    }

    private ArchitectProjects() {}
}
