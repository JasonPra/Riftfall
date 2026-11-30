package org.Azkerash.riftfall.association;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

import org.Azkerash.riftfall.mixin.VillagePoolElementAccess;

import java.util.*;

/** Loaded village streets are patrol destinations; combat always takes precedence. */
public final class VillageGuardPatrol extends Goal {
    public static void ensureRanged(AssociationNpc npc) {
        if (npc.level().isClientSide
                || npc.role() != AssociationNpc.Role.GUARD
                || npc.getPersistentData().contains("GuardPost")
                || npc.tickCount % 200 != 0) {
            return;
        }
        var level = (ServerLevel) npc.level();
        var start =
                level.structureManager()
                        .getStructureWithPieceAt(
                                npc.home() == null ? npc.blockPosition() : npc.home(),
                                StructureTags.VILLAGE);
        if (!start.isValid()) {
            return;
        }
        var guards =
                level.getEntitiesOfClass(
                        AssociationNpc.class,
                        net.minecraft.world.phys.AABB.of(start.getBoundingBox()).inflate(12),
                        AssociationNpc::isGuard);
        if (guards.size() < 2
                || guards.stream().anyMatch(g -> g.role() == AssociationNpc.Role.RANGER)) {
            return;
        }
        if (guards.stream()
                        .filter(g -> !g.getPersistentData().contains("GuardPost"))
                        .min(java.util.Comparator.comparing(g -> g.getUUID().toString()))
                        .orElse(null)
                == npc) {
            npc.setRole(AssociationNpc.Role.RANGER);
            // Ambient role balancing must not leave the melee default loadout on a ranger.
            if (org.Azkerash.riftfall.behavior.skills.MobSkillLoadout.equipped(
                            npc, yesman.epicfight.skill.SkillSlots.DODGE)
                    == yesman.epicfight.registry.entries.EpicFightSkills.STEP.get())
                org.Azkerash.riftfall.behavior.skills.MobSkillLoadout.clear(
                        npc, yesman.epicfight.skill.SkillSlots.DODGE);
            if (org.Azkerash.riftfall.behavior.skills.MobSkillLoadout.equipped(
                            npc, yesman.epicfight.skill.SkillSlots.IDENTITY)
                    == org.Azkerash.riftfall.RiftfallSkills.BACKSTAB.get())
                org.Azkerash.riftfall.behavior.skills.MobSkillLoadout.clear(
                        npc, yesman.epicfight.skill.SkillSlots.IDENTITY);
            npc.getPersistentData().remove("GuardSkillsGranted");
        }
    }

    private final AssociationNpc npc;
    private BlockPos destination;
    private int until;

    public VillageGuardPatrol(AssociationNpc npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!npc.isGuard()
                || npc.getTarget() != null
                || npc.tickCount < until
                || npc.getRandom().nextInt(40) != 0
                || !(npc.level() instanceof ServerLevel level)) {
            return false;
        }
        var home = npc.home() == null ? npc.blockPosition() : npc.home();
        var start = level.structureManager().getStructureWithPieceAt(home, StructureTags.VILLAGE);
        if (!start.isValid()) {
            return false;
        }
        var roads = new ArrayList<BlockPos>();
        for (var piece : start.getPieces()) {
            if (piece instanceof PoolElementStructurePiece pool
                    && pool.getElement() instanceof SinglePoolElement single
                    && ((VillagePoolElementAccess) single)
                            .riftfall$template()
                            .left()
                            .filter(
                                    id ->
                                            id.getNamespace().equals("minecraft")
                                                    && id.getPath().contains("/streets/"))
                            .isPresent()) {
                var box = pool.getBoundingBox();
                var p =
                        new BlockPos(
                                (box.minX() + box.maxX()) / 2, 0, (box.minZ() + box.maxZ()) / 2);
                if (level.hasChunkAt(p)) {
                    roads.add(
                            p.atY(
                                    level.getHeight(
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                            p.getX(),
                                            p.getZ())));
                }
            }
        }
        if (roads.isEmpty()) {
            return false;
        }
        npc.restrictTo(start.getBoundingBox().getCenter(), 144);
        destination = roads.get(npc.getRandom().nextInt(roads.size()));
        return true;
    }

    @Override
    public void start() {
        npc.getNavigation()
                .moveTo(destination.getX() + .5, destination.getY(), destination.getZ() + .5, .8);
        until = npc.tickCount + 200;
        org.Azkerash.riftfall.construction.NpcAccounts.worked(npc);
    }

    @Override
    public boolean canContinueToUse() {
        return npc.isGuard()
                && npc.getTarget() == null
                && !npc.getNavigation().isDone()
                && npc.tickCount < until + 400;
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
    }
}
