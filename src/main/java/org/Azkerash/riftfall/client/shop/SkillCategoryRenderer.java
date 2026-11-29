package org.Azkerash.riftfall.client.shop;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;

import dev.kubas.playersystem.panel.PanelWidget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;

import org.joml.Matrix4f;

import java.util.List;

/** Custom category sprites and unframed grade lettering share one panel-space icon. */
public final class SkillCategoryRenderer {
    private static final ResourceLocation ATLAS =
            ResourceLocation.parse("riftfall:textures/gui/skill_categories.png");

    public static void render(Matrix4f pose, List<PanelWidget> widgets) {
        var icons =
                widgets.stream()
                        .filter(SkillCategoryIcons::marker)
                        .map(w -> (PanelWidget.Icon) w)
                        .toList();
        if (icons.isEmpty()) {
            return;
        }
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, ATLAS);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        var buffer =
                Tesselator.getInstance()
                        .begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (var icon : icons) {
            float u = SkillCategoryIcons.category(icon.index()).ordinal() / 10f, right = u + .1f;
            buffer.addVertex(pose, (float) icon.x(), (float) icon.y(), 0).setUv(u, 0).setColor(-1);
            buffer.addVertex(pose, (float) icon.x(), (float) (icon.y() + icon.h()), 0)
                    .setUv(u, 1)
                    .setColor(-1);
            buffer.addVertex(pose, (float) (icon.x() + icon.w()), (float) (icon.y() + icon.h()), 0)
                    .setUv(right, 1)
                    .setColor(-1);
            buffer.addVertex(pose, (float) (icon.x() + icon.w()), (float) icon.y(), 0)
                    .setUv(right, 0)
                    .setColor(-1);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        var mc = Minecraft.getInstance();
        var font = mc.font;
        var buffers = mc.renderBuffers().bufferSource();
        // Separate flushes are required: text render types sort their quads, which can
        // otherwise place an outline over the colored foreground at these small sizes.
        for (boolean outline : new boolean[] {true, false}) {
            for (var icon : icons) {
                String grade = SkillCategoryIcons.grade(icon.index());
                float size =
                        (float)
                                Math.min(
                                        icon.h() * .38 / 8,
                                        icon.w() * .84 / Math.max(1, font.width(grade)));
                double x = icon.x() + icon.w() - font.width(grade) * size - icon.w() * .035;
                double y = icon.y() + icon.h() - 8 * size - icon.h() * .02;
                var m =
                        new Matrix4f(pose)
                                .translate((float) x, (float) y, -.002f)
                                .scale(size, size, 1);
                if (outline) {
                    for (int[] offset : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                        font.drawInBatch(
                                grade,
                                offset[0] * .7f,
                                offset[1] * .7f,
                                0xFF07101D,
                                false,
                                m,
                                buffers,
                                Font.DisplayMode.SEE_THROUGH,
                                0,
                                15728880);
                    }
                } else {
                    font.drawInBatch(
                            grade,
                            0,
                            0,
                            icon.tint() | 0xFF000000,
                            false,
                            m,
                            buffers,
                            Font.DisplayMode.SEE_THROUGH,
                            0,
                            15728880);
                }
            }
            buffers.endBatch();
        }
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private SkillCategoryRenderer() {}
}
