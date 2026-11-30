package org.Azkerash.riftfall.construction.binding;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.*;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.neoforge.event.*;
import dev.ryanhcode.sable.sublevel.*;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.*;

/**
 * Standalone Sable binding: real blocks, real inventories, one persisted blueprint and base anchor.
 */
@EventBusSubscriber(modid = "riftfall")
public final class BlueprintBinding {
    public static final String KEY = "RiftfallBlueprintBinding";

    public static boolean bound(ServerSubLevel body) {
        return !body.isRemoved()
                && body.getUserDataTag() != null
                && body.getUserDataTag().contains(KEY)
                && !body.getUserDataTag().getCompound(KEY).getBoolean("Landed");
    }

    public static CompoundTag data(ServerSubLevel body) {
        return body.getUserDataTag() == null
                ? new CompoundTag()
                : body.getUserDataTag().getCompound(KEY);
    }

    static BoundingBox box(CompoundTag r, String key) {
        var a = r.getIntArray(key);
        return new BoundingBox(a[0], a[1], a[2], a[3], a[4], a[5]);
    }

    static IntArrayTag box(BoundingBox b) {
        return new IntArrayTag(
                new int[] {b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()});
    }

    static Iterable<BlockPos> positions(BoundingBox b) {
        return BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ());
    }

    public static ServerSubLevel bind(ServerLevel level, BoundingBox blueprint, UUID job) {
        if ((long) blueprint.getXSpan() * blueprint.getYSpan() * blueprint.getZSpan() > 65536)
            throw new IllegalArgumentException("Blueprint exceeds the binding volume");
        var container = SubLevelContainer.getContainer(level);
        if (container == null) throw new IllegalStateException("Sub-level container is not ready");
        var blocks = new ArrayList<BlockPos>();
        for (var p : positions(blueprint)) {
            if (!level.hasChunkAt(p)
                    || !level.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(p).toLong())
                    || container.inBounds(p))
                throw new IllegalArgumentException(
                        "Blueprint must be loaded ordinary-world terrain");
            var state = level.getBlockState(p);
            if (!state.isAir()) {
                if (state.getDestroySpeed(level, p) < 0)
                    throw new IllegalArgumentException("Blueprint contains an immovable block");
                blocks.add(p.immutable());
            }
        }
        if (blocks.isEmpty()) throw new IllegalArgumentException("Blueprint has no blocks");
        var occupants = new ArrayList<Mob>();
        for (var entity : level.getAllEntities())
            if (entity instanceof Mob mob
                    && !mob.isRemoved()
                    && (mob.getBoundingBox().intersects(AABB.of(blueprint))
                            || blueprint.isInside(mob.blockPosition().below()))) occupants.add(mob);
        if (occupants.stream().anyMatch(Entity::isPassenger))
            throw new IllegalArgumentException("Dismount seated occupants before binding");
        var anchor = BlueprintGrid.anchor(blueprint);
        var body =
                org.Azkerash.riftfall.construction.VillageSurface.authorized(
                        () ->
                                SubLevelAssemblyHelper.assembleBlocks(
                                        level, anchor, blocks, new BoundingBox3i(blueprint)));
        var r = new CompoundTag();
        r.putUUID("Job", job);
        r.putLong("SourceAnchor", anchor.asLong());
        r.put("SourceBounds", box(blueprint));
        var plotAnchor = body.getPlot().getCenterBlock();
        r.putLong("PlotAnchor", plotAnchor.asLong());
        r.put(
                "PlotBounds",
                box(BlueprintGrid.transform(blueprint, anchor, plotAnchor, Rotation.NONE)));
        r.putString("Facing", Rotation.NONE.name());
        r.putDouble("AnchorX", anchor.getX() + .5);
        r.putDouble("AnchorY", anchor.getY() + .5);
        r.putDouble("AnchorZ", anchor.getZ() + .5);
        r.putDouble("Yaw", 0);
        var passengers = new ListTag();
        for (var npc : occupants) {
            var a = new CompoundTag();
            a.putUUID("Id", npc.getUUID());
            a.putBoolean("NoAI", npc.isNoAi());
            a.putFloat("Yaw", npc.getYRot());
            if (npc instanceof org.Azkerash.riftfall.association.AssociationNpc staff
                    && staff.home() != null
                    && blueprint.isInside(staff.home()))
                a.putLong("AssociationHome", staff.home().asLong());
            if (npc instanceof Villager v)
                for (var key : List.of("Job", "Home", "Meeting")) {
                    var memory =
                            key.equals("Job")
                                    ? MemoryModuleType.JOB_SITE
                                    : key.equals("Home")
                                            ? MemoryModuleType.HOME
                                            : MemoryModuleType.MEETING_POINT;
                    var value = v.getBrain().getMemory(memory);
                    if (value.isPresent()
                            && value.get().dimension() == level.dimension()
                            && blueprint.isInside(value.get().pos()))
                        a.putLong(key, value.get().pos().asLong());
                }
            npc.getPersistentData().putUUID(KEY, body.getUniqueId());
            npc.setNoAi(true);
            var transform =
                    new SubLevelAssemblyHelper.AssemblyTransform(
                            anchor, plotAnchor, 0, Rotation.NONE, level);
            spatialReferences(npc, blueprint, anchor, plotAnchor, Rotation.NONE);
            npc.setPos(transform.apply(npc.position()));
            dev.ryanhcode.sable.api.entity.EntitySubLevelUtil.setOldPosNoMovement(npc);
            passengers.add(a);
        }
        r.put("Passengers", passengers);
        if (body.getUserDataTag() == null) body.setUserDataTag(new CompoundTag());
        body.getUserDataTag().put(KEY, r);
        body.setName("Riftfall building " + job);
        container.addForceLoadTicket(body, SubLevelLoadingTicketType.COMMAND_FORCED, Unit.INSTANCE);
        hold(body);
        return body;
    }

    /** Rotate around the base anchor, independently of the building's centre of mass. */
    public static void pose(ServerSubLevel body, Vec3 anchor, double yawDegrees) {
        var r = data(body);
        if (!bound(body)) throw new IllegalArgumentException("Not an active Riftfall binding");
        if (!Double.isFinite(anchor.x)
                || !Double.isFinite(anchor.y)
                || !Double.isFinite(anchor.z)
                || !Double.isFinite(yawDegrees))
            throw new IllegalArgumentException("Binding pose must be finite");
        r.putDouble("AnchorX", anchor.x);
        r.putDouble("AnchorY", anchor.y);
        r.putDouble("AnchorZ", anchor.z);
        r.putDouble("Yaw", yawDegrees);
        hold(body);
    }

    public static void ritual(ServerSubLevel body, BlockPos anchor, Rotation facing) {
        if (!canLand(body, anchor, facing))
            throw new IllegalArgumentException(
                    "Destination needs clearance and a supported foundation");
        pose(body, Vec3.atCenterOf(anchor), BlueprintGrid.angle(facing) * 90.0);
        data(body).putString("Facing", facing.name());
        body.updateLastPose();
    }

    static void hold(ServerSubLevel body) {
        var r = data(body);
        if (r.isEmpty() || body.isRemoved()) return;
        var q = new Quaterniond().rotationY(Math.toRadians(r.getDouble("Yaw")));
        var plot = Vec3.atCenterOf(BlockPos.of(r.getLong("PlotAnchor")));
        var pivot = body.logicalPose().rotationPoint();
        var offset =
                q.transform(
                        new Vector3d(plot.x - pivot.x(), plot.y - pivot.y(), plot.z - pivot.z()));
        var position =
                new Vector3d(r.getDouble("AnchorX"), r.getDouble("AnchorY"), r.getDouble("AnchorZ"))
                        .sub(offset);
        body.logicalPose().position().set(position);
        body.logicalPose().orientation().set(q);
        var pipeline =
                SubLevelContainer.getContainer(body.getLevel()).physicsSystem().getPipeline();
        pipeline.teleport(body, position, q);
        pipeline.resetVelocity(body);
        body.forceUpdateGlobalBounds();
    }

    @SubscribeEvent
    public static void beforePhysics(ForgeSablePrePhysicsTickEvent e) {
        for (var body :
                SubLevelContainer.getContainer(e.getPhysicsSystem().getLevel()).getAllSubLevels())
            if (bound(body)) hold(body);
    }

    @SubscribeEvent
    public static void afterPhysics(ForgeSablePostPhysicsTickEvent e) {
        for (var body :
                SubLevelContainer.getContainer(e.getPhysicsSystem().getLevel()).getAllSubLevels())
            if (bound(body)) hold(body);
    }

    public static boolean canLand(ServerSubLevel body, BlockPos anchor, Rotation facing) {
        if (!bound(body)) return false;
        var r = data(body);
        var level = body.getLevel();
        var plotAnchor = BlockPos.of(r.getLong("PlotAnchor"));
        var original = box(r, "PlotBounds");
        var target = BlueprintGrid.transform(original, plotAnchor, anchor, facing);
        for (var other : SubLevelContainer.getContainer(level).getAllSubLevels())
            if (other != body
                    && !other.isRemoved()
                    && other.boundingBox().intersects(AABB.of(target))) return false;
        if (target.minY() <= level.getMinBuildHeight()
                || target.maxY() >= level.getMaxBuildHeight()) return false;
        for (var p : positions(target)) {
            if (!level.hasChunkAt(p)
                    || !level.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(p).toLong())
                    || !level.getBlockState(p).isAir()
                    || level.getBlockEntity(p) != null) return false;
            if (p.getY() == target.minY()
                    && (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)
                            || !level.getFluidState(p.below()).isEmpty())) return false;
        }
        // Do not place a building through a player or an unrelated occupant.
        for (var entity : level.getEntitiesOfClass(LivingEntity.class, AABB.of(target)))
            if (!entity.getPersistentData().hasUUID(KEY)
                    || !entity.getPersistentData().getUUID(KEY).equals(body.getUniqueId()))
                return false;
        return true;
    }

    public static boolean land(ServerSubLevel body, BlockPos anchor) {
        return land(body, anchor, BlueprintGrid.snap(data(body).getDouble("Yaw")));
    }

    /** Returns false without mutating inventories or blocks when the parcel is obstructed. */
    public static boolean land(ServerSubLevel body, BlockPos anchor, Rotation facing) {
        if (!canLand(body, anchor, facing)) return false;
        var r = data(body);
        var level = body.getLevel();
        var expected = box(r, "PlotBounds");
        for (var passenger : r.getList("Passengers", Tag.TAG_COMPOUND))
            if (level.getEntity(((CompoundTag) passenger).getUUID("Id")) == null) return false;
        var actual = body.getPlot().getBoundingBox();
        var blocks = new ArrayList<BlockPos>();
        for (var p :
                BlockPos.betweenClosed(
                        actual.minX(),
                        actual.minY(),
                        actual.minZ(),
                        actual.maxX(),
                        actual.maxY(),
                        actual.maxZ())) {
            if (!level.getBlockState(p).isAir()) {
                if (!expected.isInside(p)) return false;
                blocks.add(p.immutable());
            }
        }
        pose(body, Vec3.atCenterOf(anchor), BlueprintGrid.angle(facing) * 90.0);
        var plotAnchor = BlockPos.of(r.getLong("PlotAnchor"));
        var transform =
                new SubLevelAssemblyHelper.AssemblyTransform(
                        plotAnchor, anchor, BlueprintGrid.angle(facing), facing, level);
        // This moves the existing block entities; it does not recreate inventories from a
        // blueprint.
        SubLevelAssemblyHelper.moveOtherStuff(
                level, transform, blocks, new BoundingBox3i(expected));
        org.Azkerash.riftfall.construction.VillageSurface.authorized(
                () -> {
                    SubLevelAssemblyHelper.moveBlocks(level, transform, blocks);
                    return null;
                });
        SubLevelAssemblyHelper.moveTrackingPoints(
                level, new BoundingBox3i(expected), null, transform);
        var sourceAnchor = BlockPos.of(r.getLong("SourceAnchor"));
        for (var tag : r.getList("Passengers", Tag.TAG_COMPOUND)) {
            var a = (CompoundTag) tag;
            var entity = level.getEntity(a.getUUID("Id"));
            if (!(entity instanceof Mob npc)) continue;
            spatialReferences(npc, expected, plotAnchor, anchor, facing);
            npc.setPos(transform.apply(npc.position()));
            npc.setYRot(a.getFloat("Yaw") - BlueprintGrid.angle(facing) * 90);
            npc.yBodyRot = npc.getYRot();
            npc.yHeadRot = npc.getYRot();
            dev.ryanhcode.sable.api.entity.EntitySubLevelUtil.setOldPosNoMovement(npc);
            if (npc instanceof Villager v)
                for (var key : List.of("Job", "Home", "Meeting"))
                    if (a.contains(key)) {
                        var memory =
                                key.equals("Job")
                                        ? MemoryModuleType.JOB_SITE
                                        : key.equals("Home")
                                                ? MemoryModuleType.HOME
                                                : MemoryModuleType.MEETING_POINT;
                        var destination =
                                BlueprintGrid.transform(
                                        BlockPos.of(a.getLong(key)), sourceAnchor, anchor, facing);
                        v.getBrain()
                                .setMemory(memory, GlobalPos.of(level.dimension(), destination));
                        if (key.equals("Job"))
                            level.getPoiManager()
                                    .take(
                                            h ->
                                                    v.getVillagerData()
                                                            .getProfession()
                                                            .heldJobSite()
                                                            .test(h),
                                            (h, p) -> p.equals(destination),
                                            destination,
                                            0);
                    }
            if (a.contains("AssociationHome")
                    && npc instanceof org.Azkerash.riftfall.association.AssociationNpc staff)
                staff.setHome(
                        BlueprintGrid.transform(
                                BlockPos.of(a.getLong("AssociationHome")),
                                sourceAnchor,
                                anchor,
                                facing));
            npc.setNoAi(a.getBoolean("NoAI"));
            npc.getPersistentData().remove(KEY);
        }
        var container = SubLevelContainer.getContainer(level);
        container.removeForceLoadTicket(
                body, SubLevelLoadingTicketType.COMMAND_FORCED, Unit.INSTANCE);
        r.putBoolean("Landed", true);
        container.removeSubLevel(body, SubLevelRemovalReason.REMOVED);
        return true;
    }

    static void spatialReferences(
            Mob npc, BoundingBox bounds, BlockPos from, BlockPos to, Rotation rotation) {
        for (String key :
                List.of("BuilderChest", "MerchantStockPos", "QuarryDepot", "DeliveryStock"))
            if (npc.getPersistentData().contains(key)) {
                var old = BlockPos.of(npc.getPersistentData().getLong(key));
                if (bounds.isInside(old))
                    npc.getPersistentData()
                            .putLong(
                                    key, BlueprintGrid.transform(old, from, to, rotation).asLong());
            }
    }

    @SubscribeEvent
    public static void death(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)
                || !event.getEntity().getPersistentData().hasUUID(KEY)) return;
        var container = SubLevelContainer.getContainer(level);
        if (container == null) return;
        var found = container.getSubLevel(event.getEntity().getPersistentData().getUUID(KEY));
        if (!(found instanceof ServerSubLevel body) || !bound(body)) return;
        var list = data(body).getList("Passengers", Tag.TAG_COMPOUND);
        for (int i = list.size() - 1; i >= 0; i--)
            if (list.getCompound(i).getUUID("Id").equals(event.getEntity().getUUID()))
                list.remove(i);
    }

    public static Vec3 worldPoint(ServerLevel level, Vec3 point) {
        var container = SubLevelContainer.getContainer(level);
        if (container == null || !container.inBounds(BlockPos.containing(point))) return point;
        var plot =
                container.getPlot(
                        new net.minecraft.world.level.ChunkPos(BlockPos.containing(point)));
        return plot == null ? point : plot.getSubLevel().logicalPose().transformPosition(point);
    }

    public static double distanceSquared(Entity a, Entity b) {
        if (a.level() != b.level()) return Double.POSITIVE_INFINITY;
        if (a.level() instanceof ServerLevel level)
            return worldPoint(level, a.position()).distanceToSqr(worldPoint(level, b.position()));
        return a.distanceToSqr(b);
    }

    public static boolean sight(Entity a, Entity b) {
        if (a.level() != b.level() || !(a.level() instanceof ServerLevel level)) return false;
        return level.clip(
                                new net.minecraft.world.level.ClipContext(
                                        worldPoint(level, a.getEyePosition()),
                                        worldPoint(level, b.getEyePosition()),
                                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                                        a))
                        .getType()
                == HitResult.Type.MISS;
    }

    private BlueprintBinding() {}
}
