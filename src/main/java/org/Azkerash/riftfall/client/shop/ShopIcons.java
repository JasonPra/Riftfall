package org.Azkerash.riftfall.client.shop;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;

import dev.kubas.playersystem.panel.PanelWidget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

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

    private static TextureTarget target;
    private static final MultiBufferSource.BufferSource ITEM_BUFFERS = itemBuffers();

    private static MultiBufferSource.BufferSource itemBuffers() {
        var fixed = new LinkedHashMap<RenderType, ByteBufferBuilder>();
        for (var type :
                List.of(
                        RenderType.glint(),
                        RenderType.glintTranslucent(),
                        RenderType.entityGlint(),
                        RenderType.entityGlintDirect(),
                        RenderType.armorEntityGlint())) {
            fixed.put(type, new ByteBufferBuilder(16384));
        }
        return MultiBufferSource.immediateWithBuffers(fixed, new ByteBufferBuilder(256 * 1024));
    }

    public static void render(Matrix4f panel, List<PanelWidget> widgets) {
        var icons =
                widgets.stream()
                        .filter(
                                w ->
                                        w instanceof PanelWidget.Icon icon
                                                && icon.index() <= -1024
                                                && STACKS.containsKey(icon.index())
                                                && !STACKS.get(icon.index()).isEmpty())
                        .map(w -> (PanelWidget.Icon) w)
                        .toList();
        if (icons.isEmpty()) {
            return;
        }
        // Item render types enable depth testing themselves. Render into a separate GUI
        // depth buffer, then composite flat sprites so world geometry cannot hide them.
        int framebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int readFramebuffer = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        var projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var sorting = RenderSystem.getVertexSorting();
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            int width = icons.size() * 32;
            if (target == null) {
                target = new TextureTarget(width, 32, true, Minecraft.ON_OSX);
            } else if (target.width != width) {
                target.resize(width, 32, Minecraft.ON_OSX);
            }
            target.setClearColor(0, 0, 0, 0);
            RenderSystem.depthMask(true);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            modelView.identity();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(
                    new Matrix4f().setOrtho(0, width, 32, 0, 1000, 21000),
                    VertexSorting.ORTHOGRAPHIC_Z);
            var graphics = new GuiGraphics(Minecraft.getInstance(), ITEM_BUFFERS);
            graphics.pose().translate(0, 0, -11000);
            graphics.pose().scale(2, 2, 2);
            for (int i = 0; i < icons.size(); i++) {
                graphics.renderItem(STACKS.get(icons.get(i).index()), i * 16, 0);
            }
            graphics.flush();
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebuffer);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
            RenderSystem.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            RenderSystem.setProjectionMatrix(projection, sorting);
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, target.getColorTextureId());
        RenderSystem.setShaderColor(1, 1, 1, 1);
        var buffer =
                Tesselator.getInstance()
                        .begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < icons.size(); i++) {
            var icon = icons.get(i);
            float u = (float) i / icons.size(), v = (float) (i + 1) / icons.size();
            buffer.addVertex(panel, (float) icon.x(), (float) icon.y(), 0).setUv(u, 1).setColor(-1);
            buffer.addVertex(panel, (float) icon.x(), (float) (icon.y() + icon.h()), 0)
                    .setUv(u, 0)
                    .setColor(-1);
            buffer.addVertex(panel, (float) (icon.x() + icon.w()), (float) (icon.y() + icon.h()), 0)
                    .setUv(v, 0)
                    .setColor(-1);
            buffer.addVertex(panel, (float) (icon.x() + icon.w()), (float) icon.y(), 0)
                    .setUv(v, 1)
                    .setColor(-1);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (target != null) {
            target.destroyBuffers();
            target = null;
        }
        ENTRIES.clear();
        STACKS.clear();
        next = -1024;
        ShopScroll.reset();
        ShopScrollbarInput.reset();
        HiddenStats.clear();
    }

    private ShopIcons() {}
}
