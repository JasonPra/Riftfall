package org.Azkerash.riftfall.construction;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import org.Azkerash.riftfall.association.AssociationReputation;

public final class RecommendationLetter extends Item {
    public RecommendationLetter(Properties properties) {
        super(properties);
    }

    public static void give(
            ServerPlayer player, AssociationReputation.Branch branch, int points, String quest) {
        var stack = new ItemStack(ConstructionContent.LETTER.get());
        var tag = new CompoundTag();
        tag.putString("Owner", player.getStringUUID());
        tag.putString("Branch", branch.name());
        tag.putInt("Points", points);
        tag.putString("Quest", quest);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!player.getStringUUID().equals(tag.getString("Owner"))) {
            return InteractionResultHolder.fail(stack);
        }
        try {
            var branch = AssociationReputation.Branch.valueOf(tag.getString("Branch"));
            if (branch == AssociationReputation.Branch.ARCHITECTS) {
                return InteractionResultHolder.fail(stack);
            }
            if (AssociationReputation.award(
                    (ServerPlayer) player,
                    tag.getString("Quest") + ":recommendation",
                    branch,
                    new AssociationReputation.Reward(
                            0, 0, Math.clamp(tag.getInt("Points"), 1, 25)))) {
                stack.shrink(1);
                player.sendSystemMessage(
                        net.minecraft.network.chat.Component.translatable(
                                "message.riftfall.recommendation_used",
                                net.minecraft.network.chat.Component.translatable(
                                        "faction.riftfall." + branch.name().toLowerCase()),
                                tag.getInt("Points")));
                return InteractionResultHolder.success(stack);
            }
        } catch (IllegalArgumentException ignored) {
        }
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public net.minecraft.network.chat.Component getName(ItemStack stack) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return net.minecraft.network.chat.Component.translatable(
                "item.riftfall.recommendation_letter",
                net.minecraft.network.chat.Component.translatable(
                        "faction.riftfall." + tag.getString("Branch").toLowerCase()));
    }
}
