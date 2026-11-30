package org.Azkerash.riftfall.economy;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

import org.Azkerash.riftfall.association.*;

@EventBusSubscriber(modid = "riftfall")
public final class StockTheft {
    public static boolean wanted(AssociationNpc guard, Player player) {
        return org.Azkerash.riftfall.justice.JailService.wantedBy(guard, player);
    }

    public static boolean wanted(VillageResident resident, Player player) {
        return org.Azkerash.riftfall.justice.JailService.wantedBy(resident, player);
    }

    private static void mark(net.minecraft.world.entity.Entity entity, Player player, long until) {
        var tag = entity.getPersistentData().getCompound("StockThieves");
        tag.putLong(player.getStringUUID(), until);
        entity.getPersistentData().put("StockThieves", tag);
    }

    public static void alert(StockChest stock, Player player) {
        if (!(stock.getLevel() instanceof ServerLevel level)
                || stock.owner() == null
                || player.isCreative()
                || player.isSpectator()) {
            return;
        }
        org.Azkerash.riftfall.justice.JailService.report(player, level, stock.getBlockPos());
        long until = Long.MAX_VALUE;
        if (level.getEntity(stock.owner()) instanceof VillageResident owner) {
            mark(owner, player, until);
        }
        var area = new net.minecraft.world.phys.AABB(stock.getBlockPos()).inflate(64);
        for (var guard :
                level.getEntitiesOfClass(
                        AssociationNpc.class, area, g -> g.role() == AssociationNpc.Role.GUARD)) {
            mark(guard, player, until);
            guard.setTarget(player);
        }
        for (var golem : level.getEntitiesOfClass(IronGolem.class, area)) {
            golem.setTarget(player);
        }
        if (player instanceof net.minecraft.server.level.ServerPlayer server
                && server.getPersistentData().getLong("LastStockAlarm") + 40
                        < level.getGameTime()) {
            server.getPersistentData().putLong("LastStockAlarm", level.getGameTime());
            server.sendSystemMessage(Component.translatable("message.riftfall.stock_theft"));
        }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void broken(BlockEvent.BreakEvent event) {
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof StockChest chest) {
            alert(chest, event.getPlayer());
        }
    }

    @SubscribeEvent
    public static void exploded(net.neoforged.neoforge.event.level.ExplosionEvent.Detonate event) {
        if (event.getExplosion().getIndirectSourceEntity() instanceof Player player) {
            for (var pos : event.getAffectedBlocks()) {
                if (event.getLevel().getBlockEntity(pos) instanceof StockChest chest) {
                    alert(chest, player);
                }
            }
        }
    }

    private StockTheft() {}
}
