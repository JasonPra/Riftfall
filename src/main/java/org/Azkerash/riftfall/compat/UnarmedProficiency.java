package org.Azkerash.riftfall.compat;

import dev.kubas.playersystem.api.PlayerSystemApi;
import dev.kubas.playersystem.data.*;
import dev.kubas.playersystem.panel.PanelActionHandlers;
import dev.kubas.playersystem.quest.QuestApi;
import dev.kubas.playersystem.shop.*;
import dev.kubas.playersystem.skill.*;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import org.Azkerash.riftfall.equipment.player.EquipmentState;

import java.util.*;

@EventBusSubscriber(modid = "riftfall")
public final class UnarmedProficiency {
    public static final ResourceLocation ID =
            ResourceLocation.parse("riftfall:unarmed_proficiency");
    private static final ResourceLocation DAMAGE_STAT =
            ResourceLocation.parse("player_system:stat_strength_attack_damage");
    private static final ResourceLocation SPEED_STAT =
            ResourceLocation.parse("player_system:stat_agility_attack_speed");

    private static ResourceLocation mod(String name) {
        return ResourceLocation.parse("riftfall:unarmed_" + name);
    }

    public static int level(ServerPlayer player) {
        return UnarmedProgress.level(SkillApi.get(player).level(ID));
    }

    public static boolean advance(ServerPlayer player, boolean coins) {
        if (!PanelActionHandlers.canAct(player)
                || !PlayerSystemApi.isAwakened(player)
                || SkillApi.definition(ID).isEmpty()) { return false; }
        if (coins && !SkillShopService.inPlace(player)) { return false; }
        var state = SkillApi.get(player);
        int next = level(player) + 1;
        if (next > UnarmedProgress.MAX) { return false; }
        if (coins) {
            if (!QuestApi.spendCurrency(player, UnarmedProgress.coins(next))) { return false; }
        } else {
            if (state.skillPoints() < 1) { return false; }
            state = state.withSkillPoints(state.skillPoints() - 1);
        }
        var owned = new HashMap<>(state.owned());
        owned.put(ID, next);
        // One state transition owns the level; both purchase routes use this same counter.
        SkillApi.set(player, state.withOwned(owned));
        update(player);
        player.displayClientMessage(
                Component.translatable("skill.riftfall.unarmed.advanced", next), true);
        PlayerDataSync.send(player);
        return true;
    }

    public static List<ShopView.SkillOffer> offers(
            ServerPlayer player, List<ShopView.SkillOffer> original) {
        var out = new ArrayList<>(original);
        out.removeIf(o -> o.skill().equals(ID.toString()));
        if (PlayerSystemApi.isAwakened(player)
                && SkillApi.definition(ID).isPresent()
                && level(player) < 100)
            { out.add(
                    new ShopView.SkillOffer(
                            ID.toString(),
                            "H",
                            UnarmedProgress.coins(level(player) + 1),
                            SkillShopRules.Status.BUYABLE.ordinal(),
                            "",
                            SkillCategory.ATTACK)); }
        return out;
    }

    public static SkillShopRules.Buy buy(ServerPlayer player) {
        if (!PanelActionHandlers.canAct(player)
                || !PlayerSystemApi.isAwakened(player)
                || !SkillShopService.inPlace(player)
                || SkillApi.definition(ID).isEmpty()) { return SkillShopRules.Buy.NOT_HERE; }
        if (level(player) >= 100) { return SkillShopRules.Buy.OWNED; }
        if (QuestApi.currency(player) < UnarmedProgress.coins(level(player) + 1))
            { return SkillShopRules.Buy.NO_COINS; }
        return advance(player, true) ? SkillShopRules.Buy.OK : SkillShopRules.Buy.NOT_HERE;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p) { update(p); }
    }

    public static void update(ServerPlayer player) {
        boolean fists = EquipmentState.ready(player) && player.getMainHandItem().isEmpty();
        int level = level(player);
        double p = UnarmedProgress.proficiency(level);
        var damage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        var speed = player.getAttribute(Attributes.ATTACK_SPEED);
        apply(
                damage,
                mod("strength_gate"),
                fists ? -(1 - p) * amount(damage, DAMAGE_STAT) : 0,
                AttributeModifier.Operation.ADD_VALUE);
        apply(
                speed,
                mod("agility_gate"),
                fists ? -(1 - p) * amount(speed, SPEED_STAT) : 0,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(
                damage,
                mod("damage"),
                fists ? UnarmedProgress.damage(level) - 1 : 0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        apply(
                speed,
                mod("speed"),
                fists ? UnarmedProgress.speed(level) - 1 : 0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static double amount(AttributeInstance a, ResourceLocation id) {
        var m = a == null ? null : a.getModifier(id);
        return m == null ? 0 : m.amount();
    }

    private static void apply(
            AttributeInstance a,
            ResourceLocation id,
            double amount,
            AttributeModifier.Operation operation) {
        if (a == null) { return; }
        var old = a.getModifier(id);
        if (old != null && Double.compare(old.amount(), amount) == 0) { return; }
        a.removeModifier(id);
        if (amount != 0) { a.addTransientModifier(new AttributeModifier(id, amount, operation)); }
    }

    private UnarmedProficiency() {}
}
