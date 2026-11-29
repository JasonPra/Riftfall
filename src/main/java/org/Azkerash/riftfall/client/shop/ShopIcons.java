package org.Azkerash.riftfall.client.shop;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

import dev.kubas.playersystem.panel.PanelWidget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import org.joml.Matrix4f;

import java.util.*;

@EventBusSubscriber(modid = "riftfall", value = Dist.CLIENT)
public final class ShopIcons {
    private record Preview(int token, ItemStack stack) {}

    private static final Map<String, Preview> ENTRIES = new HashMap<>();
    private static final Map<Integer, ItemStack> STACKS = new HashMap<>();
    private static int next = -1024;

    public static void accept(Map<ResourceLocation, ItemStack> icons) {
        var updated = new HashMap<String, Preview>();
        STACKS.clear();
        icons.forEach(
                (id, stack) -> {
                    var old = ENTRIES.get(id.toString());
                    int token = old == null ? next-- : old.token();
                    var copy = stack.copy();
                    updated.put(id.toString(), new Preview(token, copy));
                    STACKS.put(token, copy);
                });
        ENTRIES.clear();
        ENTRIES.putAll(updated);
    }

    public static int token(String entry) {
        var preview = ENTRIES.get(entry);
        return preview == null ? -1 : preview.token();
    }

    public static boolean marker(PanelWidget widget) {
        return SkillCategoryIcons.marker(widget)
                || widget instanceof PanelWidget.Icon icon && icon.index() <= -1024;
    }

    public static List<PanelWidget.TipLine> tooltip(String entry) {
        var preview = ENTRIES.get(entry);
        var mc = Minecraft.getInstance();
        if (preview == null || mc.level == null) {
            return List.of();
        }
        var lines = new ArrayList<PanelWidget.TipLine>();
        for (var line :
                preview.stack()
                        .getTooltipLines(
                                Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL)) {
            if (lines.size() >= PanelWidget.Tip.MAX_LINES) {
                break;
            }
            lines.add(
                    new PanelWidget.TipLine(
                            line.getString(),
                            List.of(),
                            lines.isEmpty() ? PanelWidget.Style.NORMAL : PanelWidget.Style.DIM));
        }
        return lines;
    }

    public static void render(Matrix4f panel, List<PanelWidget> widgets) {
        var mc = Minecraft.getInstance();
        var buffers = mc.renderBuffers().bufferSource();
        boolean rendered = false;
        for (var widget : widgets) {
            if (marker(widget) && widget instanceof PanelWidget.Icon icon) {
                var stack =
                        SkillCategoryIcons.marker(icon)
                                ? SkillCategoryIcons.stack(icon.index())
                                : STACKS.get(icon.index());
                if (stack == null || stack.isEmpty()) {
                    continue;
                }
                var pose = new PoseStack();
                pose.mulPose(panel);
                pose.translate(icon.x() + icon.w() / 2, icon.y() + icon.h() / 2, -.01);
                pose.scale((float) icon.w(), (float) -icon.h(), (float) icon.w());
                mc.getItemRenderer()
                        .renderStatic(
                                stack,
                                ItemDisplayContext.GUI,
                                15728880,
                                OverlayTexture.NO_OVERLAY,
                                pose,
                                buffers,
                                mc.level,
                                0);
                rendered = true;
            }
        }
        if (rendered) {
            buffers.endBatch();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        ENTRIES.clear();
        STACKS.clear();
        next = -1024;
        ShopScroll.reset();
        ShopScrollbarInput.reset();
        HiddenStats.clear();
    }

    private ShopIcons() {}
}
