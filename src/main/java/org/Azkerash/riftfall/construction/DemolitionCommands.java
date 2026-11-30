package org.Azkerash.riftfall.construction;

import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Operator planning hook until civic governance exposes permanent removal to players. */
@EventBusSubscriber(modid = "riftfall")
public final class DemolitionCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        e.getDispatcher()
                .register(
                        Commands.literal("riftfall")
                                .requires(s -> s.hasPermission(2))
                                .then(
                                        Commands.literal("demolish")
                                                .then(
                                                        Commands.argument(
                                                                        "architect",
                                                                        EntityArgument.entity())
                                                                .then(
                                                                        Commands.argument(
                                                                                        "building",
                                                                                        BlockPosArgument
                                                                                                .blockPos())
                                                                                .executes(
                                                                                        c -> {
                                                                                            var
                                                                                                    entity =
                                                                                                            EntityArgument
                                                                                                                    .getEntity(
                                                                                                                            c,
                                                                                                                            "architect");
                                                                                            var
                                                                                                    pos =
                                                                                                            BlockPosArgument
                                                                                                                    .getLoadedBlockPos(
                                                                                                                            c,
                                                                                                                            "building");
                                                                                            if (entity
                                                                                                            instanceof
                                                                                                            Mob
                                                                                                                            mob
                                                                                                    && ArchitectConstruction
                                                                                                            .isArchitect(
                                                                                                                    mob)
                                                                                                    && mob
                                                                                                                    .level()
                                                                                                            == c.getSource()
                                                                                                                    .getLevel()) {
                                                                                                var
                                                                                                        root =
                                                                                                                ConstructionSites
                                                                                                                        .root(
                                                                                                                                mob);
                                                                                                for (String
                                                                                                        key :
                                                                                                                root.getCompound(
                                                                                                                                "Buildings")
                                                                                                                        .getAllKeys()) {
                                                                                                    var
                                                                                                            b =
                                                                                                                    root.getCompound(
                                                                                                                                    "Buildings")
                                                                                                                            .getCompound(
                                                                                                                                    key);
                                                                                                    if (b
                                                                                                                            .getIntArray(
                                                                                                                                    "Bounds")
                                                                                                                            .length
                                                                                                                    == 6
                                                                                                            && RelocationJobs
                                                                                                                    .box(
                                                                                                                            b,
                                                                                                                            "Bounds")
                                                                                                                    .isInside(
                                                                                                                            pos)
                                                                                                            && Demolition
                                                                                                                    .request(
                                                                                                                            mob,
                                                                                                                            key)) {
                                                                                                        c.getSource()
                                                                                                                .sendSuccess(
                                                                                                                        () ->
                                                                                                                                Component
                                                                                                                                        .literal(
                                                                                                                                                "Permanent"
                                                                                                                                                    + " demolition"
                                                                                                                                                    + " queued."
                                                                                                                                                    + " Architects"
                                                                                                                                                    + " will"
                                                                                                                                                    + " reclaim"
                                                                                                                                                    + " the building"
                                                                                                                                                    + " and restore"
                                                                                                                                                    + " its ground."),
                                                                                                                        true);
                                                                                                        return 1;
                                                                                                    }
                                                                                                }
                                                                                            }
                                                                                            c.getSource()
                                                                                                    .sendFailure(
                                                                                                            Component
                                                                                                                    .literal(
                                                                                                                            "No eligible"
                                                                                                                                + " building:"
                                                                                                                                + " check"
                                                                                                                                + " the architect,"
                                                                                                                                + " active"
                                                                                                                                + " jobs,"
                                                                                                                                + " occupied"
                                                                                                                                + " workshops,"
                                                                                                                                + " jail"
                                                                                                                                + " protection,"
                                                                                                                                + " fluids"
                                                                                                                                + " and owned"
                                                                                                                                + " land."));
                                                                                            return 0;
                                                                                        })))));
    }

    private DemolitionCommands() {}
}
