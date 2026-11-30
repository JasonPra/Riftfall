package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

import org.Azkerash.riftfall.association.*;
import org.Azkerash.riftfall.compat.settlement.*;
import org.Azkerash.riftfall.economy.*;
import org.Azkerash.riftfall.mixin.VillageTemplateAccess;

import java.util.*;

/** Architects place one paid-for block at a time. No material means no construction progress. */
public final class ArchitectConstruction {
    private static final Map<StructureTemplate, List<StructureTemplate.StructureBlockInfo>>
            BLUEPRINTS = Collections.synchronizedMap(new WeakHashMap<>());

    private static StructureStart village(ServerLevel level, BlockPos pos) {
        return level.structureManager().getStructureWithPieceAt(pos, StructureTags.VILLAGE);
    }

    public static boolean isArchitect(net.minecraft.world.entity.Mob npc) {
        return npc instanceof AssociationNpc staff
                ? staff.role() == AssociationNpc.Role.ARCHITECT
                : npc instanceof ResidentAppearance appearance
                        && appearance.role() == AssociationNpc.Role.ARCHITECT;
    }

    public static void bootstrap(VillageResident resident) {
        if (isArchitect(resident)) {
            tick(resident);
        }
    }

    public static BlockPos home(net.minecraft.world.entity.Mob npc) {
        if (npc instanceof AssociationNpc staff && staff.home() != null) {
            return staff.home();
        }
        if (npc instanceof VillageResident resident) {
            return resident.getBrain()
                    .getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE)
                    .map(GlobalPos::pos)
                    .orElse(npc.blockPosition());
        }
        return npc.blockPosition();
    }

    public static String style(ServerLevel level, BlockPos p) {
        var biome = level.getBiome(p);
        if (biome.is(net.minecraft.world.level.biome.Biomes.DESERT)) {
            return "desert";
        }
        if (biome.is(net.minecraft.tags.BiomeTags.IS_SAVANNA)) {
            return "savanna";
        }
        if (biome.value().getBaseTemperature() <= .15) {
            return "snowy";
        }
        if (biome.is(net.minecraft.tags.BiomeTags.IS_TAIGA)) {
            return "taiga";
        }
        return "plains";
    }

    public static void tick(net.minecraft.world.entity.Mob architect) {
        if (!architect.level().isClientSide
                && isArchitect(architect)
                && architect.tickCount % 20 == 0) {
            ArchitectProjects.tick(architect);
        }
    }

    public static net.minecraft.world.Container stock(net.minecraft.world.entity.Mob npc) {
        return ArchitectProjects.supplies(npc);
    }

    static CompoundTag record(net.minecraft.world.entity.Mob npc) {
        return ArchitectProjects.record(npc);
    }

    static List<StructureTemplate.StructureBlockInfo> blocks(StructureTemplate template) {
        return BLUEPRINTS.computeIfAbsent(
                template,
                t -> {
                    var palettes = ((VillageTemplateAccess) t).riftfall$palettes();
                    if (palettes.isEmpty()) {
                        return List.of();
                    }
                    return palettes.getFirst().blocks().stream()
                            .sorted(
                                    Comparator.comparingInt(
                                                    (StructureTemplate.StructureBlockInfo b) ->
                                                            b.state()
                                                                            .is(
                                                                                    org.Azkerash
                                                                                            .riftfall
                                                                                            .justice
                                                                                            .JusticeContent
                                                                                            .VAULT
                                                                                            .get())
                                                                    ? 1
                                                                    : 0)
                                            .thenComparingInt(b -> b.pos().getY())
                                            .thenComparingInt(b -> b.pos().getZ())
                                            .thenComparingInt(b -> b.pos().getX()))
                            .toList();
                });
    }

    static ItemStack material(BlockState state) {
        return ConstructionMaterials.material(state);
    }

    private static int slot(net.minecraft.world.Container chest, ItemStack needed) {
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (chest.getItem(i).is(needed.getItem())) {
                return i;
            }
        }
        return -1;
    }

    public static final class WorkGoal extends Goal {
        private final net.minecraft.world.entity.Mob npc;

        public WorkGoal(net.minecraft.world.entity.Mob npc) {
            this.npc = npc;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isArchitect(npc)
                    && npc.getPersistentData().contains("BuilderVillage")
                    && record(npc).contains("Project")
                    && record(npc).getCompound("Project").getBoolean("Approved")
                    && ArchitectTeam.member(npc);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            // The ten-tick work cadence must not be skipped by Mob's alternating goal ticks.
            return true;
        }

        @Override
        public void tick() {
            if (RelocationJobs.motion(npc)) return;
            if (npc.tickCount % 10 != 0 || npc.hurtTime > 0) {
                return;
            }
            if (!BuildClearance.move(npc)) work(npc);
        }

        @Override
        public void stop() {
            npc.getNavigation().stop();
        }
    }

    static void work(net.minecraft.world.entity.Mob npc) {
        var level = (ServerLevel) npc.level();
        var chest = stock(npc);
        if (chest == null) {
            return;
        }
        var data = VillageConstructionData.get(level);
        var record = record(npc);
        if (!record.contains("Project") || !record.getCompound("Project").getBoolean("Approved")) {
            return;
        }
        var project = record.getCompound("Project");
        var template = ArchitectProjects.template(npc, project);
        if (org.Azkerash.riftfall
                .gathering
                .Worksites
                .get(level)
                .requestRelocation(
                        template.getBoundingBox(
                                new StructurePlaceSettings()
                                        .setRotation(
                                                Rotation.valueOf(project.getString("Rotation"))),
                                BlockPos.of(project.getLong("Origin"))))) {
            project.putString("Missing", "forester survey marker relocation");
            return;
        }
        var blocks = blocks(template);
        int cursor = WorkProgress.next(npc, project, template);
        if (cursor == WorkProgress.COMPLETE) {
            if (!Demolition.finishCargo(npc, project, chest)) return;
            if ((ArchitectTeam.leader(npc) || ArchitectTeam.other(npc) == null)
                    && ArchitectScaffolding.dismantle(npc, project, chest))
                if (!Demolition.completed(npc, project) && !RelocationJobs.completed(npc, project))
                    ArchitectProjects.finished(npc);
            return;
        }
        if (cursor < 0) return;
        var rotation = Rotation.valueOf(project.getString("Rotation"));
        var origin = BlockPos.of(project.getLong("Origin"));
        var entry = blocks.get(cursor);
        var pos = ArchitectProjects.position(project, entry.pos());
        if (Demolition.work(npc, project, chest, pos, cursor)) return;
        if (project.getString("Kind").equals("village_repairs")
                && MeteorRecovery.blocksRepair(
                        level, npc.getPersistentData().getLong("BuilderVillage"), pos)) {
            project.putString("Missing", "meteor salvage");
            return;
        }
        if (!ArchitectScaffolding.build(npc, project, chest, pos.getY())) return;
        var target = entry.state().rotate(rotation);
        if (target.is(Blocks.JIGSAW)) {
            target = Blocks.DIRT_PATH.defaultBlockState();
        }
        if (project.getBoolean("Renovation")
                && !ArchitectProjects.withinOldFootprint(project, pos)
                && !org.Azkerash.riftfall.compat.worldgen.VillageRoads.natural(
                        level.getBlockState(pos))) {
            project.putString("Missing", "clear the expanded construction footprint");
            data.setDirty();
            return;
        }
        boolean foundation = entry.pos().getY() == 0 && !target.isAir();
        if (foundation && level.getBlockState(pos.below()).isAir()) {
            var below = pos.below();
            int depth = 0;
            while (level.getBlockState(below.below()).isAir() && depth++ < 8) {
                below = below.below();
            }
            if (depth >= 8) {
                project.putString("Missing", "a supported foundation");
                return;
            }
            pos = below;
            target = Blocks.COBBLESTONE.defaultBlockState();
        }
        if (WorkstationMoves.clearSource(npc, project, pos)) {
            return;
        }
        if (WorkstationMoves.fetch(npc, project, pos)) {
            return;
        }
        if (!project.getBoolean("Renovation")
                && !org.Azkerash.riftfall.compat.worldgen.VillageRoads.natural(
                        level.getBlockState(pos))) {
            project.putString("Missing", "a clear construction site");
            return;
        }
        if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container container
                && !container.isEmpty()
                && level.getBlockState(pos).getBlock() != target.getBlock()) {
            project.putString("Missing", "empty the affected container before renovation");
            project.putBoolean("Approved", false);
            data.setDirty();
            return;
        }
        var needed = material(target);
        boolean relocating = WorkstationMoves.credit(project, pos);
        int materialSlot = needed.isEmpty() || relocating ? -1 : slot(chest, needed);
        if (!needed.isEmpty() && !relocating && materialSlot < 0) {
            project.putString("Missing", needed.getHoverName().getString());
            if (ArchitectTeam.other(npc) == null) project.putBoolean("Approved", false);
            data.setDirty();
            return;
        }
        int tool = -1;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (ConstructionMaterials.durability(chest.getItem(i)) > 0) {
                tool = i;
                break;
            }
        }
        if (tool < 0) {
            project.putString("Missing", "a building tool");
            project.putBoolean("Approved", false);
            data.setDirty();
            return;
        }
        if (!target.isAir() && BuildClearance.occupied(npc, pos)) return;
        if (!ConstructionAccess.approach(npc, pos)) return;
        npc.getLookControl().setLookAt(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
        // Consume only after every placement precondition is known. Drops are not generated by
        // grading natural earth.
        if (materialSlot >= 0) {
            chest.getItem(materialSlot).shrink(1);
        }
        var toolStack = chest.getItem(tool);
        npc.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, toolStack.copy());
        npc.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0);
        if (toolStack.isDamageableItem()) {
            toolStack.setDamageValue(toolStack.getDamageValue() + 1);
            if (toolStack.getDamageValue() >= toolStack.getMaxDamage()) {
                toolStack.shrink(1);
            }
        }
        boolean sameBlock = level.getBlockState(pos).getBlock() == target.getBlock();
        if (project.getBoolean("Renovation") && !sameBlock && !level.getBlockState(pos).isAir()) {
            Block.dropResources(
                    level.getBlockState(pos),
                    level,
                    pos,
                    level.getBlockEntity(pos),
                    npc,
                    toolStack);
        }
        int placementFlags =
                target.getBlock() instanceof net.minecraft.world.level.block.CrossCollisionBlock
                                || target.getBlock()
                                        instanceof net.minecraft.world.level.block.WallBlock
                        ? 3
                        : 2;
        level.setBlock(pos, target, placementFlags);
        boolean movedWorkstation = WorkstationMoves.finish(npc, project, pos);
        if (!movedWorkstation
                && (!sameBlock
                        || level.getBlockEntity(pos)
                                instanceof net.minecraft.world.level.block.entity.SignBlockEntity)
                && entry.nbt() != null
                && level.getBlockEntity(pos) != null) {
            level.getBlockEntity(pos).loadWithComponents(entry.nbt(), level.registryAccess());
        }
        project.putInt("WorkPlaced", project.getInt("WorkPlaced") + 1);
        NpcAccounts.worked(npc);
        chest.setChanged();
        npc.swing(InteractionHand.MAIN_HAND);
        project.putString("Missing", "");
        if (!foundation
                || pos.equals(
                        StructureTemplate.transform(
                                        entry.pos(), Mirror.NONE, rotation, BlockPos.ZERO)
                                .offset(origin))) {
            WorkProgress.placed(npc, project, cursor);
        }
        data.setDirty();
    }

    private ArchitectConstruction() {}
}
